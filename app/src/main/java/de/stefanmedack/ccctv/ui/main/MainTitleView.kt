package de.stefanmedack.ccctv.ui.main

import android.content.Context
import android.graphics.Rect
import android.support.v17.leanback.widget.SearchOrbView
import android.support.v17.leanback.widget.TitleView
import android.support.v4.content.ContextCompat
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import de.stefanmedack.ccctv.R

/** The default title with an additional refresh button next to the search button */
class MainTitleView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : TitleView(context, attrs) {

    // null while the super constructor is running
    private val refreshView: SearchOrbView? = SearchOrbView(context).apply {
        id = R.id.title_refresh
        orbIcon = ContextCompat.getDrawable(context, R.drawable.ic_refresh)
        orbColors = SearchOrbView.Colors(ContextCompat.getColor(context, R.color.amber_800))
        contentDescription = context.getString(R.string.main_refresh)
        visibility = searchAffordanceView.visibility
    }

    init {
        addView(refreshView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL or Gravity.START).apply {
            marginStart = resources.getDimensionPixelSize(R.dimen.title_button_offset)
        })
    }

    fun setOnRefreshClickedListener(listener: () -> Unit) {
        refreshView?.setOnOrbClickedListener { listener() }
    }

    override fun setOnSearchClickedListener(listener: View.OnClickListener?) {
        super.setOnSearchClickedListener(listener)
        refreshView?.visibility = searchAffordanceView.visibility
    }

    override fun updateComponentsVisibility(flags: Int) {
        super.updateComponentsVisibility(flags)
        refreshView?.visibility = searchAffordanceView.visibility
    }

    override fun onRequestFocusInDescendants(direction: Int, previouslyFocusedRect: Rect?): Boolean =
            searchAffordanceView.requestFocus() || super.onRequestFocusInDescendants(direction, previouslyFocusedRect)

    // the surrounding fragment would always move the focus to its content or the menu
    override fun focusSearch(focused: View?, direction: Int): View? = when {
        focused == searchAffordanceView && direction == View.FOCUS_RIGHT -> refreshView
        focused == refreshView && direction == View.FOCUS_LEFT -> searchAffordanceView
        else -> super.focusSearch(focused, direction)
    }

}
