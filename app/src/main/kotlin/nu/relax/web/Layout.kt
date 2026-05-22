package nu.relax.web

import kotlinx.html.BODY
import kotlinx.html.HTML
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.h1
import kotlinx.html.head
import kotlinx.html.lang
import kotlinx.html.link
import kotlinx.html.main
import kotlinx.html.meta
import kotlinx.html.p
import kotlinx.html.style
import kotlinx.html.title
import kotlinx.html.unsafe

private const val CSS = """
:root { color-scheme: dark; }
* { box-sizing: border-box; }
html, body { margin: 0; padding: 0; height: 100%; font-family: -apple-system, BlinkMacSystemFont, 'Inter', 'Segoe UI', sans-serif; }

body.landing {
    background: radial-gradient(ellipse at top, #1f2937 0%, #0b0d11 60%, #000 100%);
    color: #e5e7eb;
    display: flex; align-items: center; justify-content: center;
}
.landing main { max-width: 38rem; padding: 2rem; text-align: center; }
.landing h1 { font-size: clamp(2.5rem, 6vw, 4.5rem); font-weight: 200; letter-spacing: -0.04em; margin: 0 0 2rem; }
.landing form { display: flex; flex-direction: column; gap: 1rem; }
.landing textarea {
    background: rgba(255,255,255,0.06); border: 1px solid rgba(255,255,255,0.1); color: #fff;
    border-radius: 12px; padding: 1rem; font-size: 1.1rem; min-height: 7rem; resize: vertical;
    font-family: inherit;
}
.landing textarea:focus { outline: none; border-color: rgba(255,255,255,0.3); background: rgba(255,255,255,0.09); }
.landing button {
    background: #fff; color: #000; border: 0; border-radius: 12px;
    padding: 0.9rem 1.5rem; font-size: 1rem; cursor: pointer; font-weight: 500;
    transition: transform 120ms ease, opacity 120ms ease;
}
.landing button:hover { transform: translateY(-1px); }
.landing .hint { font-size: 0.85rem; color: #6b7280; margin-top: 1.5rem; }

body.immersive { background: #000; overflow: hidden; }
.kenburns {
    position: fixed; inset: 0;
    background-size: cover; background-position: center; background-repeat: no-repeat;
    animation: kenburns 80s ease-in-out infinite alternate;
    will-change: transform;
}
@keyframes kenburns {
    0%   { transform: scale(1.00) translate(0%, 0%); }
    100% { transform: scale(1.18) translate(-2%, 1.5%); }
}
.music {
    position: fixed; bottom: 1rem; right: 1rem;
    width: 320px; height: 180px; border: 0; border-radius: 12px;
    opacity: 0.88; box-shadow: 0 8px 24px rgba(0,0,0,0.5);
}
.caption {
    position: fixed; bottom: 1.25rem; left: 1.25rem; max-width: 24rem;
    color: #fff; text-shadow: 0 2px 8px rgba(0,0,0,0.85);
    font-size: 1.1rem; line-height: 1.4;
}
.caption .credit { display: block; margin-top: 0.4rem; font-size: 0.75rem; opacity: 0.7; }
.caption .credit a { color: inherit; text-decoration: underline; }
.again {
    position: fixed; top: 1rem; right: 1rem;
    color: #fff; text-decoration: none; opacity: 0.55;
    background: rgba(0,0,0,0.35); padding: 0.4rem 0.8rem; border-radius: 8px;
    font-size: 0.85rem; text-shadow: 0 1px 4px rgba(0,0,0,0.6);
    transition: opacity 120ms ease;
}
.again:hover { opacity: 1; }

@media (max-width: 640px) {
    .music { width: 220px; height: 124px; }
    .caption { font-size: 0.95rem; max-width: calc(100vw - 250px); }
}
"""

fun HTML.page(
    pageTitle: String,
    bodyClass: String,
    block: BODY.() -> Unit,
) {
    lang = "sv"
    head {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        title(pageTitle)
        link(rel = "icon", href = "data:,")
        style { unsafe { +CSS } }
    }
    body(classes = bodyClass) {
        block()
    }
}

fun HTML.errorPage(message: String?) =
    page("relax.nu — fel", "landing") {
        main {
            h1 { +"oj." }
            p { +(message ?: "Något gick fel. Försök igen.") }
            a(href = "/", classes = "again") { +"tillbaka" }
        }
    }
