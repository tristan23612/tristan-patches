@file:JvmName("SpamTest")

package app.reseam.dcinside.spamTest

import android.annotation.SuppressLint
import android.view.View
import android.widget.TextView
import app.reseam.runtime.Export
import app.reseam.runtime.ToggleValue

private const val BUTTON_ID = "reseam_spam_test_button"
private const val SUBJECT_ID = "read_header_subject"

@Volatile private var showSpamTestButtonValue: ToggleValue? = null

/** Receives the patch setting used to control the duplicate-post search button. */
@Export
fun showSpamTestButton(key: String, defaultValue: Boolean) {
    showSpamTestButtonValue = ToggleValue("tristan-patches", key, defaultValue)
}

/** Binds the search button and opens a search session for the displayed post title. */
@SuppressLint("DiscouragedApi")
@Export
fun setupSpamTestButton(view: View?) {
    view ?: return
    val root = view.rootView
    val resources = root.resources
    val packageName = root.context.packageName
    val buttonId = resources.getIdentifier(BUTTON_ID, "id", packageName)
    val subjectId = resources.getIdentifier(SUBJECT_ID, "id", packageName)
    if (buttonId == 0 || subjectId == 0) return

    val button = root.findViewById<View>(buttonId) ?: return
    val subjectView = root.findViewById<TextView>(subjectId) ?: return
    val enabled = showSpamTestButtonValue?.value == true
    button.visibility = if (enabled) View.VISIBLE else View.GONE
    button.setOnClickListener(null)
    if (!enabled) return

    button.setOnClickListener { clickedView ->
        val title = subjectView.text.toString().removePostPrefix()
        SpamTestSession(clickedView.context, title).start()
    }
}

private fun String.removePostPrefix(): String {
    if (!startsWith("[")) return this
    val endIndex = indexOf(']')
    return if (endIndex > 0 && length > endIndex + 1) substring(endIndex + 1).trim() else this
}
