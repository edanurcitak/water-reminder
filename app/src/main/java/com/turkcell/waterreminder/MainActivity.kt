package com.turkcell.waterreminder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.turkcell.waterreminder.presentation.home.HomeRoute
import com.turkcell.waterreminder.ui.theme.WaterReminderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaterReminderTheme {
                HomeRoute()
            }
        }
    }
}
