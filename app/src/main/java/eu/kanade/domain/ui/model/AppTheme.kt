package eu.kanade.domain.ui.model

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR

enum class AppTheme(val titleRes: StringResource) {
    ANIMEGA(TLMR.strings.theme_animega),
    DEFAULT(MR.strings.label_default),
    MONET(MR.strings.theme_monet),
    MONOCHROME(MR.strings.theme_monochrome),
    CUSTOM(TLMR.strings.theme_custom_short),
    GRAPHITE(TLMR.strings.theme_graphite),
    MOCHA(TLMR.strings.theme_mocha),
    SLATE(TLMR.strings.theme_slate),
    OCEAN(TLMR.strings.theme_ocean),
    MIST(TLMR.strings.theme_mist),
    TEAL(TLMR.strings.theme_teal),
    SAGE(TLMR.strings.theme_sage),
    OLIVE(TLMR.strings.theme_olive),
    SAND(TLMR.strings.theme_sand),
    HONEY(TLMR.strings.theme_honey),
    CLAY(TLMR.strings.theme_clay),
    CORAL(TLMR.strings.theme_coral),
    ROSE(TLMR.strings.theme_rose),
    PLUM(TLMR.strings.theme_plum),
    LILAC(TLMR.strings.theme_lilac),
    INDIGO(TLMR.strings.theme_indigo),
}
