package com.example

import android.app.Application
import com.example.data.local.db.AppDatabase
import com.example.data.local.json.AssetConstitutionLoader
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.repository.ConstitutionRepositoryImpl
import com.example.domain.repository.ConstitutionRepository

class AppContainer(application: Application) {
    private val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    private val loader: AssetConstitutionLoader by lazy { AssetConstitutionLoader(application) }
    private val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }

    val repository: ConstitutionRepository by lazy {
        ConstitutionRepositoryImpl(
            loader = loader,
            dao = database.constitutionDao(),
            settingsDataStore = settingsDataStore
        )
    }
}

class ConstitutionApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
