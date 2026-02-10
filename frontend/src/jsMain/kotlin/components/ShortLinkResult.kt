/*
 * Copyright 2023-2024 JetBrains s.r.o and contributors. Use of this source code is governed by the Apache 2.0 license.
 */

package components

import emotion.react.css
import kotlinx.browser.window
import react.FC
import react.Props
import react.dom.html.ReactHTML.button
import react.dom.html.ReactHTML.div
import react.dom.html.ReactHTML.input
import react.dom.html.ReactHTML.p
import web.cssom.*
import web.html.HTMLInputElement
import web.html.InputType
import web.html.text

external interface ShortLinkResultProps : Props {
    var shortenedUrl: String
}

val ShortLinkResult = FC<ShortLinkResultProps> { props ->
    div {
        css {
            marginTop = 32.px
            padding = 24.px
            backgroundColor = Color("#F0FDF4")
            borderRadius = 8.px
            border = Border(1.px, LineStyle.solid, Color("#86EFAC"))
        }

        p {
            css {
                fontSize = 14.px
                fontWeight = integer(600)
                color = Color("#158030")
                marginTop = 0.px
                marginBottom = 12.px
            }
            +"✓ Your shortened URL:"
        }

        div {
            css {
                display = Display.flex
                gap = 8.px
                alignItems = AlignItems.center
            }

            input {
                type = InputType.text
                value = props.shortenedUrl
                readOnly = true

                css {
                    flex = number(1.0)
                    padding = 12.px
                    fontSize = 14.px
                    backgroundColor = NamedColor.white
                    border = Border(1.px, LineStyle.solid, Color("#D1D5DB"))
                    borderRadius = 6.px
                    color = Color("#3B82F6")
                    fontWeight = integer(500)
                }

                onClick = { event ->
                    val target = event.target as HTMLInputElement
                    target.select()
                }
            }

            button {
                css {
                    padding = Padding(12.px, 20.px)
                    fontSize = 14.px
                    fontWeight = integer(600)
                    backgroundColor = Color("#15803D")
                    color = NamedColor.white
                    border = None.none
                    borderRadius = 6.px
                    cursor = Cursor.pointer

                    hover {
                        backgroundColor = Color("#166534")
                    }
                }

                onClick = {
                    window.navigator.clipboard.writeText(props.shortenedUrl)
                }

                +"Copy"
            }
        }
    }
}

