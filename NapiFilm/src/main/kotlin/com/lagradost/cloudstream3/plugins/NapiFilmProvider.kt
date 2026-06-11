package com.lagradost.cloudstream3.plugins

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*
import org.jsoup.nodes.Element

class NapiFilmProvider : MainAPI() {
    override var mainUrl = "https://napifilm.hu"
    override var name = "NapiFilm"
    override val hasMainPage = true
    override val hasChromecastSupport = true
    override val hasDownloadSupport = true
    override val supportedTypes = setOf(TvType.Movie, TvType.TvSeries)
    override var lang = "hu"

    override val mainPage = mainPageOf(
        "$mainUrl/" to "Legújabb filmek és sorozatok",
        "$mainUrl/sorozatok" to "Sorozatok",
        "$mainUrl/category/28" to "Akció",
        "$mainUrl/category/27" to "Vígjáték",
        "$mainUrl/category/32" to "Horror",
        "$mainUrl/category/33" to "Sci-Fi",
        "$mainUrl/category/36" to "Dráma",
        "$mainUrl/category/29" to "Kaland",
        "$mainUrl/category/31" to "Romantikus",
        "$mainUrl/category/39" to "Animációs",
        "$mainUrl/category/46" to "Western",
        "$mainUrl/category/57" to "Török",
    )

    private fun Element.toSearchResult(): SearchResponse? {
        val anchor = this.selectFirst("a.filename.link") ?: return null
        val href = anchor.attr("href").let {
            if (it.startsWith("http")) it else "$mainUrl$it"
        }
        val title = anchor.attr("title")
            .replace(Regex("\\(\\d{4}\\).*"), "")
            .replace(Regex("online (film|sorozat) magyarul.*"), "")
            .trim()
            .ifEmpty { anchor.text().trim() }

        val poster = this.selectFirst("img")?.attr("src")?.let {
            if (it.startsWith("http")) it else "$mainUrl$it"
        }

        val year = this.selectFirst("small.year")?.text()?.trim()?.toIntOrNull()

        val isSeries = anchor.attr("title").contains("sorozat", ignoreCase = true) ||
                href.contains("/video/")

        return if (isSeries) {
            newTvSeriesSearchResponse(title, href, TvType.TvSeries) {
                this.posterUrl = poster
                this.year = year
            }
        } else {
            newMovieSearchResponse(title, href, TvType.Movie) {
                this.posterUrl = poster
                this.year = year
            }
        }
    }

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val url = if (page == 1) request.data
        else "${request.data}${if (request.data.contains("?")) "&" else "?"}page=$page"

        val doc = app.get(url).document
        val items = doc.select("div.row.list div.card, div.col-6 div.card, div.col-sm-4 div.card")
            .mapNotNull { it.toSearchResult() }

        val hasNext = doc.selectFirst("a[rel=next], .pagination .next, a:contains(Következő)") != null

        return newHomePageResponse(request.name, items, hasNext)
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val doc = app.get("$mainUrl/?search=${query.encodeUrl()}").document
        return doc.select("div.row.list div.card, div.col-6 div.card, div.col-sm-4 div.card")
            .mapNotNull { it.toSearchResult() }
    }

    override suspend fun load(url: String): LoadResponse? {
        val doc = app.get(url).document

        val title = doc.selectFirst("h1#title-video span[itemprop=name], h1#title-video")
            ?.text()?.trim() ?: return null

        val poster = doc.selectFirst("meta[property=og:image]")?.attr("content")
            ?: doc.selectFirst("img[itemprop=image]")?.attr("src")?.let {
                if (it.startsWith("http")) it else "$mainUrl$it"
            }

        val description = doc.selectFirst("meta[name=description]")?.attr("content")?.trim()

        val year = doc.selectFirst("meta[itemprop=datePublished]")?.attr("content")?.toIntOrNull()
            ?: doc.selectFirst("a[href*='/videos/20']")?.text()?.trim()?.toIntOrNull()

        val genres = doc.select("span[itemprop=genre]").map { it.text().trim() }

        val rating = doc.selectFirst(".h5[style*=gold], span.h5")?.text()?.trim()?.toFloatOrNull()
            ?.let { (it * 1000).toInt() }

        val actors = doc.select("span[itemprop=name]").map {
            ActorData(Actor(it.text().trim()))
        }

        val isSeries = doc.selectFirst("meta[property=og:title]")?.attr("content")
            ?.contains("sorozat", ignoreCase = true) == true ||
                doc.selectFirst("a.btn-danger[title*=évad]") != null

        if (isSeries) {
            val episodes = mutableListOf<Episode>()

            val seasonLinks = doc.select("a.btn.btn-danger[title*=évad]:not([title*=rész])")
            val seasonNumbers = mutableMapOf<String, Int>()

            doc.select("a.btn.btn-danger[title*=évad][title*=rész]").forEach { el ->
                val epTitle = el.attr("title")
                val seasonMatch = Regex("(\\d+)\\.évad").find(epTitle)
                val epMatch = Regex("(\\d+)\\.rész").find(epTitle)
                val seasonNum = seasonMatch?.groupValues?.get(1)?.toIntOrNull() ?: 1
                val epNum = epMatch?.groupValues?.get(1)?.toIntOrNull() ?: 1
                val epHref = el.attr("href").let {
                    if (it.startsWith("http")) it else "$mainUrl$it"
                }
                episodes.add(
                    Episode(
                        data = epHref,
                        name = "$seasonNum. évad $epNum. rész",
                        season = seasonNum,
                        episode = epNum
                    )
                )
            }

            if (episodes.isEmpty()) {
                val currentUrl = doc.selectFirst("meta[property=og:url]")?.attr("content") ?: url
                val currentTitle = doc.selectFirst("meta[property=og:title]")?.attr("content") ?: title
                val seasonMatch = Regex("(\\d+)\\.évad").find(currentTitle)
                val epMatch = Regex("(\\d+)\\.rész").find(currentTitle)
                episodes.add(
                    Episode(
                        data = currentUrl,
                        name = currentTitle,
                        season = seasonMatch?.groupValues?.get(1)?.toIntOrNull() ?: 1,
                        episode = epMatch?.groupValues?.get(1)?.toIntOrNull() ?: 1
                    )
                )
            }

            return newTvSeriesLoadResponse(title, url, TvType.TvSeries, episodes) {
                this.posterUrl = poster
                this.plot = description
                this.year = year
                this.tags = genres
                this.rating = rating
                this.actors = actors
            }
        } else {
            return newMovieLoadResponse(title, url, TvType.Movie, url) {
                this.posterUrl = poster
                this.plot = description
                this.year = year
                this.tags = genres
                this.rating = rating
                this.actors = actors
            }
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        val doc = app.get(data).document

        val iframeUrl = doc.selectFirst("iframe.metaframe, iframe[src*=video], iframe[src*=embed], iframe[src*=player]")
            ?.attr("src") ?: return false

        loadExtractor(iframeUrl, data, subtitleCallback, callback)

        return true
    }
}
