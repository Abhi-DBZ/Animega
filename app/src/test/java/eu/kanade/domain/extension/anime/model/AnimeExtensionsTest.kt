package eu.kanade.domain.extension.anime.model

import eu.kanade.tachiyomi.extension.anime.cloudstream.CloudstreamRepo
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AnimeExtensionsTest {

    private val first = listed("first", "en")
    private val second = listed("second", "en")
    private val hindi = listed("second", "hi")

    private val extensions = AnimeExtensions(
        updates = emptyList(),
        loaded = emptyList(),
        available = first + second,
        notLoaded = emptyList(),
        otherLanguages = hindi,
    )

    @Test
    fun `every store is named once`() {
        assertEquals(listOf(addressOf("first"), addressOf("second")), extensions.stores.map { it.indexUrl })
    }

    @Test
    fun `no store shows everything`() {
        assertEquals(extensions, extensions.ofStores(emptySet()))
    }

    @Test
    fun `a store shows only its own, in every language`() {
        val shown = extensions.ofStores(setOf(addressOf("second")))

        assertEquals(second, shown.available)
        assertEquals(hindi, shown.otherLanguages)
    }

    @Test
    fun `a store that was removed doesn't empty the list`() {
        assertEquals(extensions, extensions.ofStores(setOf(addressOf("gone"))))
    }

    private fun addressOf(store: String) = "https://example.org/$store.json"

    private fun listed(store: String, language: String) =
        """[{ "url": "https://example.org/a.cs3", "internalName": "$store-$language", "language": "$language" }]"""
            .let { CloudstreamRepo.parseExtensions(CloudstreamRepo.parseStore(addressOf(store), it)!!, it) }
}
