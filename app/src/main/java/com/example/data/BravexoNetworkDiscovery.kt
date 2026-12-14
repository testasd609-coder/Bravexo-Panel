package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Discovers real live Client Panel and Business Inquiry routes on https://bravexo.pl
 * so the Android app always connects to the active endpoints hosted on bravexo.pl.
 */
class BravexoNetworkDiscovery {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val panelCandidates = listOf(
        "/panel-klienta",
        "/panel",
        "/klient",
        "/login",
        "/logowanie",
    )

    private val inquiryCandidates = listOf(
        "/panel-klienta",
        "/rejestracja",
        "/zapytanie",
        "/konsultacja",
        "/kontakt",
    )

    suspend fun discoverLiveEndpoints(): ConnectionStatus = withContext(Dispatchers.IO) {
        try {
            val homeReq = Request.Builder()
                .url(BravexoConfig.BASE_URL)
                .header("User-Agent", "BravexoPanelAndroid/1.0")
                .get()
                .build()

            val html = client.newCall(homeReq).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext ConnectionStatus.Offline("Serwer bravexo.pl zwrócił kod HTTP ${response.code}")
                }
                response.body?.string().orEmpty()
            }

            // Extract href links from live bravexo.pl HTML
            val hrefRegex = Regex("""href=["'](/[^"'#?]+)["']""", RegexOption.IGNORE_CASE)
            val discoveredPaths = hrefRegex.findAll(html)
                .map { it.groupValues[1].trimEnd('/') }
                .filter { it.isNotEmpty() }
                .distinct()
                .toList()

            val foundPanelPath = discoveredPaths.firstOrNull { path ->
                val low = path.lowercase()
                low.contains("panel") || low.contains("klient") || low.contains("login") || low.contains("logow")
            } ?: probeFirstReachablePath(panelCandidates)

            val foundInquiryPath = discoveredPaths.firstOrNull { path ->
                val low = path.lowercase()
                low.contains("zapyt") || low.contains("wniosek") || low.contains("rejestr") ||
                    low.contains("konsult") || low.contains("kontakt")
            } ?: foundPanelPath ?: probeFirstReachablePath(inquiryCandidates)

            val panelUrl = resolveUrl(foundPanelPath ?: "/panel-klienta")
            val inquiryUrl = resolveUrl(foundInquiryPath ?: "/panel-klienta")

            ConnectionStatus.Online(
                panelUrl = panelUrl,
                inquiryUrl = inquiryUrl,
                discoveredFromSite = foundPanelPath != null,
            )
        } catch (e: Exception) {
            ConnectionStatus.Offline(
                reason = e.localizedMessage ?: "Nie udało się połączyć z bravexo.pl"
            )
        }
    }

    private fun probeFirstReachablePath(candidates: List<String>): String? {
        for (path in candidates) {
            try {
                val req = Request.Builder()
                    .url(resolveUrl(path))
                    .header("User-Agent", "BravexoPanelAndroid/1.0")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (resp.code in 200..399) {
                        val finalPath = resp.request.url.encodedPath
                        return if (finalPath.isNullOrBlank()) path else finalPath
                    }
                }
            } catch (_: Exception) {
                // Try next candidate
            }
        }
        return null
    }

    private fun resolveUrl(path: String): String {
        if (path.startsWith("https://")) return path
        val clean = if (path.startsWith("/")) path else "/$path"
        return "${BravexoConfig.BASE_URL}$clean"
    }
}
