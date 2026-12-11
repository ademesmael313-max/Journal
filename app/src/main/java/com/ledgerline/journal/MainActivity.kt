package com.ledgerline.journal

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.ledgerline.journal.ui.AppRoot
import com.ledgerline.journal.ui.components.LedgerToastHost
import com.ledgerline.journal.ui.components.LocalToast
import com.ledgerline.journal.ui.components.ToastController
import com.ledgerline.journal.ui.theme.LedgerBackdrop
import com.ledgerline.journal.ui.theme.LedgerlineTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)

        val container = (application as LedgerlineApp).container

        setContent {
            val toast = remember { ToastController() }
            CompositionLocalProvider(LocalToast provides toast) {
                LedgerlineTheme {
                    Box(Modifier.fillMaxSize()) {
                        LedgerBackdrop {
                            AppRoot(container = container)
                        }
                        LedgerToastHost(toast)
                    }
                }
            }
        }
    }
}
