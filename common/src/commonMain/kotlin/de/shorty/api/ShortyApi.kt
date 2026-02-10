package de.shorty.api

import io.ktor.http.Url
import kotlinx.rpc.annotations.Rpc

@Rpc
interface ShortyApi {
    suspend fun shortenUrl(url: Url): ShortId

    suspend fun resolveShortId(shortId: ShortId): Url?

    suspend fun getAllShortIds(
        startIndex: Long = 0,
        count: Int = 100
    ): List<Pair<ShortId, Url>>

    suspend fun deleteShortId(shortId: ShortId): Boolean
}