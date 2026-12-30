package de.mrwonko.send_to_ccctv

import org.junit.Assert.assertEquals
import org.junit.Test

class TalkLinkTest {

    private val link = "https://media.ccc.de/v/40c3-2751-security-nightmares"

    @Test
    fun `finds the link in shared texts`() {
        listOf(link, "Security Nightmares\n$link", "Look: $link.", "$link#t=42", "($link)").forEach {
            assertEquals(link, findTalkLink(it))
        }
    }

    @Test
    fun `ignores everything else`() {
        listOf("", "https://media.ccc.de/c/40c3", "https://example.org/v/talk", "https://media.ccc.de.example.org/v/talk").forEach {
            assertEquals(null, findTalkLink(it))
        }
    }
}
