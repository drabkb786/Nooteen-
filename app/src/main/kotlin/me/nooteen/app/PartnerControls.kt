package me.nooteen.app

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import me.nooteen.design.*
import androidx.compose.ui.Alignment
import me.nooteen.partner.Protocol

data class PartnerUi(val fingerprint:String?=null,val identity:String?=null,
    val request:String?=null,val response:String?=null,val failed:Boolean=false)
@Composable
fun ShareToken(token:String,showQr:Boolean=true){
    val context=LocalContext.current
    val matrix=remember(token,showQr){
        if(showQr)runCatching{QRCodeWriter().encode(token,BarcodeFormat.QR_CODE,240,240)}.getOrNull()else null
    }
    if (matrix != null) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.widthIn(max = 240.dp).fillMaxWidth().aspectRatio(1f)) {
            drawRect(Color.White)
            val step = minOf(size.width / matrix.width, size.height / matrix.height)
            for (y in 0 until matrix.height) for (x in 0 until matrix.width) if (matrix.get(x, y))
                drawRect(Color.Black, Offset(x * step, y * step), Size(step, step))
        }
    }
    TokenText(token)
    OutlinedButton(onClick={
        val send=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,token)
        context.startActivity(Intent.createChooser(send,null))
    }){Text(copy(R.string.partner_share))}
}
@Composable
fun PartnerControls(ui:PartnerUi,busy:Boolean,self:Boolean,identity:()->Unit,pair:(String)->Unit,
    unpair:()->Unit,approve:(String)->Unit,reload:()->Unit){
    var key by remember{mutableStateOf("")}
    var request by remember{mutableStateOf("")}
    var reviewKey by remember{mutableStateOf<String?>(null)}
    var reviewRequest by remember{mutableStateOf<String?>(null)}
    val context=LocalContext.current
    val supportMessage=copy(R.string.partner_support_message)
    Panel{
        Text(copy(R.string.partner),style=MaterialTheme.typography.titleLarge)
        Text(copy(R.string.partner_scope))
        if(ui.failed){
            Text(copy(R.string.partner_failed),color=MaterialTheme.colorScheme.error)
            TextButton(onClick=reload,enabled=!busy){Text(copy(R.string.retry))}
        }
        if(self){
            Text(copy(R.string.partner_pair_title),style=MaterialTheme.typography.titleMedium)
            Text(copy(R.string.partner_pair_hint))
            if(ui.fingerprint!=null){TokenText(ui.fingerprint)
                OutlinedButton(onClick=unpair,enabled=!busy){Text(copy(R.string.partner_unpair))}}
            OutlinedTextField(key,{if(it.length<=Protocol.MAX_TOKEN)key=it},label={Text(copy(R.string.partner_key))},minLines=2,maxLines=4,modifier=Modifier.fillMaxWidth())
            val fingerprint=remember(key){runCatching{Protocol.fingerprint(key.trim())}.getOrNull()}
            Button(onClick={reviewKey=key.trim()},enabled=!busy && fingerprint!=null){Text(copy(R.string.partner_pair))}
            if(fingerprint!=null)TokenText(fingerprint)
        }
        Text(copy(R.string.partner_signer),style=MaterialTheme.typography.titleMedium)
        Text(copy(R.string.partner_signer_hint))
        Text(copy(R.string.partner_device_auth))
        OutlinedButton(onClick=identity,enabled=!busy){Text(copy(R.string.partner_identity))}
        ui.identity?.let{token->
            Text(copy(R.string.partner_fingerprint))
            TokenText(Protocol.fingerprint(token))
            ShareToken(token)
        }
        OutlinedTextField(request,{if(it.length<=Protocol.MAX_TOKEN)request=it},label={Text(copy(R.string.partner_request))},minLines=2,maxLines=4,modifier=Modifier.fillMaxWidth())
        val valid=remember(request){runCatching{Protocol.parse(request.trim())}.isSuccess}
        Button(onClick={reviewRequest=request.trim()},enabled=valid && !busy){Text(copy(R.string.partner_sign))}
        ui.response?.let{ShareToken(it)}
        if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
    }
    Panel{
        Text(copy(R.string.partner_support),style=MaterialTheme.typography.titleMedium)
        Text(copy(R.string.partner_support_hint))
        OutlinedButton(onClick={
            val send=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,supportMessage)
            context.startActivity(Intent.createChooser(send,null))
        }){Text(copy(R.string.partner_share))}
    }
    reviewKey?.let{token->AlertDialog(onDismissRequest={reviewKey=null},
        title={Text(copy(R.string.partner_pair))},
        text={Column(Modifier.fillMaxWidth()){Text(copy(R.string.partner_compare));TokenText(Protocol.fingerprint(token))}},
        confirmButton={TextButton(onClick={reviewKey=null;pair(token);key=""}){Text(copy(R.string.confirm))}},
        dismissButton={TextButton(onClick={reviewKey=null}){Text(copy(R.string.cancel))}})}
    reviewRequest?.let{token->AlertDialog(onDismissRequest={reviewRequest=null},
        title={Text(copy(R.string.partner_sign))},text = { me.nooteen.design.DialogText(copy(R.string.partner_review)) },
        confirmButton={TextButton(onClick={reviewRequest=null;approve(token);request=""}){Text(copy(R.string.confirm))}},
        dismissButton={TextButton(onClick={reviewRequest=null}){Text(copy(R.string.cancel))}})}
}
