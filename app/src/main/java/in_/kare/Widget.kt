package in_.kare
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.*
import androidx.glance.action.*
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import java.time.*

class TodayWidget : GlanceAppWidget() {
  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val table = Store(context).timetable()
    provideContent {
      val s = stateAt(table, LocalDate.now().dayName(), hhmm(LocalTime.now()))
      val white = TextStyle(color = ColorProvider(Color.White))
      Column(GlanceModifier.fillMaxSize().background(Color(0xFF0B1F3A)).padding(12.dp).clickable(actionStartActivity<MainActivity>())) {
        Row { Image(ImageProvider(R.drawable.logo), "logo", GlanceModifier.size(32.dp)); Text(s.message, style = white) }
        s.current?.let { Text("${it.title} ${it.room ?: ""} till ${it.end}", style = white) }
        s.next?.let { Text("Next ${it.start}: ${it.title} ${it.room ?: ""}", style = white) }
      }
    }
  }
}
class WidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = TodayWidget() }
