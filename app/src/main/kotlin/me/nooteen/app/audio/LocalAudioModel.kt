package me.nooteen.app.audio

import android.content.Context
import org.json.JSONObject
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.DataType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import me.nooteen.audio.*

/** Only reviewed packaged binary waveform model. YAMNet alone is not this model. */
internal class LocalAudioModel private constructor(private val engine:Interpreter,
    private val model:ByteBuffer):AutoCloseable {
    private val input=ByteBuffer.allocateDirect(WaveReader.WINDOW*4).order(ByteOrder.nativeOrder())
    private val output=Array(1){FloatArray(2)}
    fun infer(window:FloatArray):AudioSignal {
        if(AudioDecision.quiet(window))return AudioSignal.QUIET
        input.clear()
        try{
            window.forEach{input.putFloat(it)};input.rewind()
            engine.run(input,output)
            return AudioDecision.classify(output[0])
        }finally{input.clear();while(input.hasRemaining())input.put(0.toByte());input.clear();output[0].fill(0f)}
    }
    override fun close(){engine.close();model.clear()}
    companion object{
        fun packaged(context:Context):Boolean=try{
            val files=context.assets.list("audio").orEmpty()
            listOf("reviewed.tflite","reviewed.json","MODEL-LICENSE.txt","MODEL-REVIEW.txt").all{it in files}
        }catch(_:Exception){false}
        fun open(context:Context):LocalAudioModel{
            val meta=JSONObject(context.assets.open("audio/reviewed.json").bufferedReader().use{it.readText()})
            require(meta.getString("contract")=="pcm16k-f32-16000-softmax2-v1")
            val length=meta.getInt("bytes");require(length in 1024..32*1024*1024)
            val expected=meta.getString("sha256");require(expected.matches(Regex("[0-9a-f]{64}")))
            val data=ByteBuffer.allocateDirect(length).order(ByteOrder.nativeOrder())
            val hash=MessageDigest.getInstance("SHA-256");val scratch=ByteArray(8192)
            try{context.assets.open("audio/reviewed.tflite").use{stream->
                while(true){val n=stream.read(scratch);if(n<0)break;require(n>0 && n<=data.remaining());hash.update(scratch,0,n);data.put(scratch,0,n)}
            }}finally{scratch.fill(0)}
            require(data.position()==length && hash.digest().joinToString(""){"%02x".format(it.toInt() and 255)}==expected)
            data.rewind()
            val interpreter=Interpreter(data,Interpreter.Options().setNumThreads(2))
            try{
                require(interpreter.inputTensorCount==1 && interpreter.outputTensorCount==1)
                require(interpreter.getInputTensor(0).shape().contentEquals(intArrayOf(1,16000)))
                require(interpreter.getOutputTensor(0).shape().contentEquals(intArrayOf(1,2)))
                require(interpreter.getInputTensor(0).dataType()==DataType.FLOAT32 && interpreter.getOutputTensor(0).dataType()==DataType.FLOAT32)
                return LocalAudioModel(interpreter,data)
            }catch(e:Exception){interpreter.close();throw e}
        }
    }
}
