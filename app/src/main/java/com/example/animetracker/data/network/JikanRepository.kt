package com.example.animetracker.data.network

import kotlinx.coroutines.delay
import retrofit2.HttpException

/** Thrown after retries are exhausted on a 429 from Jikan, so callers can show a clear message. */
class JikanRateLimitException : Exception("Rate limited by the anime database")

/** Thrown on a 404 from Jikan, e.g. a saved malId that no longer resolves. */
class JikanNotFoundException : Exception("Anime not found")

/**
 * Wraps calls to the Jikan API and turns network exceptions into a
 * [Result], so the ViewModel doesn't need to know about Retrofit or
 * HTTP exceptions.
 *
 * Jikan (the public, keyless MAL wrapper this app uses) is rate-limited to
 * roughly 3 requests/second and 60/minute. [withRateLimitRetry] backs off
 * and retries a couple of times on a 429 before giving up, so a burst of
 * requests degrades gracefully instead of just failing.
 */
class JikanRepository {

    suspend fun searchAnime(query: String): Result<List<JikanAnimeResult>> {
        return try {
            val response = withRateLimitRetry { JikanApi.service.searchAnime(query = query) }
            Result.success(response.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Re-fetches a single anime by its MAL id, used to refresh a watchlist entry. */
    suspend fun getAnimeDetails(malId: Int): Result<JikanAnimeResult> {
        return try {
            val response = withRateLimitRetry { JikanApi.service.getAnimeById(malId) }
            Result.success(response.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun <T> withRateLimitRetry(
        maxRetries: Int = 2,
        block: suspend () -> T
    ): T {
        var attempt = 0
        while (true) {
            try {
                return block()
            } catch (e: HttpException) {
                when (e.code()) {
                    404 -> throw JikanNotFoundException()
                    429 -> {
                        if (attempt >= maxRetries) throw JikanRateLimitException()
                        delay(600L * (attempt + 1)) // 600ms, then 1200ms
                        attempt++
                    }
                    else -> throw e
                }
            }
        }
    }
}
