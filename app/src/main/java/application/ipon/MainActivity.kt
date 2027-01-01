package application.ipon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import application.ipon.ui.screens.*
import application.ipon.ui.theme.IponTheme
import application.ipon.viewmodel.IponViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("ipon", MODE_PRIVATE)
        setContent {
            var mode by remember { mutableStateOf(prefs.getString("theme", "Dark") ?: "Dark") }
            var tab by rememberSaveable { mutableStateOf(0) }
            val vm: IponViewModel = viewModel()
            val s by vm.state.collectAsState()
            IponTheme(mode == "Dark" || (mode == "System" && isSystemInDarkTheme())) {
                Scaffold(bottomBar = {
                    NavigationBar {
                        listOf("Home" to Icons.Filled.Home, "Challenges" to Icons.Filled.Star, "Activity" to Icons.Filled.List,
                            "Analytics" to Icons.Filled.DateRange, "Settings" to Icons.Filled.Settings).forEachIndexed { i, (name, icon) ->
                            NavigationBarItem(tab == i, { tab = i }, { Icon(icon, name) }, label = { Text(name, maxLines = 1, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                }) { pad ->
                    Box(Modifier.padding(pad)) {
                        Crossfade(tab, label = "tab") {
                            when (it) {
                                0 -> Home(s) { t -> tab = t }
                                1 -> Challenges(s, vm)
                                2 -> Activity(s, vm)
                                3 -> Analytics(s)
                                else -> Settings(vm, mode) { m -> mode = m; prefs.edit().putString("theme", m).apply() }
                            }
                        }
                    }
                }
            }
        }
    }
}
