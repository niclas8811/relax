# Captain's Rest (relax.captainscave.com)

> släpp ankaret.

A calm, self-contained web app in the **Captain's Cave** family: AI-curated immersive nature scenes with a soft Caribbean / pirate-cove mood.

You describe a place (or ask for an unknown course). An AI agent crafts a poetic scene and precise queries for slow landscape video, photo, and purely instrumental ambient music. The result is a full-bleed sanctuary: cross-fading video or gentle kenburns photo, Swedish poetry, and music that starts hidden so nothing distracts from the calm.

No frameworks. No third-party UI chrome. No noise. Just presence.

## Why

Most "relaxation" sites are busy. This one is deliberately quiet.

- Wide, uncrowded nature only (no people, cities, or cliché beaches)
- Strictly instrumental music (no rain, waves, ASMR, or talking)
- Slow, deliberate pacing in every visual and interaction
- Everything rendered in a single, instant-loading HTML response

## Quick start (local)

### 1. Prerequisites
- JDK 25 (Temurin recommended)
- One of: `./gradlew` (uses wrapper) or Docker

### 2. Environment

Copy the example and fill in the four required keys:

```bash
cp .env.example .env
# edit .env with real credentials
```

Required keys:

| Variable              | Purpose                              | Required |
|-----------------------|--------------------------------------|----------|
| `XAI_API_KEY`         | xAI / Grok access for scene generation | Yes     |
| `YOUTUBE_API_KEY`     | YouTube Data API (long ambient music)  | Yes     |
| `PEXELS_API_KEY`      | Slow landscape video clips             | Yes*    |
| `UNSPLASH_ACCESS_KEY` | Photo fallback when no video           | Yes     |

\* If Pexels key is missing the app gracefully falls back to Unsplash photos.

### 3. Run with Gradle

```bash
./gradlew :app:run
```

Open http://localhost:8080

### 4. Run with Docker

```bash
docker compose up --build
```

Or the classic:

```bash
docker build -t relax .
docker run --env-file .env -p 8080:8080 relax
```

## SEO

Public crawler endpoints (canonical host `relax.captainscave.com`):

- `GET /robots.txt`
- `GET /sitemap.xml`

Landing page head includes description, canonical, Open Graph, and JSON-LD. Ops/GSC checklist: see `k3s-infra/captainscave/SEO-GSC.md`.

## Using the app

- Type a place or mood in Swedish (or English): `bioluminiscent vik`, `månljus över lagun`, `Sarek vid skymning`
- Press Enter or **sätt segel** — the world fades in.
- **okänd kurs** gives you one of many carefully chosen wide vistas (often oceanic/Caribbean) + a fresh musical style.
- In the experience: music player is tucked away (♪). Click it if you want controls.
- **ny kurs** returns you gently to the start.

## Architecture (high level)

```
User (prompt or surprise)
        ↓
Ktor server (Application.kt)
        ↓
SceneAgent (Koog + Grok-4.3) → RelaxScene {imageQuery, videoQuery, musicQuery, mood, poeticText}
        ↓
PexelsClient (preferred, long + recent-avoidance)  or  UnsplashClient
        +
YoutubeClient (long instrumental only)
        ↓
SceneCache (in-memory, 7d TTL, bounded)
        ↓
relaxPage (pure kotlinx.html + inline CSS/JS)
        → full-bleed immersive view
```

All media fetching happens server-side. The browser only receives final URLs and a tiny self-contained page.

## Configuration

All values live in `app/src/main/resources/application.yaml` and are overridden via environment variables (12-factor style).

See `RelaxProperties.kt` and the example `.env`.

## Development

### Lint
```bash
./gradlew :app:ktlintCheck
```

### Build fat jar (for Docker or distribution)
```bash
./gradlew :app:buildFatJar
```

The output is in `app/build/libs/app-all.jar`.

### Tests
(Added in this review cycle — run with `./gradlew :app:test`)

### Adding new seeds
Scene and music seeds live in `app/src/main/resources/seeds.json` (see `SceneAgent`).

## Tech

- Kotlin 2.3 + JDK 25
- Ktor 3.4 (Netty) + kotlinx.html
- Koog agents (for the Grok-powered scene interpreter)
- Pexels, Unsplash, YouTube Data API
- No JavaScript frameworks, no CSS files, no external fonts

## Philosophy

Every decision was made in service of *maximum relaxation*:

- Less UI = more presence
- Curated constraints > infinite choice
- Predictable, slow, beautiful > novel and flashy
- Small, reviewable codebase > complex "platform"

If a feature would make the experience busier or the code noisier, it doesn't belong.

## License

MIT (or whatever you prefer — this is a personal sanctuary project).

---

Made with care for quiet moments. 
```

This README is calm, complete, and actionable. I deliberately kept the tone light and the content focused. No fluff.

Now commit it.