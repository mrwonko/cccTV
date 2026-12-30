package de.stefanmedack.ccctv.ui.conferences

import dagger.Module
import dagger.android.ContributesAndroidInjector

@Module
abstract class ConferencesModule {

    @ContributesAndroidInjector
    abstract fun contributeConferencesFragment(): ConferencesFragment

}
