package de.stefanmedack.ccctv.ui.base

import android.content.Context
import android.graphics.Color
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import de.stefanmedack.ccctv.R
import de.stefanmedack.ccctv.util.errorDetails
import de.stefanmedack.ccctv.util.errorMessageRes

/**
 * Shows a loading indicator or an error message with a retry button on top of a screen.
 */
class LoadingStateView(context: Context) : FrameLayout(context) {

    private val progress: View
    private val error: View
    private val message: TextView
    private val details: TextView
    private val retry: View

    /** Darkens the screen behind an error, for screens which already show content */
    var dimBehindError = false

    /** Disable this if the user might be typing while an error appears */
    var focusRetryOnError = true

    init {
        View.inflate(context, R.layout.loading_state, this)
        progress = findViewById(R.id.loading_state_progress)
        error = findViewById(R.id.loading_state_error)
        message = findViewById(R.id.loading_state_message)
        details = findViewById(R.id.loading_state_details)
        retry = findViewById(R.id.loading_state_retry)
        visibility = View.GONE
    }

    fun showLoading() {
        show(isError = false)
    }

    fun showError(cause: Throwable?, onRetry: () -> Unit) {
        message.setText(errorMessageRes(cause))
        details.text = errorDetails(cause)
        details.visibility = if (details.text.isEmpty()) View.GONE else View.VISIBLE
        retry.setOnClickListener { onRetry() }
        show(isError = true)
        if (focusRetryOnError) {
            retry.requestFocus()
        }
    }

    fun hide() {
        val hadFocus = hasFocus()
        visibility = View.GONE
        if (hadFocus) {
            (parent as? View)?.requestFocus()
        }
    }

    private fun show(isError: Boolean) {
        progress.visibility = if (isError) View.GONE else View.VISIBLE
        error.visibility = if (isError) View.VISIBLE else View.GONE
        setBackgroundColor(if (isError && dimBehindError) DIM_COLOR else Color.TRANSPARENT)
        visibility = View.VISIBLE
    }

    companion object {
        private val DIM_COLOR = Color.argb(204, 0, 0, 0)

        fun attachTo(parent: View): LoadingStateView = LoadingStateView(parent.context).also {
            (parent as ViewGroup).addView(it, FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        }
    }

}
