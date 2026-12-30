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
:root {
    color-scheme: dark;
    --abyss: #060d18;
    --cove: #0c1a2c;
    --reef: #0f766e;
    --biolume: #2dd4bf;
    --biolume-soft: rgba(45, 212, 191, 0.35);
    --parchment: #e9e2d4;
    --fog: #8b9cb0;
    --lantern: #d4a574;
    --lantern-soft: #e8c76a;
    --mist: rgba(12, 26, 44, 0.72);
}
* { box-sizing: border-box; }
html, body {
    margin: 0; padding: 0; height: 100%;
    font-family: 'Source Sans 3', system-ui, -apple-system, 'Segoe UI', sans-serif;
}

body.landing {
    background:
        radial-gradient(ellipse at 70% 20%, rgba(45, 212, 191, 0.12), transparent 50%),
        radial-gradient(ellipse at 20% 80%, rgba(212, 165, 116, 0.08), transparent 45%),
        radial-gradient(ellipse at top, var(--cove) 0%, var(--abyss) 55%, #000 100%);
    color: var(--parchment);
    display: flex; align-items: center; justify-content: center;
    min-height: 100%;
}
.landing main { max-width: 38rem; padding: 2rem 1.5rem; text-align: center; }
.landing .brand {
    font-family: Cinzel, Georgia, serif;
    font-size: 0.7rem; font-weight: 600;
    letter-spacing: 0.28em; text-transform: uppercase;
    color: var(--lantern-soft); opacity: 0.9;
    margin: 0 0 0.75rem;
}
.landing h1 {
    font-family: Cinzel, Georgia, serif;
    font-size: clamp(2.2rem, 6vw, 3.6rem);
    font-weight: 600; letter-spacing: 0.04em;
    margin: 0 0 0.5rem; color: var(--parchment);
    text-shadow: 0 2px 24px rgba(0, 0, 0, 0.45);
}
.landing .tagline {
    margin: 0 0 1.75rem;
    font-size: 1.05rem; line-height: 1.45;
    color: var(--fog);
}
.landing form { display: flex; flex-direction: column; gap: 1rem; }
.visually-hidden {
    position: absolute; width: 1px; height: 1px;
    padding: 0; margin: -1px; overflow: hidden;
    clip-path: inset(50%); white-space: nowrap; border: 0;
}
.landing textarea {
    background: rgba(6, 13, 24, 0.55);
    border: 1px solid rgba(45, 212, 191, 0.22);
    color: var(--parchment);
    border-radius: 12px; padding: 1rem; font-size: 1.05rem;
    min-height: 7rem; resize: vertical; font-family: inherit;
    box-shadow: inset 0 0 0 1px rgba(0, 0, 0, 0.2);
}
.landing textarea::placeholder { color: rgba(139, 156, 176, 0.75); }
.landing textarea:focus {
    outline: none;
    border-color: rgba(45, 212, 191, 0.55);
    background: rgba(12, 26, 44, 0.75);
    box-shadow: 0 0 0 3px var(--biolume-soft);
}
.landing .actions { display: flex; gap: 0.6rem; flex-wrap: wrap; }
.landing .actions button { flex: 1; min-width: 8rem; }
.landing button {
    background: linear-gradient(180deg, #14b8a6 0%, #0f766e 100%);
    color: #fff; border: 1px solid rgba(45, 212, 191, 0.35);
    border-radius: 12px;
    padding: 0.9rem 1.5rem; font-size: 1rem; cursor: pointer; font-weight: 600;
    font-family: inherit;
    box-shadow: 0 0 20px rgba(45, 212, 191, 0.25);
    transition: transform 120ms ease, opacity 120ms ease, filter 120ms ease;
}
.landing button:hover { transform: translateY(-1px); filter: brightness(1.06); }
.landing button.secondary {
    background: transparent; color: var(--parchment);
    border: 1px solid rgba(233, 226, 212, 0.22);
    font-weight: 500;
    box-shadow: none;
}
.landing button.secondary:hover {
    background: rgba(233, 226, 212, 0.06);
    border-color: rgba(212, 165, 116, 0.45);
    filter: none;
}
.landing .hint {
    font-size: 0.85rem; color: var(--fog);
    margin-top: 1.5rem; line-height: 1.45;
}
.landing .hint strong {
    color: var(--lantern); font-weight: 600;
}

.landing button { position: relative; }
.landing button .spinner { display: none; }
.landing button.loading { color: transparent; pointer-events: none; opacity: 0.85; }
.landing button.loading .label { visibility: hidden; }
.landing button.loading .spinner {
    display: block;
    position: absolute; top: 50%; left: 50%;
    width: 18px; height: 18px; margin: -9px 0 0 -9px;
    border-radius: 50%;
    border: 2px solid rgba(255, 255, 255, 0.25);
    border-top-color: #fff;
    animation: spin 700ms linear infinite;
}
@keyframes spin { to { transform: rotate(360deg); } }

.loading-overlay {
    position: fixed; inset: 0;
    background: rgba(6, 13, 24, 0.82);
    backdrop-filter: blur(6px);
    -webkit-backdrop-filter: blur(6px);
    display: flex; align-items: center; justify-content: center;
    opacity: 0; pointer-events: none;
    transition: opacity 200ms ease;
    z-index: 10;
}
.loading-overlay.visible { opacity: 1; pointer-events: auto; }
.loading-card {
    text-align: center; color: var(--parchment);
    display: flex; flex-direction: column; align-items: center; gap: 1.2rem;
}
.loading-card p {
    margin: 0; font-size: 1rem; opacity: 0.85;
    letter-spacing: 0.04em;
    font-family: Cinzel, Georgia, serif;
}
.spinner-large {
    width: 42px; height: 42px;
    border-radius: 50%;
    border: 3px solid rgba(45, 212, 191, 0.2);
    border-top-color: var(--biolume);
    animation: spin 800ms linear infinite;
    box-shadow: 0 0 18px rgba(45, 212, 191, 0.25);
}

body.immersive { background: #000; overflow: hidden; }
.bg-neutral {
    position: fixed; inset: 0;
    background:
        radial-gradient(ellipse at 70% 20%, rgba(45, 212, 191, 0.12), transparent 50%),
        radial-gradient(ellipse at 20% 80%, rgba(212, 165, 116, 0.08), transparent 45%),
        radial-gradient(ellipse at top, var(--cove) 0%, var(--abyss) 55%, #000 100%);
}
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
    border: 1px solid rgba(45, 212, 191, 0.2);
}
.music-toggle {
    position: absolute; top: -10px; right: -10px; z-index: 2;
    width: 28px; height: 28px; border-radius: 50%;
    background: rgba(6, 13, 24, 0.8); color: var(--biolume);
    border: 1px solid rgba(45, 212, 191, 0.35);
    font-size: 0.9rem; line-height: 1; cursor: pointer;
    display: flex; align-items: center; justify-content: center;
    opacity: 0.7; transition: opacity 120ms ease, transform 120ms ease;
    padding: 0; pointer-events: auto;
}
.music-toggle:hover { opacity: 1; transform: scale(1.05); }
.music-wrap.music-hidden .music { opacity: 0; pointer-events: none; }
.caption {
    position: fixed; bottom: 1.25rem; left: 1.25rem; max-width: 24rem;
    color: var(--parchment); text-shadow: 0 2px 10px rgba(0,0,0,0.9);
    font-size: 1.1rem; line-height: 1.4;
}
.caption .inspiration {
    display: block; font-size: 0.75rem; opacity: 0.65;
    margin-bottom: 0.35rem; font-style: italic;
    color: var(--lantern-soft); letter-spacing: 0.02em;
}
.caption .poetic {
    display: block;
    font-family: Cinzel, Georgia, serif;
    letter-spacing: 0.02em;
}
.caption .credit { display: block; margin-top: 0.4rem; font-size: 0.75rem; opacity: 0.7; }
.caption .credit a { color: inherit; text-decoration: underline; }
.again {
    position: fixed; top: 1rem; right: 1rem;
    color: var(--parchment); text-decoration: none; opacity: 0.65;
    background: rgba(6, 13, 24, 0.55);
    border: 1px solid rgba(45, 212, 191, 0.22);
    padding: 0.4rem 0.85rem; border-radius: 8px;
    font-size: 0.85rem; text-shadow: 0 1px 4px rgba(0,0,0,0.6);
    transition: opacity 120ms ease, border-color 120ms ease;
    font-family: Cinzel, Georgia, serif;
    letter-spacing: 0.04em;
}
.again:hover { opacity: 1; border-color: rgba(212, 165, 116, 0.5); }

@media (max-width: 640px) {
    .music { width: 220px; height: 124px; }
    .caption { font-size: 0.95rem; max-width: calc(100vw - 250px); }
}
"""

private const val SITE_ORIGIN = "https://relax.captainscave.com"
private const val SITE_DESCRIPTION =
    "Captain's Rest — lugna karibiska scener från Captain's Cave. AI-kuraterad video, foto och ambient musik."

fun HTML.page(
    pageTitle: String,
    bodyClass: String,
    block: BODY.() -> Unit,
) {
    lang = "sv"
    head {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        meta(name = "description", content = SITE_DESCRIPTION)
        meta(name = "robots", content = "index, follow")
        meta(name = "theme-color", content = "#060d18")
        meta(name = "author", content = "Captain's Cave")
        meta(
            name = "keywords",
            content = "Captain's Rest, Captain's Cave, avslappning, ambient, naturscener, karibisk stämning",
        )
        link(rel = "canonical", href = "$SITE_ORIGIN/")
        title(pageTitle)
        link(rel = "icon", href = "data:,")
        link(
            rel = "stylesheet",
            href = "https://fonts.googleapis.com/css2?family=Cinzel:wght@400;600;700&family=Source+Sans+3:wght@400;500;600&display=swap",
        )
        style { unsafe { +CSS } }
        // OG/Twitter + JSON-LD via raw HTML (kotlinx.html meta() has no property=)
        unsafe {
            +(
                """
                <meta property="og:type" content="website">
                <meta property="og:locale" content="sv_SE">
                <meta property="og:site_name" content="Captain's Rest">
                <meta property="og:url" content="$SITE_ORIGIN/">
                <meta property="og:title" content="${pageTitle.replace("\"", "&quot;")}">
                <meta property="og:description" content="$SITE_DESCRIPTION">
                <meta name="twitter:card" content="summary">
                <meta name="twitter:title" content="${pageTitle.replace("\"", "&quot;")}">
                <meta name="twitter:description" content="$SITE_DESCRIPTION">
                <script type="application/ld+json">
                {
                  "@context": "https://schema.org",
                  "@type": "WebApplication",
                  "name": "Captain's Rest",
                  "url": "$SITE_ORIGIN/",
                  "description": "$SITE_DESCRIPTION",
                  "applicationCategory": "LifestyleApplication",
                  "inLanguage": "sv",
                  "isPartOf": {
                    "@type": "WebSite",
                    "name": "Captain's Cave",
                    "url": "https://captainscave.com/"
                  }
                }
                </script>
                """.trimIndent()
            )
        }
    }
    body(classes = bodyClass) {
        block()
    }
}

fun HTML.errorPage(message: String?) =
    page("Captain's Rest — storm", "landing") {
        main {
            p(classes = "brand") { +"Captain's Cave" }
            h1 { +"storm i sikte." }
            p(classes = "tagline") { +(message ?: "Något gick snett i maskinrummet. Försök igen.") }
            a(href = "/", classes = "again") { +"tillbaka till hamn" }
        }
    }
