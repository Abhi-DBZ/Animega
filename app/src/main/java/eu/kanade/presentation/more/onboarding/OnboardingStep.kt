package eu.kanade.presentation.more.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import dev.icerock.moko.resources.StringResource

internal interface OnboardingStep {

    val titleRes: StringResource

    val subtitleRes: StringResource

    /** Shown above the title, null for the icon of the app. */
    val icon: ImageVector?

    val isComplete: Boolean

    @Composable
    fun Content()
}
