package de.stefanmedack.ccctv.ui.base

import android.content.Context
import android.graphics.Color
import android.support.annotation.StringRes
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView
import de.stefanmedack.ccctv.R
import de.stefanmedack.ccctv.model.UpdateState
import de.stefanmedack.ccctv.util.errorDetails
import de.stefanmedack.ccctv.util.errorMessageRes

/**
 * Shows a loading indicator or a message with a button, usually an error with the option to retry, on top of a screen.
 */
class LoadingStateView(context: Context) : FrameLayout(context) {

    private val progress: View
    private val progressText: TextView
    private val content: View
    private val message: TextView
    private val details: TextView
    private val action: Button

    /** Darkens the screen behind an error, for screens which already show content */
    var dimBehindError = false

    /** Disable this if the user might be typing or using a menu while an error appears */
    var focusRetryOnError = true

    init {
        View.inflate(context, R.layout.loading_state, this)
        progress = findViewById(R.id.loading_state_progress)
        progressText = findViewById(R.id.loading_state_progress_text)
        content = findViewById(R.id.loading_state_content)
        message = findViewById(R.id.loading_state_message)
        details = findViewById(R.id.loading_state_details)
        action = findViewById(R.id.loading_state_action)
        visibility = View.GONE
    }

    fun showLoading(update: UpdateState.Running? = null) {
        progressText.setTextOrHide(update?.takeIf { it.total > 0 }?.let {
            context.getString(R.string.refresh_progress, minOf(it.done + 1, it.total), it.total)
        })
        show(progress)
    }

    fun showError(cause: Throwable?, onRetry: () -> Unit) {
        showContent(errorMessageRes(cause), errorDetails(cause), R.string.action_retry, onRetry)
        if (dimBehindError) {
            setBackgroundColor(DIM_COLOR)
        }
        if (focusRetryOnError) {
            action.requestFocus()
        }
    }

    fun showAction(@StringRes messageRes: Int, @StringRes actionRes: Int, onClick: () -> Unit) {
        showContent(messageRes, null, actionRes, onClick)
    }

    fun hide() {
        val hadFocus = hasFocus()
        visibility = View.GONE
        if (hadFocus) {
            (parent as? View)?.requestFocus()
        }
    }

    private fun showContent(@StringRes messageRes: Int, detailText: String?, @StringRes actionRes: Int, onClick: () -> Unit) {
        message.setText(messageRes)
        details.setTextOrHide(detailText)
        action.setText(actionRes)
        action.setOnClickListener { onClick() }
        show(content)
    }

    private fun show(visibleChild: View) {
        listOf(progress, content).forEach { it.visibility = if (it == visibleChild) View.VISIBLE else View.GONE }
        setBackgroundColor(Color.TRANSPARENT)
        visibility = View.VISIBLE
    }

    private fun TextView.setTextOrHide(newText: String?) {
        text = newText
        visibility = if (newText.isNullOrEmpty()) View.GONE else View.VISIBLE
    }

    companion object {
        private val DIM_COLOR = Color.argb(204, 0, 0, 0)

        fun attachTo(parent: View): LoadingStateView = LoadingStateView(parent.context).also {
            (parent as ViewGroup).addView(it, FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        }
    }

}
