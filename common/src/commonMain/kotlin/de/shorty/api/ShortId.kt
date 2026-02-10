package de.shorty.api

import diglol.encoding.decodeBase64UrlToBytes
import diglol.encoding.encodeBase64Url
import diglol.encoding.encodeBase64UrlToString
import io.ktor.util.decodeBase64Bytes
import io.ktor.util.encodeBase64
import kotlin.random.Random
import kotlin.time.Clock

typealias ShortId = Int

private val random by lazy { Random(Clock.System.now().epochSeconds) }

fun randomShortId(): ShortId {
    return random.nextInt()
}

fun decodeShortIdFromBase64(shortId: String): ShortId {
    val integerBytes = shortId.decodeBase64UrlToBytes()
        ?: throw IllegalArgumentException("Invalid Base64 string")
    return integerBytes.foldIndexed(0) { index, acc, byte ->
        acc or (byte.toInt() and 0xFF shl (8 * (3 - index)))
    }
}

fun encodeShortIdToBase64(shortId: ShortId): String {
    val bytes = ByteArray(4) { index ->
        ((shortId shr (8 * (3 - index))) and 0xFF).toByte()
    }
    return bytes.encodeBase64UrlToString()
}