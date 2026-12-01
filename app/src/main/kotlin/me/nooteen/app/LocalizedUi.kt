package me.nooteen.app

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale
import me.nooteen.domain.UiLanguage

private val UiResources = staticCompositionLocalOf<Resources> { error("LocalizedUi is required") }

@Composable
fun LocalizedUi(language: UiLanguage, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val locale = when(language) {
        UiLanguage.ENGLISH -> Locale.ENGLISH
        UiLanguage.ROMAN_URDU -> Locale.forLanguageTag("ur-Latn")
        UiLanguage.URDU -> Locale.forLanguageTag("ur-PK")
    }
    val resources = remember(context, configuration, locale) {
        context.createConfigurationContext(Configuration(configuration).apply { setLocale(locale) }).resources
    }
    CompositionLocalProvider(
        UiResources provides resources,
        LocalLayoutDirection provides if(language == UiLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr,
        content = content
    )
}

@Composable
fun copy(@StringRes id: Int): String = UiResources.current.getString(id)
