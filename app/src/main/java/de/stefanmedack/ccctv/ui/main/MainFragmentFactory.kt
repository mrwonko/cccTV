package de.stefanmedack.ccctv.ui.main

import android.support.v17.leanback.app.BrowseSupportFragment
import android.support.v17.leanback.widget.Row
import android.support.v4.app.Fragment
import de.stefanmedack.ccctv.ui.about.AboutFragment
import de.stefanmedack.ccctv.ui.main.devices.PairedDevicesFragment
import de.stefanmedack.ccctv.ui.main.home.HomeFragment
import de.stefanmedack.ccctv.ui.main.library.LibraryFragment
import de.stefanmedack.ccctv.ui.main.streaming.LiveStreamingFragment

class MainFragmentFactory : BrowseSupportFragment.FragmentFactory<Fragment>() {
    override fun createFragment(rowObj: Any): Fragment {
        return when ((rowObj as Row).headerItem.id) {
            KEY_ABOUT_PAGE -> AboutFragment()
            KEY_STREAMING_PAGE -> LiveStreamingFragment.create(rowObj.headerItem.name)
            KEY_HOME_PAGE -> HomeFragment()
            KEY_LIBRARY_PAGE -> LibraryFragment()
            KEY_DEVICES_PAGE -> PairedDevicesFragment()
            else -> throw IllegalArgumentException("Unknown page ${rowObj.headerItem.name}")
        }
    }

    companion object {
        const val KEY_HOME_SECTION = 1L
        const val KEY_HOME_PAGE = 2L
        const val KEY_STREAMING_SECTION = 3L
        const val KEY_STREAMING_PAGE = 4L
        const val KEY_LIBRARY_PAGE = 6L
        const val KEY_ABOUT_SECTION = 7L
        const val KEY_ABOUT_PAGE = 8L
        const val KEY_DEVICES_PAGE = 9L
    }
}