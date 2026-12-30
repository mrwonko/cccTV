package de.mrwonko.send_to_ccctv

private val TALK_LINK = Regex("""https?://(?:www\.)?media\.ccc\.de/v/[A-Za-z0-9][A-Za-z0-9_.-]*""")

/** Finds the link to a talk in a shared text, which might also contain its title */
fun findTalkLink(text: String): String? = TALK_LINK.find(text)?.value?.trimEnd('.')
