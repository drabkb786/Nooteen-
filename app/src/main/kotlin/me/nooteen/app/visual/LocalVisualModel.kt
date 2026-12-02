package me.nooteen.app.visual

import android.content.Context
import android.media.Image
import android.graphics.PixelFormat
import org.tensorflow.lite.DataType
import org.tensorflow.lite.Interpreter
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import me.nooteen.visual.VisualDecision
import me.nooteen.visual.VisualVerdict

/** A reviewed, build-time packaged model only. Never imports a runtime downloaded model. */
internal class LocalVisualModel private constructor(private val engine: Interpreter,
    private val modelBytes: ByteBuffer) : AutoCloseable {
    private val input=ByteBuffer.allocateDirect(SIDE*SIDE*3*4).order(ByteOrder.nativeOrder())
    private val output=Array(1){FloatArray(5)}
    fun infer(image: Image): VisualVerdict {
        require(image.format==PixelFormat.RGBA_8888)
        val plane=image.planes.single()
        val src=plane.buffer
        val base=src.position()
        val row=plane.rowStride
        val pixel=plane.pixelStride
        require(pixel>=4 && row>0 && image.width>0 && image.height>0)
        input.clear()
        var low=255
        var high=0
        try {
            for(y in 0 until SIDE) for(x in 0 until SIDE) {
                val yy=(y.toLong()*image.height/SIDE).toInt()
                val xx=(x.toLong()*image.width/SIDE).toInt()
                val offset=base.toLong()+yy.toLong()*row+xx.toLong()*pixel
                require(offset>=base && offset+2<src.limit())
                val p=offset.toInt()
                val r=src.get(p).toInt() and 255
                val g=src.get(p+1).toInt() and 255
                val b=src.get(p+2).toInt() and 255
                low=minOf(low,r,g,b); high=maxOf(high,r,g,b)
                input.putFloat(r/255f);input.putFloat(g/255f);input.putFloat(b/255f)
            }
            // Uniform/blank frames may be protected content. Never treat them as safe evidence.
            if(high-low<3) return VisualVerdict.INVALID
            input.rewind()
            engine.run(input,output)
            return VisualDecision.classify(output[0])
        } finally {
            input.clear()
            while(input.hasRemaining())input.put(0.toByte())
            input.clear()
            output[0].fill(0f)
        }
    }
    override fun close() { engine.close(); modelBytes.clear() }
    companion object {
        private const val SIDE=224
        private const val MAX_BYTES=32*1024*1024
        private const val MODEL="visual/reviewed.tflite"
        private const val META="visual/reviewed.json"
        fun packaged(context: Context): Boolean = try {
            val items=context.assets.list("visual").orEmpty()
            listOf("reviewed.tflite","reviewed.json","MODEL-LICENSE.txt","MODEL-REVIEW.txt").all{it in items}
        } catch(_:Exception){false}
        fun open(context: Context): LocalVisualModel {
            val meta=JSONObject(context.assets.open(META).bufferedReader().use { it.readText() })
            require(meta.getString("contract")=="rgb224-f32-softmax5-v1")
            val expected=meta.getString("sha256")
            require(expected.matches(Regex("[a-f0-9]{64}")))
            val length=meta.getInt("bytes")
            require(length in 1024..MAX_BYTES)
            val bytes=ByteBuffer.allocateDirect(length).order(ByteOrder.nativeOrder())
            val digest=MessageDigest.getInstance("SHA-256")
            val chunk=ByteArray(8192)
            try {
                context.assets.open(MODEL).use { stream ->
                    while(true){
                        val n=stream.read(chunk)
                        if(n<0)break
                        if(n==0)continue
                        require(n<=bytes.remaining())
                        digest.update(chunk,0,n);bytes.put(chunk,0,n)
                    }
                }
            }finally{chunk.fill(0)}
            require(bytes.position()==length)
            val actual=digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
            require(actual==expected)
            bytes.rewind()
            val engine=Interpreter(bytes,Interpreter.Options().setNumThreads(2))
            try{
                require(engine.inputTensorCount==1 && engine.outputTensorCount==1)
                require(engine.getInputTensor(0).shape().contentEquals(intArrayOf(1,SIDE,SIDE,3)))
                require(engine.getInputTensor(0).dataType()==DataType.FLOAT32)
                require(engine.getOutputTensor(0).shape().contentEquals(intArrayOf(1,5)))
                require(engine.getOutputTensor(0).dataType()==DataType.FLOAT32)
                return LocalVisualModel(engine,bytes)
            }catch(e:Exception){engine.close();throw e}
        }
    }
}
