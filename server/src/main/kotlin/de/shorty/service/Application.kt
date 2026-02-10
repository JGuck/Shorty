package de.shorty.service

import de.shorty.api.ShortyApi
import de.shorty.api.decodeShortIdFromBase64
import de.shorty.service.model.createInMemorySqliteDatabase
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.cio.*
import io.ktor.server.engine.embeddedServer
import io.ktor.server.http.content.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.response.respond
import io.ktor.server.response.respondRedirect
import io.ktor.server.routing.*
import kotlinx.rpc.krpc.ktor.server.Krpc
import kotlinx.rpc.krpc.ktor.server.rpc
import kotlinx.rpc.krpc.serialization.json.json

suspend fun main(args: Array<String>){
    embeddedServer(
        CIO,
        8080,
    ){
        install(Krpc)

        installCORS()

        val shortyImpl = ShortyImpl(createInMemorySqliteDatabase())
        routing {
            rpc("/api") {
                rpcConfig {
                    serialization {
                        json()
                    }
                }

                registerService<ShortyApi> {
                    shortyImpl
                }
            }

            staticResources("/", "/static") {
                default("index.html")
            }
            get("/s/{shortId}") {
                val shortIdString =
                    call.parameters["shortId"]
                        ?: return@get call.respond(
                            HttpStatusCode.BadRequest,
                            "Missing shortId"
                        )
                val shortId = decodeShortIdFromBase64(shortIdString)
                val targetUrl = shortyImpl.resolveShortId(shortId) ?: return@get call.respond(
                    HttpStatusCode.NotFound,
                    "Short link not found"
                )
                call.respondRedirect(targetUrl, permanent = true)
            }
        }
    }.start(wait = true)
}

fun Application.installCORS() {
    install(CORS) {
        allowMethod(HttpMethod.Options)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Patch)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.AccessControlAllowOrigin)
        allowHeader(HttpHeaders.Upgrade)
        allowNonSimpleContentTypes = true
        allowCredentials = true
        allowSameOrigin = true

        // webpack-dev-server and local development
        val allowedHosts = listOf("localhost:3000", "localhost:8080", "127.0.0.1:8080")
        allowedHosts.forEach { host ->
            allowHost(host, listOf("http", "https", "ws", "wss"))
        }
    }
}
