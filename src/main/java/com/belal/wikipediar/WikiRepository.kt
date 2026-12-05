package com.belal.wikipediar

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class WikiFact(
    val kind: String,
    val title: String,
    val text: String,
    val url: String
)

object WikiRepository {
    private const val USER_AGENT = "WikipediarAndroid/1.0 (https://github.com/Belal-ElKhayat/wikipediar)"
    private const val PREFS_NAME = "wikipediar_prefs"
    private const val KEY_SEEN = "seen_urls"
    const val KEY_TOPIC = "selected_topic"
    const val KEY_SNOOZE_UNTIL = "snoozed_until"

    val TOPICS = mapOf(
        "All" to emptyList(),
        "History" to listOf("World_history", "Ancient_history", "Modern_history"),
        "Science" to listOf("Physics", "Biology", "Chemistry", "History_of_science"),
        "Space" to listOf("Space_exploration", "Astronomy", "Solar_System"),
        "Tech" to listOf("Computer_science", "Software_engineering", "Computing"),
        "Culture" to listOf("Art_history", "Music_history", "World_literature")
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val categoryCache = mutableMapOf<String, List<String>>()

    fun fetchFact(context: Context, topic: String): WikiFact? {
        val seen = getSeenUrls(context)
        val fact = when {
            topic == "History" || (topic == "All" && Math.random() < 0.45) ->
                fetchOnThisDay(seen) ?: fetchRandomSummary(seen)
            topic != "All" && TOPICS.containsKey(topic) ->
                fetchTopicSummary(topic, seen) ?: fetchRandomSummary(seen)
            else -> fetchRandomSummary(seen)
        }
        if (fact != null) markSeen(context, fact.url)
        return fact
    }

    private fun getJson(url: String): JSONObject? {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            return JSONObject(body)
        }
    }

    private fun fetchOnThisDay(seen: Set<String>): WikiFact? {
        val cal = Calendar.getInstance()
        val mm = String.format("%02d", cal.get(Calendar.MONTH) + 1)
        val dd = String.format("%02d", cal.get(Calendar.DAY_OF_MONTH))
        val json = getJson("https://en.wikipedia.org/api/rest_v1/feed/onthisday/events/$mm/$dd") ?: return null
        val events = json.optJSONArray("events") ?: return null
        val indices = (0 until events.length()).shuffled()
        for (i in indices) {
            val ev = events.getJSONObject(i)
            val pages = ev.optJSONArray("pages") ?: continue
            if (pages.length() == 0) continue
            val page = pages.getJSONObject(0)
            val url = page.optJSONObject("content_urls")?.optJSONObject("mobile")?.optString("page")
                ?: continue
            if (url in seen) continue
            val year = ev.optString("year", "")
            val title = page.optJSONObject("titles")?.optString("normalized") ?: "History Fact"
            return WikiFact("On This Day · $year", title, ev.optString("text", ""), url)
        }
        return null
    }

    private fun fetchTopicSummary(topic: String, seen: Set<String>): WikiFact? {
        val cats = TOPICS[topic] ?: return null
        val cat = cats.random()
        val titles = categoryCache[cat] ?: run {
            val url = "https://en.wikipedia.org/w/api.php?action=query&list=categorymembers" +
                "&cmtitle=Category:$cat&cmtype=page&cmlimit=60&format=json"
            val json = getJson(url) ?: return null
            val members = json.optJSONObject("query")?.optJSONArray("categorymembers") ?: return null
            val list = buildList {
                for (i in 0 until members.length()) {
                    val t = members.getJSONObject(i).optString("title")
                    if (t.isNotBlank() && !t.contains(":")) add(t)
                }
            }
            categoryCache[cat] = list
            list
        }
        for (title in titles.shuffled().take(8)) {
            val encoded = URLEncoder.encode(title.replace(" ", "_"), "UTF-8")
            val data = getJson("https://en.wikipedia.org/api/rest_v1/page/summary/$encoded") ?: continue
            val url = data.optJSONObject("content_urls")?.optJSONObject("mobile")?.optString("page")
                ?: continue
            val extract = data.optString("extract", "").trim()
            if (extract.isBlank() || url in seen) continue
            return WikiFact("$topic · Wikipedia", data.optString("title", title), trimSentences(extract), url)
        }
        return null
    }

    private fun fetchRandomSummary(seen: Set<String>): WikiFact? {
        repeat(4) {
            val data = getJson("https://en.wikipedia.org/api/rest_v1/page/random/summary") ?: return@repeat
            val url = data.optJSONObject("content_urls")?.optJSONObject("mobile")?.optString("page")
                ?: return@repeat
            val extract = data.optString("extract", "").trim()
            if (extract.isBlank() || url in seen) return@repeat
            return WikiFact("Random Fact", data.optString("title", "Wikipedia"), trimSentences(extract), url)
        }
        return null
    }

    private fun trimSentences(text: String): String {
        val parts = text.split(". ").take(2).joinToString(". ").trim()
        return if (parts.endsWith(".")) parts else "$parts."
    }

    fun getTopic(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_TOPIC, "All") ?: "All"

    fun setTopic(context: Context, topic: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_TOPIC, topic).apply()
    }

    fun isSnoozed(context: Context): Boolean {
        val until = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getLong(KEY_SNOOZE_UNTIL, 0L)
        return System.currentTimeMillis() < until
    }

    fun snoozeOneHour(context: Context) {
        val until = System.currentTimeMillis() + 60 * 60 * 1000L
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putLong(KEY_SNOOZE_UNTIL, until).apply()
    }

    private fun getSeenUrls(context: Context): Set<String> =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getStringSet(KEY_SEEN, emptySet()) ?: emptySet()

    private fun markSeen(context: Context, url: String) {
        val next = (getSeenUrls(context) + url).toList().takeLast(300).toSet()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putStringSet(KEY_SEEN, next).apply()
    }
}