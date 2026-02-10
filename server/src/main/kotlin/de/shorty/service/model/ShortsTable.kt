package de.shorty.service.model

import org.jetbrains.exposed.v1.core.Table

object ShortsTable: Table("shorts") {
    val id = integer("short_id")
    val url = text("url")

    override val primaryKey: PrimaryKey
        get() = PrimaryKey(id)
}
