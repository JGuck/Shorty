/*
 * Copyright 2023-2024 JetBrains s.r.o and contributors. Use of this source code is governed by the Apache 2.0 license.
 */

package components

import emotion.react.css
import react.FC
import react.Props
import react.dom.html.ReactHTML.img
import web.cssom.ObjectFit
import web.cssom.px

val Logo = FC<Props> {
    img {
        src = "shorty_logo.png"
        alt = "Shorty Logo"

        css {
            width = 480.px
            height = 180.px
            objectFit = ObjectFit.contain
            marginBottom = 40.px
        }
    }
}

