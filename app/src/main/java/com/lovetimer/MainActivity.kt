package com.lovetimer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lovetimer.design.DesignRepository
import com.lovetimer.navigation.AppNavigation
import com.lovetimer.ui.LoveTimerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DesignRepository.seed(this)
        com.lovetimer.lockscreen.LockOverlay.sync(this)
        enableEdgeToEdge()
        setContent { LoveTimerTheme { AppNavigation() } }
    }
}
