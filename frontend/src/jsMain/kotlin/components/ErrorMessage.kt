/*
 * Copyright 2023-2024 JetBrains s.r.o and contributors. Use of this source code is governed by the Apache 2.0 license.
 */

package components

import emotion.react.css
import react.FC
import react.Props
import react.dom.html.ReactHTML.div
import web.cssom.*

external interface ErrorMessageProps : Props {
    var message: String
}

val ErrorMessage = FC<ErrorMessageProps> { props ->
    div {
        css {
            marginTop = 24.px
            padding = 16.px
            backgroundColor = Color("#FEF2F2")
            color = Color("#B91C1C")
            borderRadius = 8.px
            fontSize = 14.px
            border = Border(1.px, LineStyle.solid, Color("#FCA5A5"))
        }
        +props.message
    }
}

