package de.mrwonko.send_to_ccctv

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import java.io.IOException
import java.util.concurrent.Executors

/**
 * Sends a shared link to a TV, to open it or add it to the watchlist. Does so without asking if the last used TV is available.
 *
 * Without a link, when opened from the launcher, it only pairs with a TV.
 */
class SendActivity : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private val pairedTvs by lazy { PairedTvs(this) }
    private val tvFinder by lazy { TvFinder(this, ::onTvsChanged) }

    private lateinit var progress: ProgressBar
    private lateinit var message: TextView
    private lateinit var tvButtons: LinearLayout
    private lateinit var codeInput: EditText
    private lateinit var action: Button

    private var link: String? = null

    /** Whether "Watch later" was chosen in the share menu, which is an alias of this activity */
    private val watchLater by lazy { componentName.shortClassName == ".WatchLater" }
    private var tvs = listOf<Tv>()
    private var searching = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.send)
        setTitle(if (watchLater) R.string.watch_later else R.string.app_name)
        window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT)
        progress = findViewById(R.id.progress)
        message = findViewById(R.id.message)
        tvButtons = findViewById(R.id.tvs)
        codeInput = findViewById(R.id.code)
        action = findViewById(R.id.action)

        if (intent.action == Intent.ACTION_SEND) {
            link = intent.getStringExtra(Intent.EXTRA_TEXT)?.let(::findTalkLink)
            if (link == null) {
                show(getString(R.string.no_talk_link), getString(R.string.close), ::finish)
                return
            }
        }
        tvFinder.start()
        search()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        tvFinder.stop()
        executor.shutdown()
        super.onDestroy()
    }

    private fun search() {
        searching = true
        showProgress(getString(R.string.searching))
        handler.postDelayed({
            if (searching && tvs.isEmpty()) showProgress(getString(R.string.no_tv_found))
        }, 5_000)
        onTvsChanged(tvs)
    }

    private fun onTvsChanged(newTvs: List<Tv>) {
        tvs = newTvs
        if (!searching) return

        val link = link
        if (link != null) {
            tvs.firstOrNull { it.name == pairedTvs.lastUsed && pairedTvs.token(it.name) != null }?.let { return send(it, link) }
        }

        if (tvs.isEmpty()) return showProgress(getString(R.string.searching))
        showProgress(getString(if (link != null) R.string.choose_tv else R.string.choose_tv_to_pair))
        tvs.forEach { tv ->
            tvButtons.addView(Button(this).apply {
                text = if (pairedTvs.token(tv.name) == null) tv.name else getString(R.string.already_paired, tv.name)
                isAllCaps = false
                setOnClickListener { if (link != null) send(tv, link) else startPairing(tv) }
            })
        }
    }

    private fun send(tv: Tv, link: String) {
        searching = false
        val token = pairedTvs.token(tv.name) ?: return startPairing(tv)
        showProgress(getString(R.string.sending, tv.name))
        request({
            val client = TvClient(tv.host, tv.port)
            if (watchLater) client.watchLater(link, token) else client.open(link, token)
        }, onRetry = ::search, onError = { error ->
            // the TV has forgotten this phone
            (error.status == 401).also { if (it) startPairing(tv) }
        }) { title ->
            pairedTvs.lastUsed = tv.name
            Toast.makeText(this, getString(if (watchLater) R.string.added else R.string.sent, title, tv.name), Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun startPairing(tv: Tv) {
        searching = false
        showProgress(getString(R.string.pairing, tv.name))
        val phoneName = Settings.Global.getString(contentResolver, Settings.Global.DEVICE_NAME) ?: Build.MODEL
        request({ TvClient(tv.host, tv.port).startPairing(phoneName) }, onRetry = ::search, onError = { error ->
            // the TV is still showing a code, for example after a wrong one was entered
            (error.status == 409).also { if (it) askForCode(tv) }
        }) { askForCode(tv) }
    }

    private fun askForCode(tv: Tv) {
        val confirm = { confirmPairing(tv, codeInput.text.filter(Char::isDigit).toString()) }
        show(getString(R.string.enter_code, tv.name), getString(R.string.pair), confirm)
        codeInput.text.clear()
        codeInput.visibility = View.VISIBLE
        codeInput.setOnEditorActionListener { _, actionId, _ ->
            (actionId == EditorInfo.IME_ACTION_DONE).also { if (it) confirm() }
        }
        codeInput.requestFocus()
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
    }

    private fun confirmPairing(tv: Tv, code: String) {
        showProgress(getString(R.string.pairing, tv.name))
        request({ TvClient(tv.host, tv.port).confirmPairing(code) }, onRetry = { startPairing(tv) }) { token ->
            pairedTvs.setToken(tv.name, token)
            pairedTvs.lastUsed = tv.name
            link?.let { send(tv, it) } ?: show(getString(R.string.paired, tv.name), getString(R.string.close), ::finish)
        }
    }

    /** @param onError returns whether it has handled the error */
    private fun <T> request(
        block: () -> T,
        onRetry: () -> Unit,
        onError: (TvException) -> Boolean = { false },
        onSuccess: (T) -> Unit,
    ) = executor.execute {
        val result = try {
            Result.success(block())
        } catch (e: IOException) {
            Result.failure(e)
        }
        handler.post {
            if (isDestroyed) return@post
            result.onSuccess(onSuccess).onFailure { error ->
                if (error is TvException && onError(error)) return@onFailure
                val text = if (error is TvException) error.message else getString(R.string.not_reachable, error.message)
                show(text.orEmpty(), getString(R.string.retry), onRetry)
            }
        }
    }

    private fun showProgress(text: String) {
        show(text, null) {}
        progress.visibility = View.VISIBLE
    }

    private fun show(text: String, actionText: String?, onAction: () -> Unit) {
        message.text = text
        progress.visibility = View.GONE
        codeInput.visibility = View.GONE
        tvButtons.removeAllViews()
        action.visibility = if (actionText == null) View.GONE else View.VISIBLE
        action.text = actionText
        action.setOnClickListener { onAction() }
    }
}
