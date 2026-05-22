package nu.relax.web

import kotlinx.html.HTML
import kotlinx.html.a
import kotlinx.html.button
import kotlinx.html.div
import kotlinx.html.iframe
import kotlinx.html.script
import kotlinx.html.span
import kotlinx.html.unsafe
import nu.relax.domain.RelaxScene
import nu.relax.infrastructure.http.UnsplashPhoto
import nu.relax.infrastructure.http.YoutubeVideo

fun HTML.relaxPage(
    scene: RelaxScene,
    photo: UnsplashPhoto,
    video: YoutubeVideo,
) = page(scene.poeticText.ifBlank { "relax.nu" }, "immersive") {
    div(classes = "kenburns") {
        attributes["style"] = "background-image: url('${photo.url}');"
    }
    div(classes = "music-wrap music-hidden") {
        iframe(classes = "music") {
            src =
                "https://www.youtube.com/embed/${video.videoId}" +
                "?autoplay=1&loop=1&playlist=${video.videoId}&controls=1&modestbranding=1&rel=0"
            attributes["allow"] = "autoplay; encrypted-media"
            attributes["allowfullscreen"] = "true"
            attributes["frameborder"] = "0"
            attributes["title"] = video.title
        }
        button(classes = "music-toggle") {
            attributes["id"] = "music-toggle"
            attributes["aria-label"] = "Visa musikspelare"
            attributes["title"] = "Visa musikspelare"
            +"♪"
        }
    }
    div(classes = "caption") {
        +scene.poeticText
        span(classes = "credit") {
            +"Foto: "
            a(href = "${photo.photographerUrl}?utm_source=relax_nu&utm_medium=referral") {
                +photo.photographerName
            }
            +" / Unsplash"
        }
    }
    a(href = "/", classes = "again") { +"någon annanstans" }
    script {
        unsafe {
            +"""
            (function () {
                var wrap = document.querySelector('.music-wrap');
                var btn = document.getElementById('music-toggle');
                if (!wrap || !btn) return;
                btn.addEventListener('click', function () {
                    var hidden = wrap.classList.toggle('music-hidden');
                    btn.setAttribute('aria-label', hidden ? 'Visa musikspelare' : 'Dölj musikspelare');
                    btn.setAttribute('title', hidden ? 'Visa musikspelare' : 'Dölj musikspelare');
                    btn.textContent = hidden ? '♪' : '✕';
                });
            })();
            """
        }
    }
}
