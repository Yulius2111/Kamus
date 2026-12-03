package com.kamus.notif

import android.text.Html
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class HttpException(val code: Int, msg: String) : Exception("HTTP $code: $msg")

data class OnlineResult(val text: String, val source: String, val ms: Long)

/** HTTP sederhana. */
object Net {
    private const val UA =
        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0 Mobile Safari/537.36"

    fun request(
        url: String,
        method: String = "GET",
        headers: Map<String, String> = emptyMap(),
        body: String? = null,
        timeoutMs: Int = 8000
    ): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method
            c.connectTimeout = timeoutMs
            c.readTimeout = timeoutMs
            c.setRequestProperty("User-Agent", UA)
            for ((k, v) in headers) c.setRequestProperty(k, v)
            if (body != null) {
                c.doOutput = true
                c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            if (code !in 200..299) throw HttpException(code, text.take(100))
            return text
        } finally {
            c.disconnect()
        }
    }

    fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
}

/**
 * Tiga sumber online tanpa API key, dipakai berlapis:
 * 0 = Google Translate (translate_a/single, client=gtx)
 * 1 = MyMemory
 * 2 = Microsoft Edge Translator
 * `from` = "en" / "id" / null (otomatis).
 */
object Online {
    val names = listOf("Google", "MyMemory", "Microsoft")

    val orders = listOf(
        intArrayOf(0, 1, 2), intArrayOf(0, 2, 1), intArrayOf(1, 0, 2),
        intArrayOf(1, 2, 0), intArrayOf(2, 0, 1), intArrayOf(2, 1, 0)
    )

    fun orderLabels(): Array<String> =
        orders.map { o -> o.joinToString(" → ") { names[it] } }.toTypedArray()

    fun translate(id: Int, q: String, from: String?): String = when (id) {
        0 -> google(q, from)
        1 -> myMemory(q, from)
        else -> microsoft(q, from)
    }

    /** Coba sumber satu per satu sesuai urutan sampai ada hasil. */
    fun layered(q: String, from: String?, order: IntArray): OnlineResult {
        val errors = ArrayList<String>()
        var fallback: OnlineResult? = null
        for (id in order) {
            val t0 = System.nanoTime()
            try {
                val t = translate(id, q, from).trim()
                val ms = (System.nanoTime() - t0) / 1_000_000
                if (t.isEmpty()) {
                    errors.add("${names[id]}: kosong")
                    continue
                }
                val r = OnlineResult(t, names[id], ms)
                if (!t.equals(q.trim(), ignoreCase = true)) return r
                if (fallback == null) fallback = r
            } catch (e: Exception) {
                errors.add("${names[id]}: ${e.message?.take(60)}")
            }
        }
        return fallback ?: throw Exception(errors.joinToString("; "))
    }

    // ---------- 1. Google ----------

    private fun googleCall(q: String, from: String?, to: String): Pair<String, String> {
        val url = "https://translate.googleapis.com/translate_a/single?client=gtx" +
                "&sl=${from ?: "auto"}&tl=$to&dt=t&q=${Net.enc(q)}"
        val json = JSONArray(Net.request(url))
        val segs = json.getJSONArray(0)
        val sb = StringBuilder()
        for (i in 0 until segs.length()) sb.append(segs.getJSONArray(i).optString(0, ""))
        val detected = json.optString(2, "")
        return sb.toString().trim() to detected
    }

    private fun google(q: String, from: String?): String {
        val to = if (from == "id") "en" else "id"
        var r = googleCall(q, from, to)
        if (from == null && r.second == "id") r = googleCall(q, null, "en")
        return r.first
    }

    // ---------- 2. MyMemory ----------

    private fun myMemoryCall(q: String, pair: String): String {
        val url = "https://api.mymemory.translated.net/get?q=${Net.enc(q)}&langpair=${Net.enc(pair)}"
        val o = JSONObject(Net.request(url))
        val status = o.optInt("responseStatus", 200)
        if (status != 200) throw Exception(o.optString("responseDetails", "status $status").take(80))
        val raw = o.getJSONObject("responseData").getString("translatedText")
        return Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString().trim()
    }

    private fun myMemory(q: String, from: String?): String {
        val pair = when (from) {
            "en" -> "en|id"
            "id" -> "id|en"
            else -> "Autodetect|id"
        }
        var t = myMemoryCall(q, pair)
        if (from == null && t.equals(q.trim(), ignoreCase = true)) t = myMemoryCall(q, "Autodetect|en")
        return t
    }

    // ---------- 3. Microsoft Edge Translator ----------

    private var msTokenValue: String? = null
    private var msTokenAt = 0L

    private fun msToken(force: Boolean): String {
        val now = System.currentTimeMillis()
        val cached = msTokenValue
        if (!force && cached != null && now - msTokenAt < 8 * 60_000L) return cached
        val t = Net.request("https://edge.microsoft.com/translate/auth").trim()
        msTokenValue = t
        msTokenAt = now
        return t
    }

    private fun msCall(q: String, to: String, from: String?, retry: Boolean): Pair<String, String> {
        val url = "https://api-edge.cognitive.microsofttranslator.com/translate?api-version=3.0&to=$to" +
                (if (from != null) "&from=$from" else "")
        val body = JSONArray().put(JSONObject().put("Text", q)).toString()
        try {
            val resp = Net.request(
                url, "POST",
                mapOf(
                    "Authorization" to "Bearer ${msToken(false)}",
                    "Content-Type" to "application/json"
                ),
                body
            )
            val o = JSONArray(resp).getJSONObject(0)
            val det = o.optJSONObject("detectedLanguage")?.optString("language", "") ?: ""
            val t = o.getJSONArray("translations").getJSONObject(0).getString("text")
            return t to det
        } catch (e: HttpException) {
            if (e.code == 401 && retry) {
                msToken(true)
                return msCall(q, to, from, false)
            }
            throw e
        }
    }

    private fun microsoft(q: String, from: String?): String {
        val to = if (from == "id") "en" else "id"
        var r = msCall(q, to, from, true)
        if (from == null && r.second == "id") r = msCall(q, "en", null, true)
        return r.first
    }
}
