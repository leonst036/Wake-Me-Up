package tech.legaming.wakemeup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import tech.legaming.wakemeup.ui.screens.AlarmScreen
import tech.legaming.wakemeup.ui.theme.WakeMeUpTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            WakeMeUpTheme {
                AlarmScreen()
            }
        }
    }
}
