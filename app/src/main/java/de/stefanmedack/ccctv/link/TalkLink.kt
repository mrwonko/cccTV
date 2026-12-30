package de.stefanmedack.ccctv.link

private val TALK_LINK = Regex("""https?://(?:www\.)?media\.ccc\.de/v/([A-Za-z0-9][A-Za-z0-9_.-]*)/?(?:[?#].*)?""")

/** Returns "40c3-2751-security-nightmares" for "https://media.ccc.de/v/40c3-2751-security-nightmares" and null for anything else */
fun talkSlugFromLink(link: String): String? = TALK_LINK.matchEntire(link.trim())?.groupValues?.get(1)
