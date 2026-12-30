package de.stefanmedack.ccctv

import dagger.android.DaggerApplication
import de.stefanmedack.ccctv.di.DaggerAppComponent
import de.stefanmedack.ccctv.service.ContentUpdateService
import timber.log.Timber
import timber.log.Timber.DebugTree

class C3TVApp : DaggerApplication() {

    override fun applicationInjector() = DaggerAppComponent.builder()
            .application(this)
            .build()

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(DebugTree())
        }

        ContentUpdateService.schedulePeriodicContentUpdates(this)
    }
}
