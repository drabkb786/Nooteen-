package me.nooteen.audio

import java.io.InputStream
import java.io.EOFException

/** Strict bounded PCM WAV parser. No compressed audio, metadata persistence, or capture. */
object WaveReader {
    const val RATE = 16000
    const val WINDOW = 16000
    const val MAX_SECONDS = 30
    private const val MAX_RIFF = 64L * 1024 * 1024
    private fun u16(b: ByteArray,p:Int)= (b[p].toInt() and 255) or ((b[p+1].toInt() and 255) shl 8)
    private fun u32(b:ByteArray,p:Int)=u16(b,p).toLong() or (u16(b,p+2).toLong() shl 16)
    private fun tag(b:ByteArray,p:Int)=String(b,p,4,Charsets.US_ASCII)
    private fun read(input:InputStream,b:ByteArray,n:Int=b.size) {
        var p=0
        while(p<n){ val k=input.read(b,p,n-p); if(k<=0)throw EOFException("Incomplete WAV");p+=k }
    }
    private fun skip(input:InputStream,n:Long,check:()->Unit) {
        var left=n;val b=ByteArray(4096)
        try{while(left>0){check();val k=minOf(left,b.size.toLong()).toInt();read(input,b,k);left-=k}}
        finally{b.fill(0)}
    }
    data class Result(val windows:Int,val truncated:Boolean)
    fun scan(input:InputStream, check:()->Unit={}, onWindow:(FloatArray)->Unit):Result {
        val header=ByteArray(12);read(input,header)
        require(tag(header,0)=="RIFF" && tag(header,8)=="WAVE")
        var remaining=u32(header,4)-4
        require(remaining in 8..MAX_RIFF)
        var rate=0;var channels=0;var align=0
        var chunks=0;var metadata=0L
        val chunk=ByteArray(8)
        while(remaining>=8 && chunks++<128){
            check();read(input,chunk);remaining-=8
            val size=u32(chunk,4);val padded=size+(size and 1)
            require(padded<=remaining)
            when(tag(chunk,0)){
                "fmt " -> {
                    require(rate==0 && size in 16..4096)
                    val fmt=ByteArray(16);read(input,fmt)
                    require(u16(fmt,0)==1 && u16(fmt,14)==16)
                    channels=u16(fmt,2);rate=u32(fmt,4).toInt();align=u16(fmt,12)
                    require(channels in 1..2 && rate in setOf(16000,22050,24000,32000,44100,48000) && align==channels*2)
                    require(u32(fmt,8)==rate.toLong()*align)
                    skip(input,padded-16,check)
                }
                "data" -> {
                    require(rate>0 && size%align==0L)
                    val frames=size/align
                    val available=frames/rate
                    require(available>=1){"Need at least one full second"}
                    val count=minOf(available,MAX_SECONDS.toLong()).toInt()
                    val raw=ByteArray(rate*align)
                    val window=FloatArray(WINDOW)
                    try {
                        repeat(count){
                            check();read(input,raw)
                            for(i in window.indices){
                                // Area-weighted box average for integer and fractional ratios.
                                val from=i.toLong()*rate; val to=(i+1L)*rate
                                val first=(from/RATE).toInt(); val last=((to-1)/RATE).toInt()
                                var weighted=0L
                                for(j in first..last){
                                    val weight=minOf(to,(j+1L)*RATE)-maxOf(from,j.toLong()*RATE)
                                    for(c in 0 until channels){
                                        val offset=(j*channels+c)*2
                                        weighted+=u16(raw,offset).toShort().toInt()*weight
                                    }
                                }
                                window[i]=weighted.toFloat()/(32768f*rate*channels)
                            }
                            check();onWindow(window);window.fill(0f);raw.fill(0)
                        }
                        return Result(count,frames>count.toLong()*rate)
                    }finally{raw.fill(0);window.fill(0f)}
                }
                else -> {metadata+=padded;require(metadata<=1024*1024);skip(input,padded,check)}
            }
            remaining-=padded
        }
        error("No supported PCM data chunk")
    }
}
