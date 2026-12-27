package eu.kanade.domain.ui.model

import dev.icerock.moko.resources.StringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR

enum class AppTheme(val titleRes: StringResource) {
    DEFAULT(MR.strings.label_default),
    MONET(MR.strings.theme_monet),
    MONOCHROME(MR.strings.theme_monochrome),
    CUSTOM(TLMR.strings.theme_custom_short),
    SLATE(TLMR.strings.theme_slate),
    SAGE(TLMR.strings.theme_sage),
    MIST(TLMR.strings.theme_mist),
    SAND(TLMR.strings.theme_sand),
    CLAY(TLMR.strings.theme_clay),
    ROSE(TLMR.strings.theme_rose),
    LILAC(TLMR.strings.theme_lilac),
}
