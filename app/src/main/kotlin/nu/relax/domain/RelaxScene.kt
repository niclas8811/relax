package nu.relax.domain

import kotlinx.serialization.Serializable

@Serializable
data class RelaxScene(
    val imageQuery: String,
    val videoQuery: String,
    val musicQuery: String,
    val mood: String,
    val poeticText: String,
    val seedPrompt: String? = null,
)
