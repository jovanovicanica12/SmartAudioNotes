package com.example.san

import android.app.Application
import com.example.san.di.AppContainer

class SmartAudioNotesApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}