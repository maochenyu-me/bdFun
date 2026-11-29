// [本地新增] 本文件为 bdFun 二次开发新增，非上游代码；合并 upstream 时优先保留。
package com.aritxonly.bdfun.music

import com.aritxonly.bdfun.core.common.AppError
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.feature.music.application.LyricCandidate
import com.aritxonly.bdfun.feature.music.application.LyricQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder

/**
 * 在线歌词：网易云 / QQ / 酷狗。
 *
 * 端点与参数对齐 BiliPai 的 `LyricsNetworkProviders`（Apache-2.0），
 * 但这里**只取歌词文本**，不下载任何封面或专辑信息；并且在 `:app` 内实现，
 * 不新增 `infra:bili` 分片——它是本功能私有的第三方源，不该混进 B 站接口层。
 *
 * 失败一律返回 [Outcome.Failure]，不抛异常：歌词拿不到不该打断播放。
 */
internal object MusicLyricsNetwork {

    private const val NETEASE = "netease"
    private const val QQ = "qq"
    private const val KUGOU = "kugou"

    suspend fun search(query: LyricQuery, client: OkHttpClient): Outcome<List<LyricCandidate>> =
        withContext(Dispatchers.IO) {
            val keyword = URLEncoder.encode("${query.title} ${query.artist}".trim(), "UTF-8")
            // 三个源并行意义不大：网易云命中率最高，先问它，失败再依次降级。
            val attempts = listOf<(String) -> Outcome<List<LyricCandidate>>>(
                { searchNetease(it, client) },
                { searchQq(it, client) },
                { searchKugou(it, client) },
            )
            var lastError: AppError? = null
            for (attempt in attempts) {
                when (val result = attempt(keyword)) {
                    is Outcome.Success -> if (result.value.isNotEmpty()) return@withContext result
                    is Outcome.Failure -> lastError = result.error
                }
            }
            Outcome.Failure(lastError ?: AppError.Network("没有找到歌词"))
        }

    suspend fun fetchLyrics(candidate: LyricCandidate, client: OkHttpClient): Outcome<String> =
        withContext(Dispatchers.IO) {
            when (candidate.source) {
                NETEASE -> fetchNeteaseLyrics(candidate.remoteId, client)
                QQ -> fetchQqLyrics(candidate.remoteId, client)
                KUGOU -> fetchKugouLyrics(candidate.remoteId, client)
                else -> Outcome.Failure(AppError.Network("未知歌词源"))
            }
        }

    // ------------------------------------------------------------ 网易云

    private fun searchNetease(keyword: String, client: OkHttpClient): Outcome<List<LyricCandidate>> =
        requestJson("https://music.163.com/api/search/get?s=$keyword&type=1&limit=10&offset=0", client) { json ->
            val songs = json.optJSONObject("result")?.optJSONArray("songs") ?: return@requestJson emptyList()
            (0 until songs.length()).mapNotNull { index ->
                val song = songs.optJSONObject(index) ?: return@mapNotNull null
                val artists = song.optJSONArray("artists")?.let { array ->
                    (0 until array.length()).mapNotNull { array.optJSONObject(it)?.optString("name") }
                        .joinToString("/")
                }.orEmpty()
                LyricCandidate(
                    source = NETEASE,
                    sourceLabel = "网易云",
                    remoteId = song.optString("id"),
                    title = song.optString("name"),
                    artist = artists,
                    durationMs = song.optLong("duration", 0L),
                )
            }
        }

    private fun fetchNeteaseLyrics(id: String, client: OkHttpClient): Outcome<String> =
        requestJson("https://music.163.com/api/song/lyric?id=$id&lv=-1&tv=-1", client) { json ->
            json.optJSONObject("lrc")?.optString("lyric").orEmpty()
        }

    // ---------------------------------------------------------------- QQ

    private fun searchQq(keyword: String, client: OkHttpClient): Outcome<List<LyricCandidate>> =
        requestJson(
            "https://c.y.qq.com/splcloud/fcgi-bin/smartbox_new.fcg?key=$keyword&format=json",
            client, referer = "https://y.qq.com/",
        ) { json ->
            val songs = json.optJSONObject("data")?.optJSONObject("song")?.optJSONArray("itemlist")
                ?: return@requestJson emptyList()
            (0 until songs.length()).mapNotNull { index ->
                val song = songs.optJSONObject(index) ?: return@mapNotNull null
                LyricCandidate(
                    source = QQ,
                    sourceLabel = "QQ 音乐",
                    remoteId = song.optString("mid"),
                    title = song.optString("name"),
                    artist = song.optString("singer"),
                    durationMs = 0L,
                )
            }
        }

    private fun fetchQqLyrics(mid: String, client: OkHttpClient): Outcome<String> =
        requestJson(
            "https://i.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid=$mid&g_tk=5381&format=json" +
                "&inCharset=utf8&outCharset=utf-8&nobase64=1",
            client, referer = "https://y.qq.com/",
        ) { json -> json.optString("lyric").orEmpty() }

    // ------------------------------------------------------------- 酷狗

    private fun searchKugou(keyword: String, client: OkHttpClient): Outcome<List<LyricCandidate>> =
        requestJson(
            "https://songsearch.kugou.com/song_search_v2?keyword=$keyword&page=1&pagesize=10&platform=WebFilter",
            client,
        ) { json ->
            val lists = json.optJSONObject("data")?.optJSONArray("lists") ?: return@requestJson emptyList()
            (0 until lists.length()).mapNotNull { index ->
                val song = lists.optJSONObject(index) ?: return@mapNotNull null
                LyricCandidate(
                    source = KUGOU,
                    sourceLabel = "酷狗",
                    remoteId = song.optString("FileHash"),
                    title = song.optString("SongName"),
                    artist = song.optString("SingerName"),
                    durationMs = song.optLong("Duration", 0L) * 1000L,
                )
            }
        }

    /**
     * 酷狗要两步：先用 hash 换 accesskey，再下载歌词。
     * hash 与 accesskey 用 `#` 连接塞在 remoteId 里，避免再加一层协议。
     */
    private fun fetchKugouLyrics(remoteId: String, client: OkHttpClient): Outcome<String> {
        val hash = remoteId.substringBefore("#")
        return requestJson(
            "https://krcs.kugou.com/search?keyword=%20-%20&ver=1&hash=$hash&client=mobi&man=yes",
            client,
        ) { json ->
            val candidates = json.optJSONObject("data")?.optJSONArray("candidates")
            val first = candidates?.optJSONObject(0)
            if (first == null) "" else "${first.optString("id")}#${first.optString("accesskey")}"
        }.let { outcome ->
            when (outcome) {
                is Outcome.Failure -> outcome
                is Outcome.Success -> {
                    val pair = outcome.value
                    if (pair.isBlank() || !pair.contains("#")) {
                        Outcome.Failure(AppError.Network("酷狗没有这条歌词"))
                    } else {
                        val (id, accesskey) = pair.split("#", limit = 2)
                        requestJson(
                            "https://lyrics.kugou.com/download?charset=utf8&accesskey=$accesskey" +
                                "&id=$id&client=mobi&fmt=lrc&ver=1",
                            client,
                        ) { json -> json.optString("content").orEmpty() }
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------ 公共

    /**
     * 发一次 GET 并解析 JSON。
     *
     * 三个源的响应都被套在 JSON 里，失败形态也不统一，所以统一在这里收口：
     * 非 2xxx 或解析失败都转成 [Outcome.Failure]，让上层按「没有歌词」处理。
     */
    private fun <T> requestJson(
        url: String,
        client: OkHttpClient,
        referer: String = "https://music.163.com/",
        parse: (JSONObject) -> T,
    ): Outcome<T> = try {
        val request = Request.Builder()
            .url(url)
            .header("Referer", referer)
            .header("User-Agent", MusicHttpUserAgent)
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Outcome.Failure(AppError.Network("歌词服务返回 ${response.code}"))
            } else {
                val body = response.body?.string().orEmpty()
                // QQ 返回的是 JSONP-ish 文本，偶尔带前缀，这里只取第一个 `{` 之后的部分。
                val jsonText = body.substring(maxOf(0, body.indexOf('{')))
                Outcome.Success(parse(JSONObject(jsonText)))
            }
        }
    } catch (io: IOException) {
        Outcome.Failure(AppError.Network(io.message ?: "歌词请求失败"))
    } catch (parse: org.json.JSONException) {
        Outcome.Failure(AppError.Parsing(parse.message ?: "歌词响应解析失败"))
    }

    private const val MusicHttpUserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Safari/537.36"
}