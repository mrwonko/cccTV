package de.stefanmedack.ccctv.link

import org.amshove.kluent.shouldEqual
import org.junit.Test

@Suppress("IllegalIdentifier")
class TalkLinkTest {

    @Test
    fun `links to talks contain the slug`() {
        listOf(
                "https://media.ccc.de/v/40c3-2751-security-nightmares",
                "http://media.ccc.de/v/40c3-2751-security-nightmares/",
                " https://media.ccc.de/v/40c3-2751-security-nightmares#t=42\n",
                "https://media.ccc.de/v/40c3-2751-security-nightmares?foo=bar"
        ).forEach { talkSlugFromLink(it) shouldEqual "40c3-2751-security-nightmares" }
    }

    @Test
    fun `other links are rejected`() {
        listOf(
                "",
                "40c3-2751-security-nightmares",
                "https://media.ccc.de/",
                "https://media.ccc.de/v/",
                "https://media.ccc.de/v/..",
                "https://media.ccc.de/c/40c3",
                "https://media.ccc.de/v/a/b",
                "https://media.ccc.de.example.org/v/talk",
                "https://example.org/https://media.ccc.de/v/talk",
                "file:///v/talk"
        ).forEach { talkSlugFromLink(it) shouldEqual null }
    }

}
