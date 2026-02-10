/*
 * Copyright 2023-2024 JetBrains s.r.o and contributors. Use of this source code is governed by the Apache 2.0 license.
 */

package components

import emotion.react.css
import react.FC
import react.Props
import react.dom.html.ReactHTML.button
import react.dom.html.ReactHTML.div
import react.dom.html.ReactHTML.input
import web.cssom.*
import web.html.HTMLInputElement
import web.html.InputType
import web.html.text

external interface ShortLinkFormProps : Props {
    var urlInput: String
    var isLoading: Boolean
    var onUrlChange: (String) -> Unit
    var onSubmit: () -> Unit
}

val ShortLinkForm = FC<ShortLinkFormProps> { props ->
    div {
        css {
            display = Display.flex
            flexDirection = FlexDirection.column
            gap = 16.px
        }

        input {
            type = InputType.text
            value = props.urlInput
            placeholder = "Enter your long URL here..."
            disabled = props.isLoading

            css {
                padding = 16.px
                fontSize = 16.px
                border = Border(1.px, LineStyle.solid, Color("#D1D5DB"))
                borderRadius = 8.px
                outline = None.none

                hover {
                    borderColor = Color("#9CA3AF")
                }

                focus {
                    borderColor = Color("#3B82F6")
                    boxShadow = BoxShadow(0.px, 0.px, 0.px, 3.px, Color("#3B82F61A"))
                }
            }

            onChange = { event ->
                val target = event.target as HTMLInputElement
                props.onUrlChange(target.value)
            }
        }

        button {
            disabled = props.isLoading || props.urlInput.isBlank()

            css {
                padding = 16.px
                fontSize = 16.px
                fontWeight = integer(600)
                backgroundColor = Color("#3B82F6")
                color = NamedColor.white
                border = None.none
                borderRadius = 8.px
                cursor = Cursor.pointer

                if (!props.isLoading && props.urlInput.isNotBlank()) {
                    hover {
                        backgroundColor = Color("#2563EB")
                        boxShadow = BoxShadow(0.px, 4.px, 12.px, Color("#3B82F666"))
                    }
                }

                if (props.isLoading || props.urlInput.isBlank()) {
                    opacity = number(0.6)
                    cursor = Cursor.notAllowed
                }
            }

            onClick = {
                if (!props.isLoading && props.urlInput.isNotBlank()) {
                    props.onSubmit()
                }
            }

            if (props.isLoading) {
                +"Generating..."
            } else {
                +"✨ Shorten URL"
            }
        }
    }
}

