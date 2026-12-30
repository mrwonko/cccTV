package de.stefanmedack.ccctv.util

import android.content.Intent
import android.support.v17.leanback.app.VerticalGridSupportFragment
import android.support.v4.content.ContextCompat
import android.view.View
import android.view.ViewGroup
import de.stefanmedack.ccctv.R
import de.stefanmedack.ccctv.ui.search.SearchActivity

/** Adds a search button next to the title */
fun VerticalGridSupportFragment.setupSearchButton(view: View) {
    setOnSearchClickedListener { activity?.startActivity(Intent(activity, SearchActivity::class.java)) }
    searchAffordanceColor = ContextCompat.getColor(view.context, R.color.amber_800)
    // keep long titles from covering the button
    view.findViewById<View>(R.id.title_text)?.let {
        (it.layoutParams as ViewGroup.MarginLayoutParams).marginStart = resources.getDimensionPixelSize(R.dimen.title_button_offset)
    }
}
