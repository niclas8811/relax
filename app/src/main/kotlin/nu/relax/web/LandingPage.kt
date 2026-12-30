package nu.relax.web

import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.HTML
import kotlinx.html.button
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.id
import kotlinx.html.label
import kotlinx.html.main
import kotlinx.html.p
import kotlinx.html.script
import kotlinx.html.span
import kotlinx.html.strong
import kotlinx.html.textArea
import kotlinx.html.unsafe

fun HTML.landingPage() =
    page("Captain's Rest · Captain's Cave", "landing") {
        main {
            p(classes = "brand") { +"Captain's Cave" }
            h1 { +"släpp ankaret." }
            p(classes = "tagline") {
                +(
                    "En tyst vik, månljus och lugn sjö. Beskriv en plats — " +
                        "vi seglar dig dit med stilla bild, video och instrumental musik."
                )
            }
            form(action = "/relax", method = FormMethod.post) {
                id = "relax-form"
                label(classes = "visually-hidden") {
                    htmlFor = "relax-prompt"
                    +"Beskriv en miljö du vill befinna dig i"
                }
                textArea {
                    id = "relax-prompt"
                    name = "prompt"
                    attributes["placeholder"] =
                        "Beskriv en miljö du vill befinna dig i… " +
                        "(Enter för att kasta loss, Shift+Enter för ny rad)"
                    attributes["required"] = "required"
                    attributes["autofocus"] = "autofocus"
                    attributes["rows"] = "3"
                }
                div(classes = "actions") {
                    button(type = ButtonType.submit) {
                        id = "relax-submit"
                        span(classes = "label") { +"sätt segel" }
                        span(classes = "spinner") {}
                    }
                    button(type = ButtonType.button, classes = "secondary") {
                        id = "relax-surprise"
                        +"okänd kurs"
                    }
                }
            }
            p(classes = "hint") {
                strong { +"Tips: " }
                +(
                    "bioluminiscent vik · lugn karibisk lagun · regnskog vid gryning · " +
                        "månljus över öppet hav · snorkling bland korall"
                )
            }
            div(classes = "loading-overlay") {
                id = "loading-overlay"
                div(classes = "loading-card") {
                    div(classes = "spinner spinner-large") {}
                    p { +"letar upp en vik åt dig…" }
                }
            }
            script {
                unsafe {
                    +"""
                    (function () {
                        var form = document.getElementById('relax-form');
                        if (!form) return;
                        var ta = form.querySelector('textarea');
                        var btn = document.getElementById('relax-submit');
                        var surprise = document.getElementById('relax-surprise');
                        var overlay = document.getElementById('loading-overlay');
                        function showLoading() {
                            if (btn) btn.classList.add('loading');
                            if (overlay) overlay.classList.add('visible');
                            if (ta) ta.setAttribute('readonly', 'readonly');
                        }
                        if (ta) {
                            ta.addEventListener('keydown', function (e) {
                                if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
                                    e.preventDefault();
                                    if (ta.value.trim().length > 0) form.requestSubmit();
                                }
                            });
                        }
                        if (surprise) {
                            surprise.addEventListener('click', function () {
                                if (ta) ta.removeAttribute('required');
                                var hidden = document.createElement('input');
                                hidden.type = 'hidden';
                                hidden.name = 'surprise';
                                hidden.value = '1';
                                form.appendChild(hidden);
                                form.requestSubmit();
                            });
                        }
                        form.addEventListener('submit', function () {
                            showLoading();
                        });
                        window.addEventListener('pageshow', function (e) {
                            if (e.persisted) {
                                if (btn) btn.classList.remove('loading');
                                if (overlay) overlay.classList.remove('visible');
                                if (ta) {
                                    ta.removeAttribute('readonly');
                                    ta.setAttribute('required', 'required');
                                }
                                var hidden = form.querySelector('input[name="surprise"]');
                                if (hidden) hidden.remove();
                            }
                        });
                    })();
                    """
                }
            }
        }
    }
