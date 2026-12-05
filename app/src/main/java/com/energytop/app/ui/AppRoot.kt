package com.energytop.app.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector

private data class TabItem(val label: String, val icon: ImageVector)

@Composable
fun AppRoot(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = remember {
        listOf(
            TabItem("Головна", Icons.Filled.Home),
            TabItem("Каталог", Icons.AutoMirrored.Filled.List),
            TabItem("Скан", Icons.Filled.QrCodeScanner),
            TabItem("Топи", Icons.Filled.EmojiEvents),
            TabItem("Профіль", Icons.Filled.Person)
        )
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { pad: PaddingValues ->
        when (tab) {
            0 -> HomeScreen(vm, pad)
            1 -> CatalogScreen(vm, pad)
            2 -> ScanScreen(vm, pad)
            3 -> LeaderboardScreen(vm, pad)
            else -> SettingsScreen(vm, pad)
        }
    }
}
