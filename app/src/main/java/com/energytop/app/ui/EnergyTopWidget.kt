package com.energytop.app.widget

import android.content.Context
import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.energytop.app.data.EnergyRepository

private val KEY_CANS = intPreferencesKey("energytop_cans")
private val KEY_CAFFEINE = intPreferencesKey("energytop_caffeine")
private val KEY_TOP_DRINK = stringPreferencesKey("energytop_top_drink")

private val DrinkIdKey = ActionParameters.Key<Int>("drink_id")

class EnergyTopWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = EnergyRepository()
        val defaultTop = repository.getAllDrinks().maxByOrNull { it.ratingScore }

        provideContent {
            val prefs = currentState<Preferences>()
            val cans = prefs[KEY_CANS] ?: 0
            val caffeine = prefs[KEY_CAFFEINE] ?: 0
            val topDrinkName = prefs[KEY_TOP_DRINK] ?: (defaultTop?.name ?: "Red Bull Pink Edition")
            val topDrinkId = defaultTop?.id ?: 1

            EnergyTopWidgetContent(
                topDrinkName = topDrinkName,
                cansCount = cans,
                caffeineMg = caffeine,
                onAddTopDrink = actionRunCallback<AddDrinkWidgetAction>(
                    parameters = actionParametersOf(DrinkIdKey to topDrinkId)
                ),
                onResetPack = actionRunCallback<ResetWidgetPackAction>()
            )
        }
    }
}

@Composable
private fun EnergyTopWidgetContent(
    topDrinkName: String,
    cansCount: Int,
    caffeineMg: Int,
    onAddTopDrink: Action,
    onResetPack: Action
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color.parseColor("#0E1320")))
            .padding(14.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Text(
            text = "ENERGYTOP • ВІДЖЕТ",
            style = TextStyle(
                color = ColorProvider(Color.parseColor("#00F5D4")),
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = "Топ: $topDrinkName",
            style = TextStyle(
                color = ColorProvider(Color.parseColor("#F3F6FF")),
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = "Банок: $cansCount  •  Кофеїн: $caffeineMg мг",
            style = TextStyle(
                color = ColorProvider(Color.parseColor("#8B95B2"))
            )
        )
        Spacer(modifier = GlanceModifier.height(10.dp))
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "+1 У ПАК",
                modifier = GlanceModifier
                    .background(ColorProvider(Color.parseColor("#00F5D4")))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clickable(onAddTopDrink),
                style = TextStyle(
                    color = ColorProvider(Color.parseColor("#041016")),
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = "Скинути",
                modifier = GlanceModifier
                    .background(ColorProvider(Color.parseColor("#151C2E")))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .clickable(onResetPack),
                style = TextStyle(
                    color = ColorProvider(Color.parseColor("#F3F6FF"))
                )
            )
        }
    }
}

class AddDrinkWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val repository = EnergyRepository()
        val drinkId = parameters[DrinkIdKey]
        val drink = repository.getAllDrinks().firstOrNull { it.id == drinkId }
            ?: repository.getAllDrinks().first()

        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val nextCans = (prefs[KEY_CANS] ?: 0) + 1
            val nextCaffeine = (prefs[KEY_CAFFEINE] ?: 0) + drink.caffeineMg
            prefs.toMutablePreferences().apply {
                this[KEY_CANS] = nextCans
                this[KEY_CAFFEINE] = nextCaffeine
                this[KEY_TOP_DRINK] = drink.name
            }
        }
        EnergyTopWidget().update(context, glanceId)
    }
}

class ResetWidgetPackAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                this[KEY_CANS] = 0
                this[KEY_CAFFEINE] = 0
            }
        }
        EnergyTopWidget().update(context, glanceId)
    }
}

class EnergyTopWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = EnergyTopWidget()
}
