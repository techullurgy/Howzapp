package com.techullurgy.howzapp.core.download

import kotlin.test.Test
import kotlin.test.assertFailsWith

class MediaPathsTest {
    @Test
    fun acceptsNestedRelativePaths() {
        MediaPaths.requireValid("conversation_1/abc.jpg")
    }

    @Test
    fun rejectsEscapingAndAbsolutePaths() {
        listOf("", "  ", "/etc/passwd", "../x", "a/../../x", "a\\..\\x", "\\x").forEach {
            assertFailsWith<IllegalArgumentException>(it) { MediaPaths.requireValid(it) }
        }
    }

    @Test
    fun requestValidatesItsPathAndId() {
        assertFailsWith<IllegalArgumentException> { DownloadRequest("1", "https://x/y", "../y") }
        assertFailsWith<IllegalArgumentException> { DownloadRequest(" ", "https://x/y", "y") }
    }
}
