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
.landing .actions { display: flex; gap: 0.6rem; }
.landing .actions button { flex: 1; }
.landing button {
    background: #fff; color: #000; border: 0; border-radius: 12px;
    padding: 0.9rem 1.5rem; font-size: 1rem; cursor: pointer; font-weight: 500;
    transition: transform 120ms ease, opacity 120ms ease, background 120ms ease;
}
.landing button:hover { transform: translateY(-1px); }
.landing button.secondary {
    background: transparent; color: #e5e7eb;
    border: 1px solid rgba(255,255,255,0.18);
    font-weight: 400;
}
.landing button.secondary:hover { background: rgba(255,255,255,0.06); }
.landing .hint { font-size: 0.85rem; color: #6b7280; margin-top: 1.5rem; }

.landing button { position: relative; }
.landing button .spinner { display: none; }
.landing button.loading { color: transparent; pointer-events: none; opacity: 0.85; }
.landing button.loading .label { visibility: hidden; }
.landing button.loading .spinner {
    display: block;
    position: absolute; top: 50%; left: 50%;
    width: 18px; height: 18px; margin: -9px 0 0 -9px;
    border-radius: 50%;
    border: 2px solid rgba(0,0,0,0.2);
    border-top-color: #000;
    animation: spin 700ms linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }

.loading-overlay {
    position: fixed; inset: 0;
    background: rgba(11, 13, 17, 0.78);
    backdrop-filter: blur(6px);
    -webkit-backdrop-filter: blur(6px);
    display: flex; align-items: center; justify-content: center;
    opacity: 0; pointer-events: none;
    transition: opacity 200ms ease;
    z-index: 10;
}
.loading-overlay.visible { opacity: 1; pointer-events: auto; }
.loading-card {
    text-align: center; color: #e5e7eb;
    display: flex; flex-direction: column; align-items: center; gap: 1.2rem;
}
.loading-card p { margin: 0; font-size: 1rem; opacity: 0.8; letter-spacing: 0.02em; }
.spinner-large {
    width: 42px; height: 42px;
    border-radius: 50%;
    border: 3px solid rgba(255,255,255,0.15);
    border-top-color: rgba(255,255,255,0.85);
    animation: spin 800ms linear infinite;
}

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
.bg-video { position: fixed; inset: 0; background: #000; }
.bg-video .bg {
    position: absolute; inset: 0;
    width: 100%; height: 100%;
    object-fit: cover;
    opacity: 0;
    transition: opacity 1.4s ease;
    will-change: opacity;
}
.bg-video .bg.visible { opacity: 1; }
.music-wrap {
    position: fixed; bottom: 1rem; right: 1rem;
    width: 320px; height: 180px;
    pointer-events: none;
}
.music {
    width: 100%; height: 100%; border: 0; border-radius: 12px;
    opacity: 0.88; box-shadow: 0 8px 24px rgba(0,0,0,0.5);
    transition: opacity 250ms ease;
    pointer-events: auto;
}
.music-toggle {
    position: absolute; top: -10px; right: -10px; z-index: 2;
    width: 28px; height: 28px; border-radius: 50%;
    background: rgba(0,0,0,0.65); color: #fff;
    border: 1px solid rgba(255,255,255,0.18);
    font-size: 0.9rem; line-height: 1; cursor: pointer;
    display: flex; align-items: center; justify-content: center;
    opacity: 0.55; transition: opacity 120ms ease, transform 120ms ease;
    padding: 0; pointer-events: auto;
}
.music-toggle:hover { opacity: 1; transform: scale(1.05); }
.music-wrap.music-hidden .music { opacity: 0; pointer-events: none; }
.caption {
    position: fixed; bottom: 1.25rem; left: 1.25rem; max-width: 24rem;
    color: #fff; text-shadow: 0 2px 8px rgba(0,0,0,0.85);
    font-size: 1.1rem; line-height: 1.4;
}
.caption .inspiration { display: block; font-size: 0.8rem; opacity: 0.55; margin-bottom: 0.35rem; font-style: italic; }
.caption .poetic { display: block; }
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
