package com.example

import android.app.Application
import com.example.data.local.AlapDatabase
import com.example.data.local.AlapPreferences
import com.example.data.repository.AlapRepository
import com.example.media.AudioPlayerManager
import com.example.media.VoiceRecorderManager

class AppContainer(application: Application) {
    private val database by lazy { AlapDatabase.getInstance(application) }
    private val preferences by lazy { AlapPreferences(application) }
    val repository by lazy { AlapRepository(application, database.alapDao(), preferences) }
    val recorder by lazy { VoiceRecorderManager(application) }
    val player by lazy { AudioPlayerManager() }
}

class AlapApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
