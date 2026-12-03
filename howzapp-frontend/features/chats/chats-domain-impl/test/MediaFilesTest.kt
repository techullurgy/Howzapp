package com.techullurgy.howzapp.feature.chats.domain.impl.media

import kotlin.test.Test
import kotlin.test.assertEquals

class MediaFilesTest {
    @Test
    fun extensionComesFromTheMimeType() {
        assertEquals("c1/m1.jpg", MediaFiles.relativePath("c1", testMedia("m1", mime = "image/jpeg")))
        assertEquals("c1/m1.m4a", MediaFiles.relativePath("c1", testMedia("m1", mime = "Audio/MP4; codecs=x")))
    }

    @Test
    fun extensionFallsBackToTheUrlThenToBin() {
        assertEquals("c1/m1.png", MediaFiles.relativePath("c1", testMedia("m1", mime = "image/*", url = "https://x/a/b.PNG?sig=1")))
        assertEquals("c1/m1.bin", MediaFiles.relativePath("c1", testMedia("m1", mime = "application/x", url = "https://x/download")))
    }

    @Test
    fun idsCannotEscapeTheDirectory() {
        assertEquals("c1__x/m1___.jpg", MediaFiles.relativePath("c1/.x", testMedia("m1/..")))
    }
}
