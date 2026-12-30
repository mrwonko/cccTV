package de.stefanmedack.ccctv.ui.main.devices

import android.app.AlertDialog
import android.os.Bundle
import android.support.v17.leanback.app.BrowseSupportFragment
import android.support.v4.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import dagger.android.support.AndroidSupportInjection
import de.stefanmedack.ccctv.R
import de.stefanmedack.ccctv.link.PairedDevice
import de.stefanmedack.ccctv.link.PreferencesTokenStore
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.CompositeDisposable
import io.reactivex.rxkotlin.subscribeBy
import timber.log.Timber
import javax.inject.Inject

/** Explains how to open talks from a phone and lists all paired devices, to unpair them */
class PairedDevicesFragment : Fragment(), BrowseSupportFragment.MainFragmentAdapterProvider {

    @Inject
    lateinit var tokenStore: PreferencesTokenStore

    private val disposables = CompositeDisposable()

    private val mainFragmentAdapter = BrowseSupportFragment.MainFragmentAdapter(this)

    override fun getMainFragmentAdapter(): BrowseSupportFragment.MainFragmentAdapter<*> = mainFragmentAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
            inflater.inflate(R.layout.paired_devices, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        AndroidSupportInjection.inject(this)
        super.onViewCreated(view, savedInstanceState)

        mainFragmentAdapter.fragmentHost.notifyDataReady(mainFragmentAdapter)
        disposables.add(tokenStore.devices
                .observeOn(AndroidSchedulers.mainThread())
                .subscribeBy(
                        onNext = { render(view, it) },
                        onError = { Timber.w(it, "Could not load the paired devices") }
                ))
    }

    override fun onDestroyView() {
        disposables.clear()
        super.onDestroyView()
    }

    private fun render(view: View, devices: List<PairedDevice>) {
        val list = view.findViewById<LinearLayout>(R.id.paired_devices_list)
        val hadFocus = list.hasFocus()

        view.findViewById<TextView>(R.id.paired_devices_header)
                .setText(if (devices.isEmpty()) R.string.paired_devices_none else R.string.paired_devices_header)
        list.removeAllViews()
        devices.forEach { device ->
            val button = layoutInflater.inflate(R.layout.paired_device, list, false) as Button
            button.text = getString(R.string.unpair_device, nameOf(device))
            button.setOnClickListener { confirmUnpairing(device) }
            list.addView(button)
        }
        if (hadFocus) view.requestFocus()
    }

    private fun confirmUnpairing(device: PairedDevice) {
        AlertDialog.Builder(context, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(getString(R.string.unpair_title, nameOf(device)))
                .setMessage(R.string.unpair_message)
                .setPositiveButton(R.string.unpair_confirm) { _, _ -> tokenStore.remove(device) }
                .setNegativeButton(R.string.pairing_cancel, null)
                .show()
                .getButton(AlertDialog.BUTTON_NEGATIVE)
                .let { it.post { it.requestFocus() } } // it can not be focused before it has a size
    }

    private fun nameOf(device: PairedDevice) = device.name ?: getString(R.string.paired_device_unknown)

}
