package de.stefanmedack.ccctv.ui.refresh

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import de.stefanmedack.ccctv.R
import de.stefanmedack.ccctv.ui.base.BaseInjectableActivity
import de.stefanmedack.ccctv.util.addFragmentInTransaction

/** Starts a refresh and shows its progress. The refresh continues when leaving this screen. */
class RefreshActivity : BaseInjectableActivity() {

    private val REFRESH_TAG = "REFRESH_TAG"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_activity)

        if (savedInstanceState == null) {
            addFragmentInTransaction(RefreshFragment(), R.id.fragment, REFRESH_TAG)
        }
    }

    companion object {
        fun start(activity: Activity) = activity.startActivity(Intent(activity, RefreshActivity::class.java))
    }

}
