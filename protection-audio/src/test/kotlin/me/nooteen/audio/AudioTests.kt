package me.nooteen.audio

import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class AudioTests {
    private fun wave(rate:Int=16000,channels:Int=1,seconds:Int=1):ByteArray {
        val size=rate*channels*seconds*2
        return ByteBuffer.allocate(44+size).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray());putInt(36+size);put("WAVEfmt ".toByteArray());putInt(16)
            putShort(1);putShort(channels.toShort());putInt(rate);putInt(rate*channels*2)
            putShort((channels*2).toShort());putShort(16);put("data".toByteArray());putInt(size)
            repeat(size/2){putShort(8192)}
        }.array()
    }
    @Test fun pcmConversion(){
        for(rate in listOf(16000,22050,24000,32000,44100,48000))for(channels in 1..2){
            val r=WaveReader.scan(ByteArrayInputStream(wave(rate,channels))){ window ->
                assertEquals(16000,window.size);assertTrue(window.all{it==0.25f})
            }
            assertEquals(1,r.windows);assertFalse(r.truncated)
        }
    }
    @Test fun capsDuration(){
        val r=WaveReader.scan(ByteArrayInputStream(wave(seconds=31))){}
        assertEquals(30,r.windows);assertTrue(r.truncated)
    }
    @Test fun rejectsBadInput(){
        for(bytes in listOf(ByteArray(4),wave(11025),wave().copyOf(50))){
            assertTrue(runCatching{WaveReader.scan(ByteArrayInputStream(bytes)){}}.isFailure)
        }
    }
    @Test fun decisionAndSilence(){
        assertTrue(AudioDecision.quiet(FloatArray(16000)))
        assertEquals(AudioSignal.INVALID,AudioDecision.classify(floatArrayOf(Float.NaN,1f)))
        assertEquals(AudioSignal.INVALID,AudioDecision.classify(floatArrayOf(0.8f,0.8f)))
        assertEquals(AudioSignal.UNCERTAIN,AudioDecision.classify(floatArrayOf(0.3f,0.7f)))
        val gate=AudioGate()
        assertFalse(gate.observe(AudioSignal.HIGH));assertFalse(gate.observe(AudioSignal.HIGH))
        assertFalse(gate.observe(AudioSignal.QUIET));assertFalse(gate.observe(AudioSignal.HIGH))
        assertFalse(gate.observe(AudioSignal.HIGH));assertTrue(gate.observe(AudioSignal.HIGH))
    }
    @Test fun fusionNeedsSameMediaAndTime(){
        assertEquals(CombinedAdvisory.NONE,EvidenceFusion.decide(false,true,true,1000,1000))
        assertEquals(CombinedAdvisory.NONE,EvidenceFusion.decide(true,true,true,1000,4000))
        assertEquals(CombinedAdvisory.REVIEW,EvidenceFusion.decide(true,true,false,1000,1000))
        assertEquals(CombinedAdvisory.SUPPORT,EvidenceFusion.decide(true,true,true,1000,2000))
    }
}
