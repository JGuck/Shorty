package de.shorty.service.model

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.suspendTransaction

suspend fun createInMemorySqliteDatabase(): Database {
     // Create in-memory SQLite database with shared cache mode
    val cfg: HikariConfig =
        HikariConfig().apply {
            jdbcUrl = "jdbc:sqlite:file:testdb?mode=memory&cache=shared"
            maximumPoolSize = 4
        }
    val dataSource = HikariDataSource(cfg)
    val database = Database.connect(dataSource)

    // Create schema
    suspendTransaction(database) {
        SchemaUtils.create(ShortsTable)
    }
    return database
}
