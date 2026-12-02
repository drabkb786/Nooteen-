package me.nooteen.app.visual

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import me.nooteen.app.MainActivity
import me.nooteen.app.R
import me.nooteen.visual.TemporalGate
import me.nooteen.visual.VisualVerdict

/** Voluntary, time-bounded self-recovery preview. No automatic restart, storage or external sharing. */
class VisualSessionService : Service() {
    private val main=Handler(Looper.getMainLooper())
    private val workerThread=HandlerThread("nooteen-visual")
    private lateinit var worker:Handler
    @Volatile private var running=false
    @Volatile private var generation=0
    private var failed=false
    private var projection:MediaProjection?=null
    private var display:VirtualDisplay?=null
    private var reader:ImageReader?=null
    // Model is created and closed on the worker thread only.
    private var model:LocalVisualModel?=null
    private var lastSample=-1L
    private var gate=TemporalGate()
    private var gateGeneration=-1
    private var registered=false
    private val expiry=Runnable{stopSelf()}
    private val heartbeat=object:Runnable{override fun run(){if(running){
        val manager=getSystemService(NotificationManager::class.java)
        if(!manager.areNotificationsEnabled() || manager.getNotificationChannel("visual_preview")?.importance==NotificationManager.IMPORTANCE_NONE){stopSelf();return}
        if(lastFrameElapsed>=0 && SystemClock.elapsedRealtime()-lastFrameElapsed>5000)VisualRuntime.phase(VisualPhase.WAITING_FRAME)
        main.postDelayed(this,2000)
    }}}
    @Volatile private var lastFrameElapsed=-1L
    private val screenOff=object:BroadcastReceiver(){
        override fun onReceive(context:Context?,intent:Intent?){if(intent?.action==Intent.ACTION_SCREEN_OFF)stopSelf()}
    }
    private val callback=object:MediaProjection.Callback(){
        override fun onStop(){stopSelf()}
        override fun onCapturedContentResize(width:Int,height:Int){
            if(!running || display==null)return
            try{replaceSurface(width,height)}catch(_:Exception){fail()}
        }
    }
    override fun onCreate(){
        super.onCreate()
        workerThread.start();worker=Handler(workerThread.looper)
    }
    override fun onBind(intent:Intent?):IBinder?=null
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
        if(intent?.action==STOP){stopSelf();return START_NOT_STICKY}
        if(running)return START_NOT_STICKY
        if(intent?.action!=START || Build.VERSION.SDK_INT<34){stopSelf();return START_NOT_STICKY}
        val resultCode=intent.getIntExtra(EXTRA_CODE,Activity.RESULT_CANCELED)
        val data=if(Build.VERSION.SDK_INT>=33)intent.getParcelableExtra(EXTRA_DATA,Intent::class.java) else null
        if(resultCode!=Activity.RESULT_OK || data==null || !LocalVisualModel.packaged(this)){
            VisualRuntime.phase(VisualPhase.UNAVAILABLE);failed=true;stopSelf();return START_NOT_STICKY
        }
        try{
            val notice=notification(false)
            val manager=getSystemService(NotificationManager::class.java)
            check(manager.areNotificationsEnabled() && manager.getNotificationChannel("visual_preview")?.importance!=NotificationManager.IMPORTANCE_NONE)
            startForeground(NOTIFICATION,notice,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            ContextCompat.registerReceiver(this,screenOff,IntentFilter(Intent.ACTION_SCREEN_OFF),ContextCompat.RECEIVER_NOT_EXPORTED)
            registered=true
        }catch(_:Exception){fail();return START_NOT_STICKY}
        running=true
        VisualRuntime.start()
        main.postDelayed(expiry,10*60*1000L)
        main.postDelayed(heartbeat,2000)
        // Do not create a capture until the packaged model passes integrity and tensor checks.
        worker.post{
            try{
                model=LocalVisualModel.open(this)
                main.post{
                    if(running)try{beginCapture(resultCode,data)}catch(_:Exception){fail()}
                }
            }catch(_:Exception){main.post{if(running)fail()}}
            catch(_:LinkageError){main.post{if(running)fail()}}
        }
        return START_NOT_STICKY
    }
    private fun sizeFor(width:Int,height:Int):Pair<Int,Int>{
        require(width>0 && height>0)
        val factor=minOf(1.0,720.0/maxOf(width,height))
        return maxOf(1,(width*factor).toInt()) to maxOf(1,(height*factor).toInt())
    }
    private fun newReader(width:Int,height:Int):ImageReader{
        val (w,h)=sizeFor(width,height)
        val token=++generation
        return ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,2).apply{
            setOnImageAvailableListener({ source -> processFrame(source,token) },worker)
        }
    }
    private fun beginCapture(code:Int,data:Intent){
        if(Build.VERSION.SDK_INT < 34){ fail(); return }
        val manager=getSystemService(MediaProjectionManager::class.java)
        val mp=manager.getMediaProjection(code,data)?:error("No consent")
        projection=mp
        mp.registerCallback(callback,main)
        val metrics=getSystemService(android.view.WindowManager::class.java).maximumWindowMetrics.bounds
        val r=newReader(metrics.width(),metrics.height())
        reader=r
        display=mp.createVirtualDisplay("Nooteen visual preview",r.width,r.height,
            resources.displayMetrics.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,r.surface,null,main)
            ?:error("No virtual display")
        VisualRuntime.phase(VisualPhase.WAITING_FRAME)
    }
    private fun replaceSurface(width:Int,height:Int){
        val old=reader ?: return
        val (w,h)=sizeFor(width,height)
        if(old.width==w && old.height==h)return
        val replacement=newReader(width,height)
        reader=replacement
        try{
            display?.resize(w,h,resources.displayMetrics.densityDpi)
            display?.setSurface(replacement.surface)
        }finally{
            old.setOnImageAvailableListener(null,null)
            worker.post{old.close()}
        }
        VisualRuntime.phase(VisualPhase.WAITING_FRAME)
    }
    private fun processFrame(source:ImageReader,token:Int){
        var image:android.media.Image?=null
        try{
            image=source.acquireLatestImage()?:return
            if(!running || token!=generation)return
            if(gateGeneration!=token){gate.resetSequence();gateGeneration=token;lastSample=-1L}
            val now=SystemClock.elapsedRealtime()
            if(lastSample>=0 && now-lastSample<1000)return
            lastSample=now
            val verdict=model?.infer(image)?:VisualVerdict.INVALID
            lastFrameElapsed=now
            if(!running || token!=generation)return
            if(verdict==VisualVerdict.INVALID){
                gate.resetSequence()
                main.post{if(running && token==generation)VisualRuntime.phase(VisualPhase.WAITING_FRAME)}
                return
            }
            val alert=gate.observe(verdict,now)
            main.post{
                if(running && token==generation){
                    VisualRuntime.sample(alert)
                    if(alert)getSystemService(NotificationManager::class.java).notify(NOTIFICATION,notification(true))
                }
            }
        }catch(_:Exception){
            main.post{if(running && token==generation)fail()}
        }catch(_:LinkageError){
            main.post{if(running && token==generation)fail()}
        }finally{image?.close()}
    }
    private fun notification(advisory:Boolean):Notification{
        val channel="visual_preview"
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(channel,getString(R.string.visual_title),NotificationManager.IMPORTANCE_DEFAULT))
        val open=PendingIntent.getActivity(this,41,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        val stop=PendingIntent.getService(this,42,Intent(this,VisualSessionService::class.java).setAction(STOP),PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this,channel).setSmallIcon(R.drawable.ic_nooteen)
            .setContentTitle(getString(R.string.visual_notification_title))
            .setContentText(getString(if(advisory)R.string.visual_notification_advisory else R.string.visual_notification_body))
            .setVisibility(NotificationCompat.VISIBILITY_SECRET).setOngoing(true).setOnlyAlertOnce(!advisory)
            .setContentIntent(open).addAction(0,getString(R.string.visual_stop),stop).build()
    }
    private fun fail(){failed=true;VisualRuntime.phase(VisualPhase.ERROR);stopSelf()}
    override fun onDestroy(){
        running=false;generation++
        main.removeCallbacksAndMessages(null)
        if(registered)try{unregisterReceiver(screenOff)}catch(_:Exception){}
        val old=reader;reader=null
        old?.setOnImageAvailableListener(null,null)
        try{display?.release()}catch(_:Exception){};display=null
        try{projection?.unregisterCallback(callback);projection?.stop()}catch(_:Exception){};projection=null
        worker.post{try{old?.close();model?.close()}finally{model=null;workerThread.quitSafely()}}
        stopForeground(STOP_FOREGROUND_REMOVE)
        if(!failed)VisualRuntime.phase(VisualPhase.OFF)
        super.onDestroy()
    }
    companion object{
        const val START="me.nooteen.visual.START"
        const val STOP="me.nooteen.visual.STOP"
        const val EXTRA_CODE="visual.code"
        const val EXTRA_DATA="visual.data"
        private const val NOTIFICATION=401
    }
}
