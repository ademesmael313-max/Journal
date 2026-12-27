package com.ledgerline.journal

import android.graphics.Color
import android.os.Bundle
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.ledgerline.journal.reminder.ReviewReminder
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ledgerline.journal.ui.AppRoot
import com.ledgerline.journal.ui.theme.LedgerlineTheme

class MainActivity : ComponentActivity() {
    private var reviewRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        reviewRequest = savedInstanceState?.getInt("reviewRequest") ?: if (intent?.getBooleanExtra(ReviewReminder.EXTRA_OPEN_CALENDAR, false) == true) 1 else 0
        intent?.removeExtra(ReviewReminder.EXTRA_OPEN_CALENDAR)

        val container = (application as LedgerlineApp).container

        setContent {
            LedgerlineTheme {
                AppRoot(container = container, openReviewRequest = reviewRequest, onReviewRequestHandled = { reviewRequest = 0 })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(ReviewReminder.EXTRA_OPEN_CALENDAR, false)) {
            reviewRequest++
            intent.removeExtra(ReviewReminder.EXTRA_OPEN_CALENDAR)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("reviewRequest", reviewRequest)
        super.onSaveInstanceState(outState)
    }
}
