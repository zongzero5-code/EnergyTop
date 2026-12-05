package com.energytop.app.widget

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.energytop.app.MainActivity
import com.energytop.app.data.AppDatabase
import com.energytop.app.data.Prefs
import com.energytop.app.util.TimeUtil
import kotlinx.coroutines.flow.first

/** Віджет на робочий стіл: сьогодні / місяць / всього. Преміум додає "топ напій дня". */
class EnergyWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = AppDatabase.get(context).dao()
        val settings = Prefs(context).current()

        val dayStart = TimeUtil.startOfDay()
        val day = dao.scansSinceOnce(dayStart)
        val month = dao.scansSinceOnce(TimeUtil.startOfMonth())
        val all = dao.scansSinceOnce(0L)
        val topToday = if (settings.premium) {
            dao.topDrinks(dayStart, 1).first().firstOrNull()?.name
        } else null

        provideContent {
            GlanceTheme {
                WidgetContent(day, month, all, topToday)
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun WidgetContent(day: Int, month: Int, all: Int, topToday: String?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.background)
            .cornerRadius(20.dp)
            .padding(12.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "⚡ EnergyTop",
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = GlanceTheme.colors.primary
            )
        )
        Spacer(GlanceModifier.height(6.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Stat("Сьогодні", day)
            Stat("Місяць", month)
            Stat("Всього", all)
        }
        if (topToday != null) {
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = "🏆 $topToday",
                maxLines = 1,
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onBackground)
            )
        }
    }
}

@androidx.compose.runtime.Composable
private fun RowScope.Stat(label: String, value: Int) {
    Column(
        modifier = GlanceModifier.defaultWeight(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value.toString(),
            style = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = GlanceTheme.colors.onBackground
            )
        )
        Text(
            text = label,
            style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onBackground)
        )
    }
}

class EnergyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = EnergyWidget()
}
