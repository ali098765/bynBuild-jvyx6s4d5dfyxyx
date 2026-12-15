package com.alad.app.core.text

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleTextMergerTest {
    @Test fun appendsNewPartialText() {
        assertEquals("hello world", SubtitleTextMerger.merge("hello", "world"))
    }

    @Test fun replacesCumulativeRevision() {
        assertEquals("hello brave world", SubtitleTextMerger.merge("hello", "hello brave world"))
    }

    @Test fun ignoresStaleShorterPartial() {
        assertEquals("hello world", SubtitleTextMerger.merge("hello world", "hello"))
    }

    @Test fun preservesGenuineRepeatedWord() {
        assertEquals("go go", SubtitleTextMerger.merge("go", "go"))
    }

    @Test fun doesNotAddSpaceBeforePunctuation() {
        assertEquals("hello,", SubtitleTextMerger.merge("hello", ","))
    }
}
