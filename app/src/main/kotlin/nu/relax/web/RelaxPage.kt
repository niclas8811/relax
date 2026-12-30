package nu.relax.web

import kotlinx.html.HTML
import kotlinx.html.a
import kotlinx.html.button
import kotlinx.html.div
import kotlinx.html.id
import kotlinx.html.iframe
import kotlinx.html.script
import kotlinx.html.source
import kotlinx.html.span
import kotlinx.html.unsafe
import kotlinx.html.video
import nu.relax.domain.RelaxScene
import nu.relax.infrastructure.http.PexelsVideo
import nu.relax.infrastructure.http.UnsplashPhoto
import nu.relax.infrastructure.http.YoutubeVideo

private fun truncate(
    text: String,
    max: Int,
): String {
    val trimmed = text.trim()
    return if (trimmed.length <= max) trimmed else trimmed.take(max - 1).trimEnd() + "…"
}

fun HTML.relaxPage(
    prompt: String,
    scene: RelaxScene,
    pexelsVideo: PexelsVideo?,
    photo: UnsplashPhoto?,
    music: YoutubeVideo?,
) = page(scene.poeticText.ifBlank { "Captain's Rest" }, "immersive") {
    if (pexelsVideo != null) {
        div(classes = "bg-video") {
            video(classes = "bg bg-a") {
                id = "bg-a"
                attributes["autoplay"] = "autoplay"
                attributes["muted"] = "muted"
                attributes["playsinline"] = "playsinline"
                attributes["preload"] = "auto"
                source {
                    src = pexelsVideo.url
                    attributes["type"] = "video/mp4"
                }
            }
            video(classes = "bg bg-b") {
                id = "bg-b"
                attributes["muted"] = "muted"
                attributes["playsinline"] = "playsinline"
                attributes["preload"] = "auto"
                source {
                    src = pexelsVideo.url
                    attributes["type"] = "video/mp4"
                }
            }
        }
    } else if (photo != null) {
        div(classes = "kenburns") {
            attributes["style"] = "background-image: url('${photo.url}');"
        }
    }
    if (pexelsVideo == null && photo == null) {
        div(classes = "bg-neutral") {
            attributes["aria-hidden"] = "true"
        }
    }
    if (music != null) {
        div(classes = "music-wrap music-hidden") {
            iframe(classes = "music") {
                src =
                    "https://www.youtube.com/embed/${music.videoId}" +
                    "?autoplay=1&loop=1&playlist=${music.videoId}&controls=1&modestbranding=1&rel=0"
                attributes["allow"] = "autoplay; encrypted-media"
                attributes["allowfullscreen"] = "true"
                attributes["frameborder"] = "0"
                attributes["title"] = music.title
            }
            button(classes = "music-toggle") {
                attributes["id"] = "music-toggle"
                attributes["aria-label"] = "Visa musikspelare"
                attributes["title"] = "Visa musikspelare"
                +"♪"
            }
        }
    }
    div(classes = "caption") {
        span(classes = "inspiration") { +"kurs mot: “${truncate(prompt, 90)}”" }
        span(classes = "poetic") { +scene.poeticText }
        span(classes = "credit") {
            if (pexelsVideo != null) {
                +"Video: "
                a(href = "${pexelsVideo.photographerUrl}?utm_source=captains_rest&utm_medium=referral") {
                    +pexelsVideo.photographerName
                }
                +" / Pexels"
            } else if (photo != null) {
                +"Foto: "
                a(href = "${photo.photographerUrl}?utm_source=captains_rest&utm_medium=referral") {
                    +photo.photographerName
                }
                +" / Unsplash"
            }
        }
    }
    a(href = "/", classes = "again") { +"ny kurs" }
    script {
        unsafe {
            +"""
            (function () {
                var wrap = document.querySelector('.music-wrap');
                var btn = document.getElementById('music-toggle');
                if (wrap && btn) {
                    btn.addEventListener('click', function () {
                        var hidden = wrap.classList.toggle('music-hidden');
                        btn.setAttribute('aria-label', hidden ? 'Visa musikspelare' : 'Dölj musikspelare');
                        btn.setAttribute('title', hidden ? 'Visa musikspelare' : 'Dölj musikspelare');
                        btn.textContent = hidden ? '♪' : '✕';
                    });
                }

                var a = document.getElementById('bg-a');
                var b = document.getElementById('bg-b');
                if (!a || !b) return;
                var FADE = 1.4;
                var active = a, inactive = b;
                a.classList.add('visible');
                var swapping = false;

                function onTime() {
                    var v = active;
                    if (!v.duration || isNaN(v.duration)) return;
                    var remaining = v.duration - v.currentTime;
                    if (!swapping && remaining < FADE) {
                        swapping = true;
                        try { inactive.currentTime = 0; } catch (e) {}
                        var p = inactive.play();
                        if (p && p.catch) p.catch(function () {});
                        inactive.classList.add('visible');
                        active.classList.remove('visible');
                        var oldActive = active;
                        var newActive = inactive;
                        active = newActive;
                        inactive = oldActive;
                        setTimeout(function () {
                            try { oldActive.pause(); oldActive.currentTime = 0; } catch (e) {}
                            swapping = false;
                        }, FADE * 1000 + 50);
                    }
                }
                a.addEventListener('timeupdate', onTime);
                b.addEventListener('timeupdate', onTime);
                var ap = a.play();
                if (ap && ap.catch) ap.catch(function () {});
            })();
            """
        }
    }
}
