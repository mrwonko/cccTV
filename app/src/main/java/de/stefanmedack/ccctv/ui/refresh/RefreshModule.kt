package de.stefanmedack.ccctv.ui.refresh

import dagger.Module
import dagger.android.ContributesAndroidInjector

@Module
abstract class RefreshModule {

    @ContributesAndroidInjector
    abstract fun contributeRefreshFragment(): RefreshFragment

}
