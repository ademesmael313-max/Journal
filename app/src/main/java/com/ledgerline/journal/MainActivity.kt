package com.ledgerline.journal

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ledgerline.journal.ui.AppRoot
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
            LedgerlineTheme {
                LedgerBackdrop {
                    AppRoot(container = container)
                }
            }
        }
    }
}
