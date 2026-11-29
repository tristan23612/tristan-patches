package app.reseam.patches.dcinside.manager.spamTest

import app.reseam.dcinside.settings.DcinsideSettings
import app.reseam.dcinside.settings.DcinsideStrings
import app.reseam.dcinside.spamTest.bindings.SpamTest
import app.reseam.patch.*
import app.reseam.patch.dex.AccessFlags
import app.reseam.patches.dcinside.core.DCINSIDE
import app.reseam.patches.dcinside.core.DcinsideSettingsPages
import app.reseam.patches.dcinside.core.dcinsideSettings
import app.reseam.patch.settings.section
import app.reseam.patches.dcinside.DcinsidePatchStrings

private const val SPAM_TEST_BUTTON_ID = "reseam_spam_test_button"

private fun PatchRuntime.addSpamTestButtonResource() {
    resources.addId(SPAM_TEST_BUTTON_ID)
        ?: error("Could not add id/$SPAM_TEST_BUTTON_ID")

    val pushId = resources.id("id", "read_header_enable_push")
        ?: error("Could not find id/read_header_enable_push")
    val replyCountId = resources.id("id", "read_header_reply_count_wrap")
        ?: error("Could not find id/read_header_reply_count_wrap")

    resources.editXml("layout", "view_read_header") {
        declareNamespace("app", "http://schemas.android.com/apk/res-auto")

        root.descendants().firstOrNull {
            resourceRef(it["android:id"] ?: "") == pushId
        } ?: error("Could not find @id/read_header_enable_push in layout/view_read_header")
        val replyCount = root.descendants().firstOrNull {
            resourceRef(it["android:id"] ?: "") == replyCountId
        } ?: error("Could not find @id/read_header_reply_count_wrap in layout/view_read_header")

        val spamTestButton = createElement("TextView").apply {
            this["android:textAppearance"] = "?attr/textTypePostExt"
            this["android:textSize"] = "13sp"
            this["android:textColor"] = "?attr/colorAccent"
            this["android:gravity"] = "center"
            this["android:id"] = "@id/$SPAM_TEST_BUTTON_ID"
            this["android:text"] = "순회검사"
            this["android:background"] = "@drawable/rounded_border_reply"
            this["android:paddingTop"] = "6dp"
            this["android:paddingBottom"] = "6dp"
            this["android:paddingStart"] = "3dp"
            this["android:paddingEnd"] = "4dp"
            this["android:layout_width"] = "wrap_content"
            this["android:layout_height"] = "wrap_content"
            this["android:layout_marginEnd"] = "6dp"
            this["android:singleLine"] = "true"
            this["android:includeFontPadding"] = "false"
            this["android:visibility"] = "gone"
            this["app:layout_constraintEnd_toStartOf"] = "@id/read_header_reply_count_wrap"
            this["app:layout_constraintTop_toTopOf"] = "@id/read_header_reply_count_wrap"
            this["app:layout_constraintBottom_toBottomOf"] = "@id/read_header_reply_count_wrap"
        }

        val parent = replyCount.parent
            ?: error("read_header_reply_count_wrap has no parent in layout/view_read_header")
        parent.insertBefore(spamTestButton, replyCount)
    }
}

@Suppress("unused")
val spamTestPatch = patch(DcinsidePatchStrings.spamTest) {
    description(DcinsidePatchStrings.spamTestDescription)
    compatibleWith(DCINSIDE)
    settings(
        dcinsideSettings,
        section(
            DcinsideSettingsPages.Management,
            DcinsideStrings.sectionSpam,
            DcinsideSettings.showSpamTest,
        )
    )

    execute {
        addSpamTestButtonResource()

        appEntry {
            SpamTest.showSpamTestButton(string(DcinsideSettings.showSpamTest.key), bool(DcinsideSettings.showSpamTest.default))
        }

        methods("post header method") {
            flags(AccessFlags.PUBLIC or AccessFlags.FINAL)
            literals(
                resources.id("string", "post_info_hit_counts")?.toLong() ?: error("Could not find string/post_info_hit_counts"),
                resources.id("string", "auto_delete_post_date")?.toLong() ?: error("Could not find string/auto_delete_post_date"),
            )
            returns(Type.Void)
        }.single().before {
            SpamTest.setupSpamTestButton(thisObject)
        }
    }
}

private fun XmlElement.descendants(): Sequence<XmlElement> =
    sequenceOf(this) + children.asSequence().flatMap { it.descendants() }
