package de.stefanmedack.ccctv.ui.conferences

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import de.stefanmedack.ccctv.R
import de.stefanmedack.ccctv.model.ConferenceGroup
import de.stefanmedack.ccctv.ui.base.BaseInjectableActivity
import de.stefanmedack.ccctv.util.CONFERENCE_GROUP
import de.stefanmedack.ccctv.util.addFragmentInTransaction

/** Shows all conferences of a group */
class ConferencesActivity : BaseInjectableActivity() {

    private val CONFERENCES_TAG = "CONFERENCES_TAG"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fragment_activity)

        if (savedInstanceState == null) {
            val group = intent.getSerializableExtra(CONFERENCE_GROUP) as? ConferenceGroup ?: ConferenceGroup.OTHER
            addFragmentInTransaction(ConferencesFragment.create(group), R.id.fragment, CONFERENCES_TAG)
        }
    }

    companion object {
        fun start(activity: Activity, group: ConferenceGroup) =
                activity.startActivity(Intent(activity, ConferencesActivity::class.java).putExtra(CONFERENCE_GROUP, group))
    }

}
