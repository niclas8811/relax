package nu.relax.web

import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.HTML
import kotlinx.html.button
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.main
import kotlinx.html.p
import kotlinx.html.textArea

fun HTML.landingPage() =
    page("relax.nu", "landing") {
        main {
            h1 { +"slappna av." }
            form(action = "/relax", method = FormMethod.post) {
                textArea {
                    name = "prompt"
                    attributes["placeholder"] = "Beskriv en miljö du vill befinna dig i…"
                    attributes["required"] = "required"
                    attributes["autofocus"] = "autofocus"
                    attributes["rows"] = "3"
                }
                button(type = ButtonType.submit) { +"ta mig dit" }
            }
            p(classes = "hint") {
                +"Tips: Sarek med vatten och stora vidder · snorkling på Maldiverna · regnskog vid gryning"
            }
        }
    }
