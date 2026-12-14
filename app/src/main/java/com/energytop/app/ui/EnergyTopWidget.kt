package com.energytop.app.ui

import android.content.Context
import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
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
private val KEY_TOP_ID = intPreferencesKey("energytop_top_id")

private val DrinkIdKey = ActionParameters.Key<Int>("drink_id")

private val BgDark = ColorProvider(Color.parseColor("#0A0D16"))
private val CardDark = ColorProvider(Color.parseColor("#131929"))
private val CyanAccent = ColorProvider(Color.parseColor("#00F5D4"))
private val PinkAccent = ColorProvider(Color.parseColor("#FF2A85"))
private val TextBright = ColorProvider(Color.parseColor("#F5F8FF"))
private val TextDim = ColorProvider(Color.parseColor("#94A0BE"))
private val DarkInk = ColorProvider(Color.parseColor("#041016"))

private data class WidgetSnapshot(
    val cans: Int,
    val caffeine: Int,
    val topDrinkName: String,
    val topDrinkId: Int
)

private fun readSnapshot(prefs: Preferences?): WidgetSnapshot {
    val fallbackName = "Red Bull Pink Edition"
    val fallbackId = 1
    return WidgetSnapshot(
        cans = prefs?.get(KEY_CANS) ?: 0,
        caffeine = prefs?.get(KEY_CAFFEINE) ?: 0,
        topDrinkName = prefs?.get(KEY_TOP_DRINK) ?: fallbackName,
        topDrinkId = prefs?.get(KEY_TOP_ID) ?: fallbackId
    )
}

class EnergyTopMiniWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = runCatching { currentState<Preferences>() }.getOrNull()
            val snap = readSnapshot(prefs)
            val addAction = actionRunCallback<AddDrinkWidgetAction>(
                parameters = actionParametersOf(DrinkIdKey to snap.topDrinkId)
            )
            MiniWidgetContent(
                cans = snap.cans,
                caffeine = snap.caffeine,
                onAddClick = addAction
            )
        }
    }
}

class EnergyTopFullWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val prefs = runCatching { currentState<Preferences>() }.getOrNull()
            val snap = readSnapshot(prefs)
            val size = LocalSize.current
            val compactMode = size.height < 110.dp

            val addAction = actionRunCallback<AddDrinkWidgetAction>(
                parameters = actionParametersOf(DrinkIdKey to snap.topDrinkId)
            )
            val resetAction = actionRunCallback<ResetWidgetPackAction>()

            if (compactMode) {
                MiniWidgetContent(
                    cans = snap.cans,
                    caffeine = snap.caffeine,
                    onAddClick = addAction
                )
            } else {
                FullWidgetContent(
                    snapshot = snap,
                    onAddClick = addAction,
                    onResetClick = resetAction
                )
            }
        }
    }
}

@Composable
private fun MiniWidgetContent(
    cans: Int,
    caffeine: Int,
    onAddClick: Action
) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(BgDark)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = "ENERGYTOP",
                style = TextStyle(
                    color = CyanAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "$cans бан. • $caffeine мг",
                style = TextStyle(
                    color = TextBright,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(modifier = GlanceModifier.width(10.dp))
        Text(
            text = "+1",
            modifier = GlanceModifier
                .background(CyanAccent)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .clickable(onAddClick),
            style = TextStyle(
                color = DarkInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun FullWidgetContent(
    snapshot: WidgetSnapshot,
    onAddClick: Action,
    onResetClick: Action
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(BgDark)
            .padding(14.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "ENERGYTOP",
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = CyanAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "${snapshot.caffeine} мг",
                style = TextStyle(
                    color = PinkAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        Text(
            text = snapshot.topDrinkName,
            style = TextStyle(
                color = TextBright,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        )

        Spacer(modifier = GlanceModifier.height(2.dp))

        Text(
            text = "У паку зараз: ${snapshot.cans} банок",
            style = TextStyle(
                color = TextDim,
                fontSize = 12.sp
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
                    .background(CyanAccent)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .clickable(onAddClick),
                style = TextStyle(
                    color = DarkInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = "Скинути",
                modifier = GlanceModifier
                    .background(CardDark)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .clickable(onResetClick),
                style = TextStyle(
                    color = TextBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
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
        val drinks = runCatching { EnergyRepository().getAllDrinks() }.getOrDefault(emptyList())
        val requestedId = parameters[DrinkIdKey]
        val drink = drinks.firstOrNull { it.id == requestedId } ?: drinks.firstOrNull()
        val addCaffeine = drink?.caffeineMg ?: 80
        val drinkName = drink?.name ?: "Red Bull Pink Edition"
        val drinkId = drink?.id ?: 1

        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val currentCans = prefs[KEY_CANS] ?: 0
            val currentCaffeine = prefs[KEY_CAFFEINE] ?: 0
            prefs.toMutablePreferences().apply {
                this[KEY_CANS] = currentCans + 1
                this[KEY_CAFFEINE] = currentCaffeine + addCaffeine
                this[KEY_TOP_DRINK] = drinkName
                this[KEY_TOP_ID] = drinkId
            }
        }
        EnergyTopMiniWidget().update(context, glanceId)
        EnergyTopFullWidget().update(context, glanceId)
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
        EnergyTopMiniWidget().update(context, glanceId)
        EnergyTopFullWidget().update(context, glanceId)
    }
}

class EnergyTopMiniWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = EnergyTopMiniWidget()
}

class EnergyTopFullWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = EnergyTopFullWidget()
}
