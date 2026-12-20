package com.example

import android.app.Application
import com.example.data.db.RetroBeatDatabase
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.repository.MusicRepository
import com.example.playback.PlaybackManager
import com.example.playback.RetroBeatAudioAnalyzer
import com.example.playback.RetroBeatAudioEffects

class RetroBeatApp : Application() {

    lateinit var database: RetroBeatDatabase
        private set

    lateinit var preferences: UserPreferencesRepository
        private set

    lateinit var repository: MusicRepository
        private set

    lateinit var audioAnalyzer: RetroBeatAudioAnalyzer
        private set

    lateinit var audioEffects: RetroBeatAudioEffects
        private set

    lateinit var playbackManager: PlaybackManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = RetroBeatDatabase.getInstance(this)
        preferences = UserPreferencesRepository(this)
        repository = MusicRepository(this, database.dao())
        audioAnalyzer = RetroBeatAudioAnalyzer()
        audioEffects = RetroBeatAudioEffects()
        playbackManager = PlaybackManager(
            context = this,
            repository = repository,
            prefs = preferences,
            audioAnalyzer = audioAnalyzer,
            audioEffects = audioEffects
        )
    }
}
