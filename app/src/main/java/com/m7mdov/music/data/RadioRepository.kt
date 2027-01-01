package com.m7mdov.music.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.IOException

/** Community directory of public radio streams: https://www.radio-browser.info */
class RadioRepository {
    private val hosts = listOf(
        "de1.api.radio-browser.info",
        "fi1.api.radio-browser.info",
        "at1.api.radio-browser.info",
    )
    private val common = "hidebroken=true&order=clickcount&reverse=true"

    suspend fun byCountry(code: String, tag: String?): List<Station> =
        if (tag == null) get("/json/stations/bycountrycodeexact/${Http.enc(code)}?$common&limit=150")
        else get("/json/stations/search?countrycode=${Http.enc(code)}&tag=${Http.enc(tag)}&$common&limit=150")

    suspend fun search(query: String): List<Station> =
        get("/json/stations/search?name=${Http.enc(query)}&$common&limit=60")

    private suspend fun get(path: String): List<Station> = withContext(Dispatchers.IO) {
        var last: Exception? = null
        for (host in hosts) {
            try {
                return@withContext parse(Http.get("https://$host$path"))
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IOException("radio")
    }

    private fun parse(json: String): List<Station> {
        val arr = JSONArray(json)
        val out = ArrayList<Station>(arr.length())
        val seen = HashSet<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val url = o.optString("url_resolved").ifBlank { o.optString("url") }
            val name = o.optString("name").trim()
            if (!url.startsWith("http") || name.isBlank()) continue
            if (!seen.add(name.lowercase() + url)) continue
            out += Station(
                uuid = o.optString("stationuuid"),
                name = name,
                url = url,
                favicon = o.optString("favicon"),
                tags = o.optString("tags").split(',').take(3).joinToString(" · "),
                country = o.optString("countrycode"),
            )
        }
        return out
    }
}
