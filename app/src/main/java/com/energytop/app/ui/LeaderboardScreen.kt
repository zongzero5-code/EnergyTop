package com.energytop.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.energytop.app.util.Period

@Composable
fun LeaderboardScreen(vm: MainViewModel, pad: PaddingValues) {
    val period by vm.lbPeriod.collectAsStateWithLifecycle()
    val ui by vm.lb.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { vm.loadLeaderboard() }

    Column(
        modifier = Modifier
            .padding(pad)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Топ гравців",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Period.entries.forEach { p ->
                FilterChip(
                    selected = period == p,
                    onClick = { vm.setLbPeriod(p) },
                    label = { Text(p.label) }
                )
                Spacer(Modifier.width(8.dp))
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = vm::loadLeaderboard) {
                Icon(Icons.Filled.Refresh, contentDescription = "Оновити")
            }
        }

        when {
            !vm.cloudAvailable -> Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Хмарні топи вимкнені: не підключено Firebase. " +
                        "Додай файл google-services.json у папку app/ (інструкція в README), " +
                        "і тут з'явиться рейтинг усіх гравців за день, місяць і весь час.",
                    modifier = Modifier.padding(16.dp)
                )
            }

            ui.loading -> CircularProgressIndicator()
            ui.error != null -> Text(ui.error ?: "")
            ui.entries.isEmpty() -> Text("Поки нікого немає. Скануй банку першим!")
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(ui.entries, key = { _, e -> e.uid }) { index, e ->
                    val mine = e.uid == ui.myUid
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = if (mine) {
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        } else {
                            CardDefaults.cardColors()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (index) {
                                    0 -> "🥇"
                                    1 -> "🥈"
                                    2 -> "🥉"
                                    else -> "#${index + 1}"
                                },
                                modifier = Modifier.width(44.dp),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${e.emoji} ${e.nickname}".trim(),
                                modifier = Modifier.weight(1f),
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = e.count.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
