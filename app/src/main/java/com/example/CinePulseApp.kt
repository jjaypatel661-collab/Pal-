package com.example

import android.app.Application
import androidx.room.Room
import com.example.data.MediaRepository
import com.example.data.download.MediaDownloadManager
import com.example.data.local.CinePulseDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.player.MediaEngine
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class CinePulseApp : Application() {

    lateinit var database: CinePulseDatabase
        private set

    lateinit var okHttpClient: OkHttpClient
        private set

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var mediaRepository: MediaRepository
        private set

    lateinit var downloadManager: MediaDownloadManager
        private set

    lateinit var mediaEngine: MediaEngine
        private set

    override fun onCreate() {
        super.onCreate()

        database = Room.databaseBuilder(
            applicationContext,
            CinePulseDatabase::class.java,
            "cinepulse.db"
        ).build()

        okHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()

        preferencesRepository = UserPreferencesRepository(applicationContext)
        mediaRepository = MediaRepository(applicationContext, database.mediaDao())
        downloadManager = MediaDownloadManager(applicationContext, database.mediaDao(), okHttpClient)
        mediaEngine = MediaEngine(
            context = applicationContext,
            okHttpClient = okHttpClient,
            mediaRepository = mediaRepository,
            preferencesRepository = preferencesRepository
        )
    }
}
