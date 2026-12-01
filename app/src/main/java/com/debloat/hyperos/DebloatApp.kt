package com.debloat.hyperos

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache
import com.debloat.hyperos.core.executor.PackageCommandExecutor
import com.debloat.hyperos.core.executor.ShizukuUserServiceExecutor
import com.debloat.hyperos.core.image.AppIconFetcher
import com.debloat.hyperos.core.image.AppIconKeyer
import com.debloat.hyperos.data.db.AppDatabase
import com.debloat.hyperos.repository.DebloatRepository
import com.debloat.hyperos.repository.HistoryRepository
import com.debloat.hyperos.shizuku.ShizukuManager

class DebloatApp : Application(), ImageLoaderFactory {

    lateinit var commandExecutor: PackageCommandExecutor
        private set

    lateinit var repository: DebloatRepository
        private set

    lateinit var historyRepository: HistoryRepository
        private set

    private var userServiceExecutor: ShizukuUserServiceExecutor? = null

    override fun onCreate() {
        super.onCreate()
        ShizukuManager.initialize()

        val executor = ShizukuUserServiceExecutor(this)
        userServiceExecutor = executor
        commandExecutor = executor

        val db = AppDatabase.getInstance(this)
        historyRepository = HistoryRepository(db.historyDao())
        repository = DebloatRepository(this, db.debloatDao(), historyRepository, executor)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .components {
                add(AppIconKeyer())
                add(AppIconFetcher.Factory(applicationContext))
            }
            .crossfade(150)
            .build()
    }

    override fun onTerminate() {
        userServiceExecutor?.teardown()
        ShizukuManager.teardown()
        super.onTerminate()
    }
}
