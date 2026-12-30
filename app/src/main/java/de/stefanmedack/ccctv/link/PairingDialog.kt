package de.stefanmedack.ccctv.link

import android.app.Activity
import android.app.AlertDialog
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import de.stefanmedack.ccctv.R

/** Shows the code as long as it is valid */
class PairingDialog(val activity: Activity, deviceName: String, code: String, onDismiss: () -> Unit) {

    private val handler = Handler(Looper.getMainLooper())

    private val dialog: AlertDialog = AlertDialog.Builder(activity, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle(activity.getString(R.string.pairing_title, deviceName))
            .setView(R.layout.pairing_dialog)
            .setNegativeButton(R.string.pairing_cancel, null)
            .setOnDismissListener {
                handler.removeCallbacksAndMessages(null)
                onDismiss()
            }
            .show()

    init {
        dialog.findViewById<TextView>(R.id.pairing_code).text = "${code.take(3)} ${code.drop(3)}"
        handler.postDelayed(::dismiss, Pairing.CODE_LIFETIME_MS)
    }

    fun dismiss() = dialog.dismiss()

}
