package de.stefanmedack.ccctv.ui.main

import dagger.Module
import dagger.android.ContributesAndroidInjector
import de.stefanmedack.ccctv.ui.main.devices.PairedDevicesFragment
import de.stefanmedack.ccctv.ui.main.home.HomeFragment
import de.stefanmedack.ccctv.ui.main.library.LibraryFragment
import de.stefanmedack.ccctv.ui.main.streaming.LiveStreamingFragment

@Module
abstract class MainModule {

    @ContributesAndroidInjector
    abstract fun contributeMainFragment(): MainFragment

    @ContributesAndroidInjector
    abstract fun contributeHomeFragment(): HomeFragment

    @ContributesAndroidInjector
    abstract fun contributeLibraryFragment(): LibraryFragment

    @ContributesAndroidInjector
    abstract fun contributePairedDevicesFragment(): PairedDevicesFragment

    @ContributesAndroidInjector
    abstract fun contributeLiveStreamingFragment(): LiveStreamingFragment

}
