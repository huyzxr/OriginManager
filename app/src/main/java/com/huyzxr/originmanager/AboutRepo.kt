package com.huyzxr.originmanager

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Dữ liệu Tác giả & Nguồn GitHub, cache local + ETag (304 không tốn rate limit). */
data class AboutSnapshot(
    val name: String = AboutRepo.OWNER,
    val login: String = AboutRepo.OWNER,
    val bio: String = "",
    val repos: Int = -1,
    val followers: Int = -1,
    val following: Int = -1,
    val avatar: ImageBitmap? = null,
    val repoSummary: String = "${AboutRepo.OWNER}/${AboutRepo.REPO}",
    val moduleSummary: String = "${AboutRepo.OWNER}/${AboutRepo.MODULE_REPO}",
    val releaseTag: String? = null,
    val releaseDate: String = "",
    val releaseApkUrl: String? = null,
    val hasUpdate: Boolean = false,
    val installedVersion: String = "3.0",
    val syncedAt: Long = 0L,
)

class AboutRepo(context: Context) {
    companion object {
        const val OWNER = "huyzxr"
        const val REPO = "OriginManager"
        const val MODULE_REPO = "vivo-iqoo-thermal-killer"
    }

    private val appCtx = context.applicationContext
    private val prefs = appCtx.getSharedPreferences("github", 0)
    private val avatarFile = File(appCtx.filesDir, "avatar.png")
    val installed: String = runCatching {
        appCtx.packageManager.getPackageInfo(appCtx.packageName, 0).versionName ?: "3.0"
    }.getOrDefault("3.0")

    fun loadCached(): AboutSnapshot {
        val av = if (avatarFile.exists()) {
            runCatching { BitmapFactory.decodeFile(avatarFile.path)?.asImageBitmap() }.getOrNull()
        } else null
        return buildSnapshot(
            user = cached("user"),
            repo = cached("repo"),
            release = cached("release"),
            module = cached("module"),
            avatar = av,
            syncedAt = prefs.getLong("synced", 0L),
        )
    }

    suspend fun refresh(): AboutSnapshot = withContext(Dispatchers.IO) {
        val u = fetchJson("user", "https://api.github.com/users/$OWNER")
        val r = fetchJson("repo", "https://api.github.com/repos/$OWNER/$REPO")
        val rel = fetchJson("release", "https://api.github.com/repos/$OWNER/$REPO/releases/latest")
        val m = fetchJson("module", "https://api.github.com/repos/$OWNER/$MODULE_REPO")
        var av: ImageBitmap? = null
        if (u != null) {
            val url = u.optString("avatar_url", "")
            if (url.isNotEmpty()) {
                av = fetchAvatar(url + (if (url.contains("?")) "&" else "?") + "s=240")
            }
        }
        if (av == null && avatarFile.exists()) {
            av = runCatching { BitmapFactory.decodeFile(avatarFile.path)?.asImageBitmap() }.getOrNull()
        }
        val synced = if (u != null) {
            val now = System.currentTimeMillis()
            prefs.edit().putLong("synced", now).apply()
            now
        } else prefs.getLong("synced", 0L)
        buildSnapshot(u, r, rel, m, av, synced)
    }

    private fun buildSnapshot(
        user: JSONObject?,
        repo: JSONObject?,
        release: JSONObject?,
        module: JSONObject?,
        avatar: ImageBitmap?,
        syncedAt: Long,
    ): AboutSnapshot {
        val nameRaw = user?.optString("name", "") ?: ""
        val name = if (nameRaw.isEmpty() || nameRaw == "null") OWNER else nameRaw
        val bioRaw = user?.optString("bio", "") ?: ""
        val bio = if (bioRaw == "null") "" else bioRaw
        val hasUser = user != null && user.has("login")

        val tag = release?.optString("tag_name", "")?.takeIf { it.isNotEmpty() }
        val hasUpdate = tag != null && newer(tag, installed)
        return AboutSnapshot(
            name = name,
            login = OWNER,
            bio = bio,
            repos = if (hasUser) user!!.optInt("public_repos") else -1,
            followers = if (hasUser) user!!.optInt("followers") else -1,
            following = if (hasUser) user!!.optInt("following") else -1,
            avatar = avatar,
            repoSummary = repoLine(repo, "$OWNER/$REPO"),
            moduleSummary = repoLine(module, "$OWNER/$MODULE_REPO"),
            releaseTag = tag,
            releaseDate = if (tag != null) shortDate(release?.optString("published_at", "") ?: "") else "",
            releaseApkUrl = if (tag != null) findApkAssetUrl(release!!) else null,
            hasUpdate = hasUpdate,
            installedVersion = installed,
            syncedAt = syncedAt,
        )
    }

    private fun open(url: String, etag: String?): HttpURLConnection {
        val c = URI(url).toURL().openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 10000
        c.useCaches = false
        c.setRequestProperty("User-Agent", "OriginManager")
        c.setRequestProperty("Accept", "application/vnd.github+json")
        if (etag != null) c.setRequestProperty("If-None-Match", etag)
        return c
    }

    private fun fetchJson(key: String, url: String): JSONObject? {
        runCatching {
            val c = open(url, prefs.getString("${key}_etag", null))
            val code = c.responseCode
            if (code == 200) {
                val body = readAll(c.inputStream).toString(Charsets.UTF_8)
                prefs.edit().putString(key, body).putString("${key}_etag", c.getHeaderField("ETag")).apply()
                c.disconnect()
                return JSONObject(body)
            }
            c.disconnect()
            if (code == 404) {
                prefs.edit().remove(key).remove("${key}_etag").apply()
                return JSONObject()
            }
        }
        return cached(key)
    }

    private fun fetchAvatar(url: String): ImageBitmap? {
        runCatching {
            val c = open(url, if (avatarFile.exists()) prefs.getString("avatar_etag", null) else null)
            val code = c.responseCode
            if (code == 200) {
                val data = readAll(c.inputStream)
                val bmp = BitmapFactory.decodeByteArray(data, 0, data.size)
                if (bmp != null) {
                    FileOutputStream(avatarFile).use { it.write(data) }
                    prefs.edit().putString("avatar_etag", c.getHeaderField("ETag")).apply()
                    c.disconnect()
                    return bmp.asImageBitmap()
                }
            }
            c.disconnect()
        }
        return null
    }

    private fun readAll(input: InputStream): ByteArray = input.use { i ->
        val o = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        while (true) {
            val n = i.read(buf)
            if (n <= 0) break
            o.write(buf, 0, n)
        }
        o.toByteArray()
    }

    private fun cached(key: String): JSONObject? {
        val s = prefs.getString(key, null) ?: return null
        return runCatching { JSONObject(s) }.getOrNull()
    }

    private fun findApkAssetUrl(rel: JSONObject): String {
        val assets: JSONArray? = rel.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val u = assets.optJSONObject(i)?.optString("browser_download_url", "") ?: ""
                if (u.endsWith(".apk")) return u
            }
        }
        val html = rel.optString("html_url", "")
        return html.ifEmpty { "https://github.com/$OWNER/$REPO/releases/latest" }
    }

    private fun repoLine(r: JSONObject?, fallback: String): String {
        if (r == null || !r.has("full_name")) return fallback
        val sb = StringBuilder()
        sb.append("★ ").append(r.optInt("stargazers_count")).append("  ·  fork ").append(r.optInt("forks_count"))
        val lic = r.optJSONObject("license")?.optString("spdx_id", "") ?: ""
        if (lic.isNotEmpty() && lic != "NOASSERTION") sb.append("  ·  ").append(lic)
        return sb.toString()
    }

    private fun shortDate(iso: String): String = runCatching {
        val input = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val d = input.parse(iso) ?: return ""
        SimpleDateFormat(I18n.datePattern(), I18n.locale()).format(d)
    }.getOrDefault("")

    fun formatSyncTime(ms: Long): String =
        SimpleDateFormat("HH:mm · dd/MM", Locale.US).format(Date(ms))

    private fun newer(tag: String, cur: String): Boolean {
        val x = ver(tag)
        val y = ver(cur)
        val n = maxOf(x.size, y.size)
        for (i in 0 until n) {
            val p = if (i < x.size) x[i] else 0
            val q = if (i < y.size) y[i] else 0
            if (p != q) return p > q
        }
        return false
    }

    private fun ver(s: String): IntArray =
        s.replace(Regex("[^0-9.]"), "").split('.').map { it.toIntOrNull() ?: 0 }.toIntArray()
}
