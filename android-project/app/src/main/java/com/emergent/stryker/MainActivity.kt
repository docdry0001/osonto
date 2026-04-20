package com.emergent.stryker

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emergent.stryker.ui.nav.StrykerNavHost
import com.emergent.stryker.ui.theme.StrykerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { StrykerApp() }
    }
}

@Composable
private fun StrykerApp() {
    StrykerTheme {
        Surface(
            modifier = Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF0B0F14))
        ) {
            StrykerNavHost()
        }
    }
}
