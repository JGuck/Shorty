package de.shorty.service

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import de.shorty.service.model.ShortsTable
import de.shorty.service.model.createInMemorySqliteDatabase
import io.ktor.http.Url
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction
import kotlin.test.*

class ShortyImplTest {
    private lateinit var database: Database
    private lateinit var shortyImpl: ShortyImpl

    @BeforeTest
    fun setUp() {
        runBlocking {
            database = createInMemorySqliteDatabase()
            shortyImpl = ShortyImpl(database)
        }
    }

    @AfterTest
    fun tearDown() {
        runBlocking {
            // Drop schema
            suspendTransaction(database) {
                SchemaUtils.drop(ShortsTable)
            }
        }
    }

    @Test
    fun shortenUrlShouldCreateNewShortId() {
        runBlocking {
            val url = Url("https://example.com")

            val shortId = shortyImpl.shortenUrl(url)

            assertNotNull(shortId)
        }
    }

    @Test
    fun shortenUrlShouldStoreUrlInDatabase() {
        runBlocking {
            val url = Url("https://example.com/test")

            val shortId = shortyImpl.shortenUrl(url)

            val resolvedUrl = shortyImpl.resolveShortId(shortId)
            assertEquals(url, resolvedUrl)
        }
    }

    @Test
    fun shortenUrlShouldHandleMultipleUrls() {
        runBlocking {
            val url1 = Url("https://example.com/1")
            val url2 = Url("https://example.com/2")

            val shortId1 = shortyImpl.shortenUrl(url1)
            val shortId2 = shortyImpl.shortenUrl(url2)

            assertNotEquals(shortId1, shortId2)
            assertEquals(url1, shortyImpl.resolveShortId(shortId1))
            assertEquals(url2, shortyImpl.resolveShortId(shortId2))
        }
    }

    @Test
    fun resolveShortIdShouldReturnNullForNonExistentId() {
        runBlocking {
            val nonExistentId = 999999

            val result = shortyImpl.resolveShortId(nonExistentId)

            assertNull(result)
        }
    }

    @Test
    fun resolveShortIdShouldReturnCorrectUrl() {
        runBlocking {
            val url = Url("https://github.com/test")
            val shortId = shortyImpl.shortenUrl(url)

            val resolvedUrl = shortyImpl.resolveShortId(shortId)

            assertEquals(url, resolvedUrl)
        }
    }

    @Test
    fun getAllShortIdsShouldReturnEmptyListWhenDatabaseIsEmpty() {
        runBlocking {
            val result = shortyImpl.getAllShortIds(startIndex = 0, count = 10)

            assertEquals(0, result.size)
        }
    }

    @Test
    fun getAllShortIdsShouldReturnAllStoredShortIds() {
        runBlocking {
            val url1 = Url("https://example.com/1")
            val url2 = Url("https://example.com/2")
            val url3 = Url("https://example.com/3")

            val shortId1 = shortyImpl.shortenUrl(url1)
            val shortId2 = shortyImpl.shortenUrl(url2)
            val shortId3 = shortyImpl.shortenUrl(url3)

            val result = shortyImpl.getAllShortIds(startIndex = 0, count = 10)

            assertEquals(3, result.size)
            assertTrue(result.contains(Pair(shortId1, url1)))
            assertTrue(result.contains(Pair(shortId2, url2)))
            assertTrue(result.contains(Pair(shortId3, url3)))
        }
    }

    @Test
    fun getAllShortIdsShouldRespectStartIndexAndCount() {
        runBlocking {
            val urls = (1..5).map { Url("https://example.com/$it") }
            urls.forEach { shortyImpl.shortenUrl(it) }

            val result = shortyImpl.getAllShortIds(startIndex = 2, count = 2)

            assertEquals(2, result.size)
        }
    }

    @Test
    fun getAllShortIdsShouldHandleCountLargerThanAvailable() {
        runBlocking {
            val url = Url("https://example.com")
            shortyImpl.shortenUrl(url)

            val result = shortyImpl.getAllShortIds(startIndex = 0, count = 100)

            assertEquals(1, result.size)
        }
    }

    @Test
    fun deleteShortIdShouldReturnTrueWhenDeleted() {
        runBlocking {
            val url = Url("https://example.com/delete")
            val shortId = shortyImpl.shortenUrl(url)

            val result = shortyImpl.deleteShortId(shortId)

            assertTrue(result)
        }
    }

    @Test
    fun deleteShortIdShouldRemoveShortIdFromDatabase() {
        runBlocking {
            val url = Url("https://example.com/remove")
            val shortId = shortyImpl.shortenUrl(url)

            shortyImpl.deleteShortId(shortId)

            val resolvedUrl = shortyImpl.resolveShortId(shortId)
            assertNull(resolvedUrl)
        }
    }

    @Test
    fun deleteShortIdShouldReturnFalseForNonExistentId() {
        runBlocking {
            val nonExistentId = 888888

            val result = shortyImpl.deleteShortId(nonExistentId)

            assertFalse(result)
        }
    }

    @Test
    fun deleteShortIdShouldNotAffectOtherEntries() {
        runBlocking {
            val url1 = Url("https://example.com/1")
            val url2 = Url("https://example.com/2")
            val shortId1 = shortyImpl.shortenUrl(url1)
            val shortId2 = shortyImpl.shortenUrl(url2)

            shortyImpl.deleteShortId(shortId1)

            assertNull(shortyImpl.resolveShortId(shortId1))
            assertEquals(url2, shortyImpl.resolveShortId(shortId2))
        }
    }

    @Test
    fun shortenUrlShouldHandleUrlsWithSpecialCharacters() {
        runBlocking {
            val url = Url("https://example.com/path?query=test&param=value#fragment")

            val shortId = shortyImpl.shortenUrl(url)
            val resolvedUrl = shortyImpl.resolveShortId(shortId)

            assertEquals(url, resolvedUrl)
        }
    }

    @Test
    fun shortenUrlShouldHandleLongUrls() {
        runBlocking {
            val longPath = "a".repeat(1000)
            val url = Url("https://example.com/$longPath")

            val shortId = shortyImpl.shortenUrl(url)
            val resolvedUrl = shortyImpl.resolveShortId(shortId)

            assertEquals(url, resolvedUrl)
        }
    }

    @Test
    fun getAllShortIdsShouldReturnEmptyListWithHighStartIndex() {
        runBlocking {
            val url = Url("https://example.com")
            shortyImpl.shortenUrl(url)

            val result = shortyImpl.getAllShortIds(startIndex = 100, count = 10)

            assertEquals(0, result.size)
        }
    }
}
