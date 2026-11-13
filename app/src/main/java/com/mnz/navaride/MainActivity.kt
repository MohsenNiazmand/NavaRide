package com.mnz.navaride

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.mnz.navaride.app.AppContainer
import com.mnz.navaride.ui.navigation.MainNavigationRoot
import com.mnz.navaride.ui.theme.AppTheme
import com.mnz.navaride.ui.theme.NavaRideTheme

class MainActivity : ComponentActivity() {
    private val appContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NavaRideTheme(appTheme = AppTheme.DARK) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainNavigationRoot(
                        appContainer = appContainer,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

