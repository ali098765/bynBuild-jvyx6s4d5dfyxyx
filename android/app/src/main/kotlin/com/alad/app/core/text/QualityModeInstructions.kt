package com.alad.app.core.text

object QualityModeInstructions {
    fun forMode(mode: String): String = when (mode) {
        "FAST" -> "Use the fast mode: return each clearly understood phrase immediately with minimal waiting, while never inventing or omitting meaning."
        "ACCURATE" -> "Use the accuracy-first mode: use the available context to resolve ambiguity and do not guess unclear words; a small delay is preferable to a wrong translation. Never summarize or omit dialogue."
        else -> "Use automatic balance: prioritize speed when speech is clear, and prioritize accurate meaning when speech is noisy or ambiguous."
    }
}
