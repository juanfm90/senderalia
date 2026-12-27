package io.github.juanfm90.senderalia

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle

/** Health Connect la abre cuando el usuario quiere saber para qué se usa el pulso. */
class PrivacyActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AlertDialog.Builder(this).setTitle(R.string.pulso_titulo).setMessage(R.string.pulso_uso)
            .setPositiveButton(android.R.string.ok) { _, _ -> finish() }.setOnCancelListener { finish() }.show()
    }
}
