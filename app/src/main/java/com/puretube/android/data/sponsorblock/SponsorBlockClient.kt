package com.puretube.android.data.sponsorblock

import com.puretube.android.data.model.SponsorCategory
import com.puretube.android.data.model.SponsorSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class SponsorBlockClient(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()
) {
    private val cache = ConcurrentHashMap<String, List<SponsorSegment>>()

    suspend fun getSkipSegments(
        videoId: String,
        categories: Set<SponsorCategory>
    ): List<SponsorSegment> = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || categories.isEmpty()) return@withContext emptyList()

        val allCached = cache[videoId]
        if (allCached != null) {
            return@withContext allCached.filter { it.category in categories }
        }

        runCatching {
            val allCategoriesJson = JSONArray(SponsorCategory.entries.map { it.apiKey }).toString()
            val url = "https://sponsor.ajay.app/api/skipSegments".toHttpUrl()
                .newBuilder()
                .addQueryParameter("videoID", videoId)
                .addQueryParameter("categories", allCategoriesJson)
                .build()

            val request = Request.Builder()
                .url(url)
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    if (response.code == 404) {
                        cache[videoId] = emptyList()
                    }
                    return@withContext emptyList()
                }
                val body = response.body?.string().orEmpty()
                val parsed = parseSegmentsJson(body)
                cache[videoId] = parsed
                parsed.filter { it.category in categories }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        fun parseSegmentsJson(json: String): List<SponsorSegment> {
            if (json.isBlank()) return emptyList()
            val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
            val result = mutableListOf<SponsorSegment>()

            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val categoryKey = obj.optString("category", "")
                val category = SponsorCategory.fromApiKey(categoryKey) ?: continue
                val segmentArr = obj.optJSONArray("segment") ?: continue
                if (segmentArr.length() < 2) continue

                val startSec = segmentArr.optDouble(0, -1.0)
                val endSec = segmentArr.optDouble(1, -1.0)
                if (startSec < 0.0 || endSec <= startSec) continue

                val uuid = obj.optString("UUID", "$categoryKey-$i")
                result.add(
                    SponsorSegment(
                        uuid = uuid,
                        startMs = (startSec * 1000.0).toLong(),
                        endMs = (endSec * 1000.0).toLong(),
                        category = category
                    )
                )
            }
            return result.sortedBy { it.startMs }
        }

        fun findActiveSegment(
            positionMs: Long,
            segments: List<SponsorSegment>,
            enabledCategories: Set<SponsorCategory>,
            alreadySkippedUuids: Set<String>
        ): SponsorSegment? {
            return segments.firstOrNull { segment ->
                segment.category in enabledCategories &&
                    segment.uuid !in alreadySkippedUuids &&
                    positionMs >= segment.startMs &&
                    positionMs < (segment.endMs - 300L)
            }
        }
    }
}
