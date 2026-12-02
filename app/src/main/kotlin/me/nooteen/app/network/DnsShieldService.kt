package me.nooteen.app.network

import android.app.*
import android.content.Intent
import android.net.VpnService
import android.os.SystemClock
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.*
import me.nooteen.app.MainActivity
import me.nooteen.app.R
import me.nooteen.network.*

@AndroidEntryPoint
class DnsShieldService : VpnService() {
    @Inject lateinit var rulesStore: NetworkRuleStore
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    @Volatile private var running=false
    @Volatile private var failed=false
    @Volatile private var tunnel: ParcelFileDescriptor?=null
    @Volatile private var resolver: FamilyResolver?=null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if(intent?.action==STOP){running=false;stopSelf();return START_NOT_STICKY}
        if(intent?.action!=START){stopSelf();return START_NOT_STICKY}
        if(running)return START_NOT_STICKY
        running=true;failed=false;NetworkRuntime.start()
        try{startForeground(NOTIFICATION,notification())}catch(_:Exception){
            failed=true;running=false;NetworkRuntime.phase(NetworkPhase.ERROR);stopSelf();return START_NOT_STICKY
        }
        scope.launch{
            try{runTunnel()}catch(_:CancellationException){}catch(_:Exception){
                if(running){failed=true;NetworkRuntime.phase(NetworkPhase.ERROR);stopSelf()}
            }
        }
        return START_NOT_STICKY
    }
    private suspend fun runTunnel(){
        val bundled=try{assets.open("network/adult-domains.txt").use{BundledDomainList.read(it)}}catch(_:java.io.FileNotFoundException){emptySet()}
        val rules=DomainRules(rulesStore.read(),bundled)
        NetworkRuntime.listLoaded(bundled.size)
        if(!running)return
        val upstream=FamilyResolver(this);resolver=upstream
        val fd=Builder().setSession("Nooteen+ DNS Shield")
            .setMtu(1500).setBlocking(true)
            .addAddress("10.111.0.1",32).addDnsServer("10.111.0.2").addRoute("10.111.0.2",32)
            .addAddress("fd7e:6e6f:6f74:6565::1",128)
            .addDnsServer("fd7e:6e6f:6f74:6565::2").addRoute("fd7e:6e6f:6f74:6565::2",128)
            .establish() ?: error("VPN consent unavailable")
        tunnel=fd
        if(!running){fd.close();upstream.close();return}
        // Test encrypted resolver health without using any user browsing information.
        val probe=upstream.resolve(DnsWire.makeQuery("example.org",0x3412))
        if(running) NetworkRuntime.phase(if(probe!=null)NetworkPhase.ACTIVE else NetworkPhase.DEGRADED)
        var lastCheck=SystemClock.elapsedRealtime()
        val buffer=ByteArray(8192)
        try{
            while(running && scope.isActive){
                val p=StructPollfd().apply{this.fd=fd.fileDescriptor;events=OsConstants.POLLIN.toShort()}
                if(Os.poll(arrayOf(p),500)<=0){
                    if(SystemClock.elapsedRealtime()-lastCheck>=30000){
                        val reply=upstream.resolve(DnsWire.makeQuery("example.org",0x3412))
                        if(running)NetworkRuntime.phase(if(reply==null)NetworkPhase.DEGRADED else NetworkPhase.ACTIVE)
                        lastCheck=SystemClock.elapsedRealtime()
                    }
                    continue
                }
                if((p.revents.toInt() and OsConstants.POLLIN)==0)error("Tunnel closed")
                val length=Os.read(fd.fileDescriptor,buffer,0,buffer.size)
                if(length<=0)error("Tunnel EOF")
                val packet=UdpPackets.parse(buffer,length)?:continue
                val query=packet.payload
                val question=DnsWire.query(query)?:continue
                val answer=when(if(question.klass==1)rules.decide(question.name) else RuleDecision.FORWARD){
                    RuleDecision.BLOCK -> {NetworkRuntime.blocked();DnsWire.blocked(query,question)}
                    RuleDecision.SAFE_SEARCH -> DnsWire.safeSearch(query,question)
                    RuleDecision.FORWARD -> {
                        val response=upstream.resolve(query)
                        if(!running)break
                        lastCheck=SystemClock.elapsedRealtime()
                        if(response==null){NetworkRuntime.phase(NetworkPhase.DEGRADED);DnsWire.failure(query,question)}
                        else{NetworkRuntime.phase(NetworkPhase.ACTIVE);NetworkRuntime.forwarded();response}
                    }
                }
                // Conservative UDP limit; large answers need DNS-over-TCP, deferred in this preview.
                val bounded=if(answer.size>1232)DnsWire.truncated(query,question) else answer
                val out=UdpPackets.reply(packet,bounded)
                if(Os.write(fd.fileDescriptor,out,0,out.size)!=out.size)error("Short tunnel write")
            }
        }finally{buffer.fill(0);upstream.close();try{fd.close()}catch(_:Exception){}}
    }
    private fun notification(): Notification {
        val channel="dns_shield"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel,"Nooteen+ DNS Shield",NotificationManager.IMPORTANCE_LOW))
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        val stop=PendingIntent.getService(this,1,Intent(this,DnsShieldService::class.java).setAction(STOP),PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this,channel).setSmallIcon(R.drawable.ic_nooteen)
            .setContentTitle(getString(R.string.vpn_notification_title))
            .setContentText(getString(R.string.vpn_notification_body))
            .setContentIntent(open).setOngoing(true).addAction(0,getString(R.string.vpn_stop),stop).build()
    }
    override fun onRevoke(){running=false;stopSelf();super.onRevoke()}
    override fun onDestroy(){
        running=false;scope.cancel()
        resolver?.close()
        try{tunnel?.close()}catch(_:Exception){}
        if(!failed)NetworkRuntime.phase(NetworkPhase.OFF)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
    companion object{
        const val START="me.nooteen.action.START_DNS_SHIELD"
        const val STOP="me.nooteen.action.STOP_DNS_SHIELD"
        private const val NOTIFICATION=301
    }
}
