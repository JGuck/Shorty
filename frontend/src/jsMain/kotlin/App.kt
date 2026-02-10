/*
 * Copyright 2023-2024 JetBrains s.r.o and contributors. Use of this source code is governed by the Apache 2.0 license.
 */

import components.*
import de.shorty.api.ShortyApi
import de.shorty.api.encodeShortIdToBase64
import emotion.react.css
import io.ktor.http.Url
import kotlinx.browser.window
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.rpc.withService
import react.FC
import react.Props
import react.dom.html.ReactHTML.div
import react.useState
import web.cssom.*

val App = FC<Props> {
    val rpcClient = initRpcClient()
    val service = rpcClient.withService<ShortyApi>()

    ShortyContainer {
        apiService = service
    }
}

external interface ShortyContainerProps : Props {
    var apiService: ShortyApi
}

val ShortyContainer = FC<ShortyContainerProps> { props ->
    val (urlInput, setUrlInput) = useState("")
    val (shortenedUrl, setShortenedUrl) = useState<String?>(null)
    val (isLoading, setIsLoading) = useState(false)
    val (errorMessage, setErrorMessage) = useState<String?>(null)

    val scope = MainScope()

    val handleShortenUrl: () -> Unit = {
        scope.launch {
            try {
                setIsLoading(true)
                setErrorMessage(null)
                setShortenedUrl(null)

                val url = Url(urlInput)
                val shortId = props.apiService.shortenUrl(url)
                val encoded = encodeShortIdToBase64(shortId)
                val host = window.location.origin
                setShortenedUrl("$host/s/$encoded")

                setIsLoading(false)
            } catch (e: Exception) {
                setErrorMessage("Error: ${e.message ?: "Invalid URL or server error"}")
                setIsLoading(false)
            }
        }
    }

    div {
        css {
            display = Display.flex
            flexDirection = FlexDirection.column
            alignItems = AlignItems.center
            justifyContent = JustifyContent.center
            minHeight = 100.vh
            backgroundColor = Color("#F5F7FA")
            fontFamily = string("-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif")
            padding = 20.px
        }

        div {
            css {
                backgroundColor = NamedColor.white
                borderRadius = 16.px
                boxShadow = BoxShadow(0.px, 4.px, 6.px, Color("#00000019"))
                padding = 48.px
                maxWidth = 600.px
                width = 100.pct
                textAlign = TextAlign.center
            }

            Logo {}

            ShortLinkForm {
                this.urlInput = urlInput
                this.isLoading = isLoading
                this.onUrlChange = { newValue -> setUrlInput(newValue) }
                this.onSubmit = handleShortenUrl
            }

            errorMessage?.let { error ->
                ErrorMessage {
                    message = error
                }
            }

            shortenedUrl?.let { url ->
                ShortLinkResult {
                    this.shortenedUrl = url
                }
            }
        }
    }
}

