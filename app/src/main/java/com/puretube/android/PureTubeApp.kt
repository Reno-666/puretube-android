package com.puretube.android

import android.app.Application
import com.puretube.android.data.local.PureTubeDatabase
import com.puretube.android.data.local.SettingsRepository
import com.puretube.android.data.sponsorblock.SponsorBlockClient
import com.puretube.android.data.youtube.YouTubeRepository
import com.puretube.android.player.PureTubePlayerEngine

class PureTubeApp : Application() {

    lateinit var database: PureTubeDatabase
        private set
    lateinit var settingsRepository: SettingsRepository
        private set
    lateinit var youTubeRepository: YouTubeRepository
        private set
    lateinit var sponsorBlockClient: SponsorBlockClient
        private set
    lateinit var playerEngine: PureTubePlayerEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = PureTubeDatabase.getInstance(this)
        settingsRepository = SettingsRepository(this)
        youTubeRepository = YouTubeRepository().apply {
            initialize(settingsRepository.settings.value.regionCode)
        }
        sponsorBlockClient = SponsorBlockClient()
        playerEngine = PureTubePlayerEngine(
            context = this,
            youTubeRepository = youTubeRepository,
            sponsorBlockClient = sponsorBlockClient,
            settingsRepository = settingsRepository,
            dao = database.dao()
        )
    }
}
