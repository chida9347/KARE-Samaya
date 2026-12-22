package in_.kare
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

val Mint = Color(0xFF65D6AD); val Cyan = Color(0xFF22E1F0); val Coral = Color(0xFFFF8A8A)
val Amber = Color(0xFFF2C46B); val Ink = Color(0xFF06182E); val Soft = Color(0xFFB7C9E2)

/** Dark see-through tint over the phone wallpaper. */
@Composable fun Backdrop(content: @Composable BoxScope.() -> Unit) = Box(Modifier.fillMaxSize().background(
  Brush.verticalGradient(listOf(Color(0xCC06132B), Color(0x99103A66), Color(0xD9061A30)))), content = content)

@Composable fun GlassCard(content: @Composable ColumnScope.() -> Unit) {
  val shape = RoundedCornerShape(26.dp)
  Column(Modifier.fillMaxWidth().clip(shape).background(Color(0x1FA9C8FF))
    .border(1.dp, Color(0x40FFFFFF), shape).padding(20.dp), Arrangement.spacedBy(6.dp), content = content)
}

@Composable fun Pill(label: String, on: Boolean, enabled: Boolean = true, accent: Color = Mint, click: () -> Unit) {
  val shape = RoundedCornerShape(50)
  val fill = if (on) Brush.horizontalGradient(listOf(accent, if (accent == Mint) Cyan else accent))
    else Brush.horizontalGradient(listOf(Color(0x1FFFFFFF), Color(0x1FFFFFFF)))
  Text(label, Modifier.alpha(if (enabled) 1f else 0.4f).clip(shape).background(fill)
    .border(1.dp, Color(0x55FFFFFF), shape).clickable(enabled = enabled, onClick = click)
    .padding(horizontal = 16.dp, vertical = 10.dp), color = if (on) Ink else Color.White, fontWeight = FontWeight.Medium)
}
