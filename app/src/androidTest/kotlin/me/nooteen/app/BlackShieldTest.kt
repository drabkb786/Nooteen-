package me.nooteen.app

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import me.nooteen.design.NooteenTheme
import me.nooteen.domain.UiLanguage
import me.nooteen.response.*
import android.os.SystemClock
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BlackShieldTest {
    @get:Rule val compose=createComposeRule()
    @Test fun explicitStartAndImmediateExit(){
        compose.setContent{
            var session by remember{mutableStateOf<PauseSession?>(null)}
            NooteenTheme(true){
                LocalizedUi(UiLanguage.ENGLISH){
                    val active=session
                    if(active!=null)BlackShieldScreen(active){session=null}
                    else ResponseControls(setOf(Advisory.LOCAL_DNS_BLOCK),true){
                        session=PauseSession.start(SystemClock.elapsedRealtime(),it)
                    }
                }
            }
        }
        compose.onNodeWithText("Start a recovery break").performClick()
        compose.onNodeWithText("Confirm").performClick()
        compose.onNodeWithText("End break now").performScrollTo().performClick()
        compose.onNodeWithText("Start a recovery break").assertExists()
    }
}
