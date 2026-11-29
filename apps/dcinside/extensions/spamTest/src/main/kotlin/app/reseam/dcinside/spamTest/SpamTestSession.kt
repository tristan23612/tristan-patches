package app.reseam.dcinside.spamTest

import android.content.Context
import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import app.reseam.dcinside.management.ui.ManagementDialogSession
import app.reseam.dcinside.management.ui.ManagementDialogUi
import app.reseam.runtime.ui.BrandDialog
import app.reseam.runtime.ui.Ui
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import org.jsoup.Jsoup
import java.io.IOException

internal class SpamTestSession(
    context: Context,
    private val title: String,
) : ManagementDialogSession<SpamTestSession.Step>(context, Step.LOADING) {
    internal enum class Step { LOADING, RESULT, ERROR }

    private var results = emptyList<SpamTestResult>()
    private var errorMessage = "검색 요청 중 오류가 발생했습니다."

    override fun createDialog(ui: Ui, step: Step): BrandDialog.Builder = when (step) {
        Step.LOADING -> ui.dialog()
            .title("순회검사")
            .message("\"$title\" 검색 중입니다...")
            .dismissAction("취소")

        Step.ERROR -> ui.dialog()
            .title("순회검사")
            .message(errorMessage)
            .dismissAction("확인")

        Step.RESULT -> resultsDialog(ui)
    }

    override fun onStepShown(step: Step) {
        if (step == Step.LOADING) fetchResults()
    }

    private fun fetchResults() {
        SpamTestApiClient.fetchSpamTestResults(title, object : Callback {
            override fun onFailure(call: Call, error: IOException) {
                errorMessage = "검색 요청 중 오류가 발생했습니다."
                transitionTo(Step.ERROR)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use {
                    if (!it.isSuccessful) {
                        errorMessage = "검색 요청 중 오류가 발생했습니다. (HTTP ${it.code})"
                        transitionTo(Step.ERROR)
                        return
                    }
                    try {
                        results = SpamTestHtmlParser.parse(Jsoup.parse(it.body.string()))
                        transitionTo(Step.RESULT)
                    } catch (_: Exception) {
                        errorMessage = "검색 결과를 읽어오지 못했습니다."
                        transitionTo(Step.ERROR)
                    }
                }
            }
        })
    }

    private fun resultsDialog(ui: Ui): BrandDialog.Builder {
        val snapshot = results.toList()
        if (snapshot.isEmpty()) {
            return ui.dialog()
                .title("순회검사")
                .message("\"$title\" 검색 결과가 없습니다.")
                .dismissAction("닫기")
        }

        val list = ManagementDialogUi.heightLimitedList(context, 0.5f)
        list.adapter = object : ArrayAdapter<SpamTestResult>(context, 0, snapshot) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val item = getItem(position) ?: return View(context)
                return createResultRow(ui, item)
            }
        }

        val header = ui.text("\"$title\" 검색 결과 · ${snapshot.size}건", ui.type.bodyMedium, ui.colors.onSurface)
            .apply { setPadding(ui.px(20f), ui.px(8f), ui.px(20f), ui.px(8f)) }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(header)
            addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        return ui.dialog()
            .title("순회검사")
            .view(content)
            .dismissAction("닫기")
    }

    private fun createResultRow(ui: Ui, item: SpamTestResult): View =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val horizontalPadding = ui.px(20f)
            val verticalPadding = ui.px(10f)
            setPadding(horizontalPadding, verticalPadding, horizontalPadding, verticalPadding)

            addView(ui.text(item.title, ui.type.titleMedium, ui.colors.onSurface).singleLineEllipsized())
            if (item.content.isNotEmpty()) {
                addView(ui.text(item.content, ui.type.bodyMedium, ui.colors.onSurface).singleLineEllipsized())
            }
            addView(
                ui.text("${item.galleryName} ${item.dateTime}".trim(), ui.type.labelMedium, ui.colors.onSurfaceVariant)
            )
        }

    private fun TextView.singleLineEllipsized() = apply {
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
}
