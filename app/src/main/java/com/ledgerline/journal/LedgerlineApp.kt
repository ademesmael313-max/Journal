package com.ledgerline.journal

import android.app.Application
import com.ledgerline.journal.di.AppContainer

class LedgerlineApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
