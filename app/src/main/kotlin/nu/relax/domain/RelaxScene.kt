package nu.relax.domain

import kotlinx.serialization.Serializable

@Serializable
data class RelaxScene(
    val imageQuery: String,
    val musicQuery: String,
    val mood: String,
    val poeticText: String,
)
