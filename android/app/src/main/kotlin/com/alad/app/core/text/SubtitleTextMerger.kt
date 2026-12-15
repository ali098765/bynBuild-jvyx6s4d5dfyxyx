package com.alad.app.core.text

/**
 * Merges incremental or cumulative transcription updates for one speaker turn.
 * Exact repeated words are intentionally preserved: without server segment IDs,
 * silently removing an identical suffix could delete dialogue the actor really repeated.
 */
object SubtitleTextMerger {
    fun merge(previous: String, incoming: String): String {
        val next = incoming.trim()
        if (next.isEmpty()) return previous
        if (previous.isEmpty()) return next

        return when {
            next.equals(previous, ignoreCase = true) -> previous + separator(previous, next) + next // preserve a genuine repeated utterance
            next.startsWith(previous, ignoreCase = true) -> next // cumulative revision
            previous.startsWith(next, ignoreCase = true) -> previous // stale shorter partial
            else -> previous + separator(previous, next) + next
        }
    }

    private fun separator(previous: String, next: String): String {
        if (previous.endsWith(" ") || next.startsWith(" ")) return ""
        if (next.first() in setOf(',', '.', '!', '?', ':', ';', '،', '؟', '؛', ')', ']')) return ""
        if (previous.last() in setOf('(', '[')) return ""
        return " "
    }
}
