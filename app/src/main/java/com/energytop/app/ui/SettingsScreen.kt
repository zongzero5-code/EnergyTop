package com.energytop.app.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.energytop.app.ui.theme.AccentOptions
import com.energytop.app.ui.theme.StatusEmojis
import com.energytop.app.ui.theme.ThemeMode

private const val PREMIUM_BENEFITS =
    "• Емодзі-статус біля твого ніка в топах\n" +
        "• 4 додаткові кольори акценту\n" +
        "• Топ-напій дня у віджеті\n" +
        "• Одноразова оплата, без підписки"

@Composable
fun SettingsScreen(vm: MainViewModel, pad: PaddingValues) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val price by vm.price.collectAsStateWithLifecycle()
    val activity = LocalContext.current as Activity

    var nick by remember(s.nickname) { mutableStateOf(s.nickname) }
    var showPremium by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(pad),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard("Нікнейм") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = nick,
                        onValueChange = { nick = it.take(20) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { vm.setNickname(nick) }) { Text("OK") }
                }
            }
        }

        item {
            SectionCard("Тема") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = s.themeMode == mode,
                            onClick = { vm.setTheme(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        item {
            SectionCard("Колір акценту") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(AccentOptions) { opt ->
                        val locked = opt.premium && !s.premium
                        val selected = s.accent == opt.argb
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(opt.argb))
                                .then(
                                    if (selected) {
                                        Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else Modifier
                                )
                                .clickable {
                                    if (locked) showPremium = true else vm.setAccent(opt.argb)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (locked) Text("🔒", fontSize = 16.sp)
                        }
                    }
                }
            }
        }

        item {
            SectionCard("Емодзі-статус  ⭐ Преміум") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Text(
                            text = "✖",
                            fontSize = 26.sp,
                            modifier = Modifier.clickable {
                                if (s.premium) vm.setEmoji("") else showPremium = true
                            }
                        )
                    }
                    items(StatusEmojis) { e ->
                        Text(
                            text = e,
                            fontSize = 26.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .then(
                                    if (s.emoji == e) {
                                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    } else Modifier
                                )
                                .padding(4.dp)
                                .clickable {
                                    if (s.premium) vm.setEmoji(e) else showPremium = true
                                }
                        )
                    }
                }
            }
        }

        item {
            SectionCard("Преміум") {
                if (s.premium) {
                    Text("Преміум активний ✅ Дякуємо за підтримку!", fontWeight = FontWeight.SemiBold)
                } else {
                    Text(PREMIUM_BENEFITS)
                    Button(
                        onClick = { vm.buy(activity) },
                        enabled = price != null
                    ) {
                        Text("Купити преміум" + (price?.let { " за $it" } ?: ""))
                    }
                    if (price == null) {
                        Text(
                            text = "Покупка стане доступною, коли апка завантажена з Google Play " +
                                "(достатньо внутрішнього тестування) і товар створений у Play Console.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        item {
            Text(
                text = "Дані про напої: Open Food Facts (ліцензія ODbL)",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (showPremium) {
        AlertDialog(
            onDismissRequest = { showPremium = false },
            title = { Text("Це преміум-фішка ⭐") },
            text = { Text(PREMIUM_BENEFITS) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPremium = false
                        vm.buy(activity)
                    },
                    enabled = price != null
                ) { Text("Купити") }
            },
            dismissButton = {
                TextButton(onClick = { showPremium = false }) { Text("Пізніше") }
            }
        )
    }
}
