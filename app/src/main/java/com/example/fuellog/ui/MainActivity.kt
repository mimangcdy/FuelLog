package com.example.fuellog.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val dark by viewModel.isDarkTheme.collectAsState()
            FuelLogTheme(darkTheme = dark) {
                MainScreen(viewModel)
            }
        }
    }
}

enum class Tab(val label: String, val icon: ImageVector) {
    LIST("记录", Icons.Filled.List),
    STATS("统计", Icons.Filled.BarChart),
    SETTINGS("设置", Icons.Filled.Settings)
}

@Composable
fun MainScreen(viewModel: MainViewModel) {
    var currentTab by rememberSaveable { mutableStateOf(Tab.LIST) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (currentTab) {
            Tab.LIST -> RecordListScreen(viewModel, modifier)
            Tab.STATS -> StatsScreen(viewModel, modifier)
            Tab.SETTINGS -> SettingsScreen(viewModel, modifier)
        }
    }
}
