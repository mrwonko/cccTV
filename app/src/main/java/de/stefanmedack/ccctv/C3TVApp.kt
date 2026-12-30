package de.stefanmedack.ccctv

import dagger.android.DaggerApplication
import de.stefanmedack.ccctv.di.DaggerAppComponent
import de.stefanmedack.ccctv.link.LinkReceiver
import io.reactivex.exceptions.UndeliverableException
import io.reactivex.plugins.RxJavaPlugins
import retrofit2.HttpException
import timber.log.Timber
import timber.log.Timber.DebugTree
import java.io.IOException
import javax.inject.Inject

class C3TVApp : DaggerApplication() {

    @Inject
    lateinit var linkReceiver: LinkReceiver

    override fun applicationInjector() = DaggerAppComponent.builder()
            .application(this)
            .build()

    override fun onCreate() {
        super.onCreate()

        if (BuildConfig.DEBUG) {
            Timber.plant(DebugTree())
        }

        ignoreUndeliverableNetworkErrors()

        registerActivityLifecycleCallbacks(linkReceiver)
    }

    // When parallel requests fail, only the first error reaches the subscriber. RxJava would crash the app for all following ones.
    private fun ignoreUndeliverableNetworkErrors() {
        RxJavaPlugins.setErrorHandler { error ->
            val cause = (error as? UndeliverableException)?.cause
            if (cause is IOException || cause is HttpException || cause is InterruptedException) {
                Timber.w(cause, "Ignoring undeliverable network error")
            } else {
                Thread.currentThread().let { it.uncaughtExceptionHandler.uncaughtException(it, error) }
            }
        }
    }
}
