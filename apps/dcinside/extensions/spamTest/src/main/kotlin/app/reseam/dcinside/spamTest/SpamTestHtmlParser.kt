package app.reseam.dcinside.spamTest

import org.jsoup.nodes.Document

internal object SpamTestHtmlParser {
    fun parse(document: Document): List<SpamTestResult> =
        document.select("ul.sch_result_list > li").mapNotNull { row ->
            val titleElement = row.selectFirst("a.tit_txt") ?: return@mapNotNull null
            val contentElement = row.selectFirst("p.link_dsc_txt:not(.dsc_sub)")
            val subElement = row.selectFirst("p.link_dsc_txt.dsc_sub") ?: return@mapNotNull null
            val galleryNameElement = subElement.selectFirst("a.sub_txt") ?: return@mapNotNull null
            val dateElement = subElement.selectFirst("span.date_time") ?: return@mapNotNull null

            val title = titleElement.text().trim()
            if (title.isEmpty()) return@mapNotNull null

            SpamTestResult(
                title = title,
                content = contentElement?.text()?.trim().orEmpty(),
                galleryName = galleryNameElement.text().trim(),
                dateTime = dateElement.text().trim(),
            )
        }
}
