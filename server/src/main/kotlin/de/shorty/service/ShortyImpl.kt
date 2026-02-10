package de.shorty.service

import de.shorty.api.ShortId
import de.shorty.api.ShortyApi
import de.shorty.api.randomShortId
import de.shorty.service.model.ShortsTable
import io.ktor.http.Url
import java.sql.SQLException
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction

class ShortyImpl(
    private val database: Database
): ShortyApi {
    override suspend fun shortenUrl(url: Url): ShortId = transaction{
        retry(
            times = 5
        ){
            val shortId = randomShortId()
            ShortsTable.insert {
                it[id] = shortId
                it[ShortsTable.url] = url.toString()
            }
            shortId
        }

    }

    override suspend fun resolveShortId(shortId: ShortId): Url? = transaction{
        ShortsTable.select(
            ShortsTable.url
        ).where {
            ShortsTable.id eq shortId
        }.map {
            Url(it[ShortsTable.url])
        }.firstOrNull()
    }

    override suspend fun getAllShortIds(
        startIndex: Long,
        count: Int
    ): List<Pair<ShortId, Url>> = transaction{
        ShortsTable.select(
            ShortsTable.id,
            ShortsTable.url
        ).offset(
            start = startIndex,
        ).limit(
            count = count,
        ).map {
            Pair(
                it[ShortsTable.id],
                Url(it[ShortsTable.url])
            )
        }

    }

    override suspend fun deleteShortId(shortId: ShortId): Boolean =
        transaction {
            ShortsTable.deleteWhere {
                ShortsTable.id eq shortId
            } > 0
        }

    private suspend fun <T>transaction(callback: suspend JdbcTransaction.() -> T):T {
        return suspendTransaction(
            db = database,
            statement = callback
        )
    }

    private suspend fun <T> retry(
        times: Int,
        callback: suspend () -> T
    ):T {
        for (i in 1..times) {
            try {
                return callback()
            } catch (e: SQLException) {
                if (i == times) {
                    throw e
                }
                // Exponential backoff
                val delayTime = 100L * (1 shl (i - 1))
                kotlinx.coroutines.delay(delayTime)
            }
        }
        error("Unreachable code")
    }
}
