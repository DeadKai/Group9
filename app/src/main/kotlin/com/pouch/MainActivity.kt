package com.pouch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pouch.ui.common.OfflineBanner
import com.pouch.ui.common.SuccessHost
import com.pouch.ui.navigation.PouchNavHost
import com.pouch.ui.theme.PouchTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as PouchApp).container
        setContent {
            val isOnline by container.connectivity.isOnline
                .collectAsStateWithLifecycle(initialValue = container.connectivity.isConnected())
            PouchTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ) {
                    OfflineBanner(isOnline) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                            Box(Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxSize()) {
                                SuccessHost(container.success) {
                                    PouchNavHost()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val MAX_CONTENT_WIDTH = 840.dp
