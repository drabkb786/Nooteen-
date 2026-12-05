package me.nooteen.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Midnight = Color(0xFF0B1019)
private val Emerald = Color(0xFF37E8A0)
private val NightScheme = darkColorScheme(
    primary = Emerald, onPrimary = Color(0xFF05291B),
    primaryContainer = Color(0xFF163A2B), onPrimaryContainer = Color(0xFFB7F8D7),
    secondary = Color(0xFF80D5D6), onSecondary = Color(0xFF073637),
    background = Midnight, onBackground = Color(0xFFF0F4F8),
    surface = Color(0xFF141E2A), onSurface = Color(0xFFEAF0F5),
    surfaceVariant = Color(0xFF263344), onSurfaceVariant = Color(0xFFBBC8D5),
    surfaceContainer = Color(0xFF141E2A), surfaceContainerHigh = Color(0xFF1E2938),
    outline = Color(0xFF8393A5), outlineVariant = Color(0xFF394656),
    error = Color(0xFFFFB4BE), onError = Color(0xFF570D21),
    errorContainer = Color(0xFF472632), onErrorContainer = Color(0xFFFFD9DF)
)
private val DayScheme = lightColorScheme(
    primary = Color(0xFF086343), onPrimary = Color.White,
    primaryContainer = Color(0xFFD3F5E5), onPrimaryContainer = Color(0xFF073A29),
    secondary = Color(0xFF00696D), onSecondary = Color.White,
    background = Color(0xFFF4F7F6), onBackground = Color(0xFF17271F),
    surface = Color.White, onSurface = Color(0xFF17271F),
    surfaceVariant = Color(0xFFE5EDE9), onSurfaceVariant = Color(0xFF41554C),
    surfaceContainer = Color(0xFFEAF2EE), surfaceContainerHigh = Color(0xFFE0EAE5),
    outline = Color(0xFF61766A), outlineVariant = Color(0xFFB9C9BF),
    error = Color(0xFF9C2142), onError = Color.White,
    errorContainer = Color(0xFFFDE4E9), onErrorContainer = Color(0xFF70112C)
)
private val Type = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 22.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 21.sp)
)

@Composable
fun NooteenTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) NightScheme else DayScheme, typography = Type,
        shapes = Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(32.dp)), content = content)
}

@Composable
fun BrandMark(modifier: Modifier = Modifier) {
    val tint = MaterialTheme.colorScheme.primary
    Canvas(modifier.size(48.dp)) {
        val p = Path().apply {
            moveTo(50f, 50f)
            cubicTo(33f, 24f, 10f, 30f, 10f, 50f)
            cubicTo(10f, 70f, 33f, 76f, 50f, 50f)
            cubicTo(67f, 24f, 90f, 30f, 90f, 50f)
            cubicTo(90f, 70f, 67f, 76f, 50f, 50f)
        }
        scale(size.width / 100f, size.height / 100f, Offset.Zero) {
            drawPath(p, tint, style = Stroke(7f, cap = StrokeCap.Round))
            drawLine(tint, Offset(89f, 12f), Offset(89f, 28f), 4f, StrokeCap.Round)
            drawLine(tint, Offset(81f, 20f), Offset(97f, 20f), 4f, StrokeCap.Round)
        }
    }
}

enum class Glyph { HOME, SHIELD, HEART, CHART, SETTINGS, INFO, LOCK, ARROW }
@Composable
fun NooteenGlyph(glyph: Glyph, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.size(24.dp)) {
        scale(size.width / 24f, size.height / 24f, Offset.Zero) {
            fun line(x: Float, y: Float, a: Float, b: Float) =
                drawLine(color, Offset(x, y), Offset(a, b), 1.7f, StrokeCap.Round)
            fun path(block: Path.() -> Unit) =
                drawPath(Path().apply(block), color, style = Stroke(1.7f, cap = StrokeCap.Round))
            when (glyph) {
                Glyph.HOME -> path { moveTo(3f,11f); lineTo(12f,3f); lineTo(21f,11f); lineTo(19f,11f); lineTo(19f,21f); lineTo(5f,21f); lineTo(5f,11f); close() }
                Glyph.SHIELD -> path { moveTo(12f,3f); lineTo(20f,6f); lineTo(20f,12f); quadraticTo(20f,18f,12f,22f); quadraticTo(4f,18f,4f,12f); lineTo(4f,6f); close() }
                Glyph.HEART -> path { moveTo(12f,21f); cubicTo(9f,18f,2f,13f,2f,8f); cubicTo(2f,2f,9f,2f,12f,7f); cubicTo(15f,2f,22f,2f,22f,8f); cubicTo(22f,13f,15f,18f,12f,21f); close() }
                Glyph.CHART -> { line(4f,20f,21f,20f); line(7f,17f,7f,12f); line(12f,17f,12f,8f); line(17f,17f,17f,4f) }
                Glyph.SETTINGS -> { drawCircle(color, 5f, Offset(12f,12f), style=Stroke(1.7f)); line(12f,2f,12f,5f); line(12f,19f,12f,22f); line(2f,12f,5f,12f); line(19f,12f,22f,12f); line(5f,5f,7f,7f); line(17f,17f,19f,19f); line(5f,19f,7f,17f); line(17f,7f,19f,5f) }
                Glyph.INFO -> { drawCircle(color,9f,Offset(12f,12f),style=Stroke(1.7f)); line(12f,11f,12f,17f); drawCircle(color,1f,Offset(12f,7f)) }
                Glyph.LOCK -> path { moveTo(5f,10f); lineTo(19f,10f); lineTo(19f,21f); lineTo(5f,21f); close(); moveTo(8f,10f); lineTo(8f,7f); quadraticTo(8f,3f,12f,3f); quadraticTo(16f,3f,16f,7f); lineTo(16f,10f) }
                Glyph.ARROW -> scale(if (rtl) -1f else 1f, 1f, Offset(12f, 12f)) {
                    line(5f,12f,19f,12f); line(14f,7f,19f,12f); line(19f,12f,14f,17f)
                }
            }
        }
    }
}
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}
@Composable
fun StatusPill(label: String, active: Boolean = false, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(modifier.widthIn(max = 560.dp).background(if(active) scheme.primaryContainer else scheme.surfaceVariant,
        RoundedCornerShape(100.dp)).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Canvas(Modifier.size(8.dp)) { drawCircle(if(active) scheme.primary else scheme.onSurfaceVariant) }
        Text(label, color = if(active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium)
    }
}


@Composable
fun ChoiceOption(label: String, selected: Boolean, enabled: Boolean = true,
    supporting: String? = null, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
        .background(if (selected) scheme.primaryContainer else scheme.surface)
        .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
        .heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RadioButton(selected, onClick = null, enabled = enabled)
        Column(Modifier.weight(1f).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                style = MaterialTheme.typography.bodyLarge)
            if (supporting != null) Text(supporting, color = scheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun ToggleOption(label: String, checked: Boolean, enabled: Boolean = true, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
        .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = change)
        .heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceChips(options: List<T>, selected: T, label: @Composable (T) -> String,
    enabled: Boolean = true, onSelect: (T) -> Unit) {
    FlowRow(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val active = option == selected
            Surface(shape = MaterialTheme.shapes.medium,
                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                contentColor = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.clip(MaterialTheme.shapes.medium)
                    .selectable(active, enabled = enabled, role = Role.RadioButton, onClick = { onSelect(option) })) {
                Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                    Text(label(option), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun MetricGrid(values: List<Pair<String, String>>) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = if (maxWidth < 280.dp || fontScale > 1.3f) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            values.chunked(columns).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    group.forEach { (label, value) ->
                        Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    repeat(columns - group.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
fun SectionLink(label: String, glyph: Glyph, supporting: String? = null, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))) {
        Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
                NooteenGlyph(glyph, Modifier.padding(10.dp), MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                if (supporting != null) Text(supporting, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            NooteenGlyph(Glyph.ARROW, Modifier.size(20.dp), MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}


@Composable
fun TokenText(token: String) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        SelectionContainer {
            Text(token, Modifier.fillMaxWidth().heightIn(max = 144.dp).verticalScroll(rememberScrollState()).padding(12.dp),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace, textDirection = TextDirection.Ltr))
        }
    }
}

@Composable
fun DialogText(text: String) {
    Text(text, Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()))
}
