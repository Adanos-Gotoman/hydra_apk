package com.example.myapplication

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import com.example.myapplication.ui.control.InputMonitor
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.myapplication.ui.control.FpvVideoControlScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.theme.TacticalTheme

class MainActivity : ComponentActivity() {
    internal var monitor: InputMonitor? = null

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (monitor?.key(event) == true) return true
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (monitor?.motion(event) == true) return true
        return super.dispatchGenericMotionEvent(event)
    }

    override fun onPause() {
        monitor?.release()
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Force landscape orientation
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = TacticalTheme.colors.viewportBackground,
                ) { innerPadding ->
                    FpvVideoControlScreen(
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}
