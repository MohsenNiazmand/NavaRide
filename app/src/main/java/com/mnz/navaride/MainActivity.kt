package com.mnz.navaride

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.mnz.navaride.ui.theme.AppTheme
import com.mnz.navaride.ui.theme.NavaRideTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Phase 2: Dark theme is default; will be driven by settings in later phases
            NavaRideTheme(appTheme = AppTheme.DARK) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    HomeScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Preview(
    showBackground = true,
    widthDp = 800,
    heightDp = 480,
    name = "Landscape Dark EN"
)
@Composable
fun HomeScreenPreviewDark() {
    NavaRideTheme(appTheme = AppTheme.DARK) {
        HomeScreen()
    }
}

@Preview(
    showBackground = true,
    widthDp = 800,
    heightDp = 480,
    name = "Landscape Light EN"
)
@Composable
fun HomeScreenPreviewLight() {
    NavaRideTheme(appTheme = AppTheme.LIGHT) {
        HomeScreen()
    }
}
