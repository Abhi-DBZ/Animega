package eu.kanade.domain.ui.model

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR

/**
 * The parts of Home below what was used last, in the order they have until the user changes it.
 *
 * @property isShownByDefault false for what the user has to turn on first.
 */
enum class HomeSection(val titleRes: StringResource, val isShownByDefault: Boolean = true) {
    KeepGoing(TLMR.strings.home_keep_going),
    NewEpisodes(TLMR.strings.home_new_episodes),
    NewChapters(TLMR.strings.home_new_chapters),
    LibraryUpdates(TLMR.strings.library_updates, isShownByDefault = false),
    History(MR.strings.history, isShownByDefault = false),
    TrendingAnime(TLMR.strings.home_trending_anime),
    Calendar(TLMR.strings.airing_week_title),
    Suggestions(TLMR.strings.home_suggestions),
    ComingSoon(TLMR.strings.home_coming_soon),
    TrendingManga(TLMR.strings.home_trending_manga),
}

/** A part of Home with what the user chose for it. */
data class HomeSectionChoice(val section: HomeSection, val isShown: Boolean = section.isShownByDefault)

/**
 * Reads what [toPreference] wrote. Parts that aren't in it, like the ones of a newer version, come behind the one they
 * follow by default.
 */
fun parseHomeSections(text: String): List<HomeSectionChoice> {
    val choices = text.split(SEPARATOR)
        .mapNotNull { part ->
            val name = part.removePrefix(HIDDEN)
            HomeSection.entries.find { it.name == name }?.let { HomeSectionChoice(it, isShown = name == part) }
        }
        .distinctBy { it.section }
        .toMutableList()
    HomeSection.entries.forEachIndexed { index, section ->
        if (choices.any { it.section == section }) return@forEachIndexed
        val before = HomeSection.entries.getOrNull(index - 1)
        choices.add(choices.indexOfFirst { it.section == before } + 1, HomeSectionChoice(section))
    }
    return choices
}

fun List<HomeSectionChoice>.toPreference(): String {
    return joinToString(SEPARATOR) { if (it.isShown) it.section.name else HIDDEN + it.section.name }
}

/** The same parts with the one at [index] moved up or down by [offset], if there's room for it. */
fun List<HomeSectionChoice>.move(index: Int, offset: Int): List<HomeSectionChoice> {
    val target = index + offset
    if (index !in indices || target !in indices) return this
    return toMutableList().apply { add(target, removeAt(index)) }
}

private const val SEPARATOR = ","
private const val HIDDEN = "-"
