package tech.legaming.wakemeup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import tech.legaming.wakemeup.ui.alarms.ActiveAlarmScreen
import tech.legaming.wakemeup.ui.screens.AlarmScreen
import tech.legaming.wakemeup.ui.theme.WakeMeUpTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            WakeMeUpTheme {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "alarm_screen") {
                    composable("alarm_screen") {
                        AlarmScreen(onStartTracking = { soundId ->
                            // Tracking started, we don't navigate to the alarm screen yet.
                            // The service and notification provide feedback.
                        })
                    }
                    composable(
                        route = "active_alarm?alarmId={alarmId}&label={label}&soundId={soundId}",
                        arguments = listOf(
                            navArgument("alarmId") { 
                                type = NavType.StringType
                                nullable = true
                            },
                            navArgument("label") { 
                                type = NavType.StringType
                                nullable = true
                            },
                            navArgument("soundId") { 
                                type = NavType.IntType
                                defaultValue = -1
                            }
                        ),
                        deepLinks = listOf(
                            navDeepLink { uriPattern = "wakemeup://active_alarm?alarmId={alarmId}&label={label}&soundId={soundId}" }
                        )
                    ) { backStackEntry ->
                        val alarmId = backStackEntry.arguments?.getString("alarmId")
                        val label = backStackEntry.arguments?.getString("label")
                        val soundIdArg = backStackEntry.arguments?.getInt("soundId") ?: -1
                        val soundId = if (soundIdArg != -1) soundIdArg else null
                        
                        ActiveAlarmScreen(
                            alarmId = alarmId,
                            label = label,
                            soundId = soundId,
                            onDismiss = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
