package eu.kanade.presentation.more.settings.screen.advanced

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.more.settings.Preference
import eu.kanade.presentation.more.settings.screen.SearchableSettings
import eu.kanade.tachiyomi.network.PREF_DOH_360
import eu.kanade.tachiyomi.network.PREF_DOH_ADGUARD
import eu.kanade.tachiyomi.network.PREF_DOH_ALIDNS
import eu.kanade.tachiyomi.network.PREF_DOH_CLOUDFLARE
import eu.kanade.tachiyomi.network.PREF_DOH_CONTROLD
import eu.kanade.tachiyomi.network.PREF_DOH_CUSTOM
import eu.kanade.tachiyomi.network.PREF_DOH_DNSPOD
import eu.kanade.tachiyomi.network.PREF_DOH_GOOGLE
import eu.kanade.tachiyomi.network.PREF_DOH_LIBREDNS
import eu.kanade.tachiyomi.network.PREF_DOH_NJALLA
import eu.kanade.tachiyomi.network.PREF_DOH_QUAD101
import eu.kanade.tachiyomi.network.PREF_DOH_QUAD9
import eu.kanade.tachiyomi.network.PREF_DOH_SHECAN
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrl
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import java.net.InetAddress

/** How the app looks up addresses and what it tells sites about itself. */
@Serializable
data object SettingsNetworkScreen : SearchableSettings {

    @ReadOnlyComposable
    @Composable
    override fun getTitleRes() = MR.strings.label_network

    @Composable
    override fun getPreferences(): List<Preference> {
        val context = LocalContext.current
        val networkPreferences = remember { context.appGraph.networkPreferences }

        val userAgentPref = networkPreferences.defaultUserAgent()
        val userAgent by userAgentPref.collectAsState()
        val dohProviderPref = networkPreferences.dohProvider()
        val dohProvider by dohProviderPref.collectAsState()
        val dohCustomUrlPref = networkPreferences.dohCustomUrl()
        val dohCustomBootstrapPref = networkPreferences.dohCustomBootstrap()
        val errorDohCustomBootstrapInvalid = stringResource(TLMR.strings.error_doh_custom_bootstrap_invalid)

        return listOf(
            Preference.PreferenceItem.ListPreference(
                preference = networkPreferences.dohProvider(),
                entries = mapOf(
                    -1 to stringResource(MR.strings.disabled),
                    PREF_DOH_CLOUDFLARE to "Cloudflare",
                    PREF_DOH_GOOGLE to "Google",
                    PREF_DOH_ADGUARD to "AdGuard",
                    PREF_DOH_QUAD9 to "Quad9",
                    PREF_DOH_ALIDNS to "AliDNS",
                    PREF_DOH_DNSPOD to "DNSPod",
                    PREF_DOH_360 to "360",
                    PREF_DOH_QUAD101 to "Quad 101",
                    PREF_DOH_CONTROLD to "Control D",
                    PREF_DOH_NJALLA to "Njalla",
                    PREF_DOH_SHECAN to "Shecan",
                    PREF_DOH_LIBREDNS to "LibreDNS",
                    PREF_DOH_CUSTOM to "Custom",
                ),
                title = stringResource(MR.strings.pref_dns_over_https),
                onValueChanged = {
                    context.toast(MR.strings.requires_app_restart)
                    true
                },
            ),
            Preference.PreferenceItem.EditTextPreference(
                preference = dohCustomUrlPref,
                title = stringResource(TLMR.strings.pref_doh_custom_url),
                subtitle = stringResource(TLMR.strings.pref_doh_custom_url_summary),
                enabled = dohProvider == PREF_DOH_CUSTOM,
                onValueChanged = {
                    val value = it.trim()
                    try {
                        val parsed = value.toHttpUrl()
                        if (!parsed.scheme.equals("https", ignoreCase = true)) {
                            context.toast(TLMR.strings.error_doh_custom_must_use_https)
                            return@EditTextPreference false
                        }
                    } catch (e: Exception) {
                        context.toast(TLMR.strings.error_doh_custom_invalid)
                        return@EditTextPreference false
                    }
                    context.toast(MR.strings.requires_app_restart)
                    true
                },
            ),
            Preference.PreferenceItem.EditTextPreference(
                preference = dohCustomBootstrapPref,
                title = stringResource(TLMR.strings.pref_doh_custom_bootstrap),
                subtitle = stringResource(TLMR.strings.pref_doh_custom_bootstrap_summary),
                enabled = dohProvider == PREF_DOH_CUSTOM,
                onValueChanged = {
                    // Validate comma separated hosts by attempting to resolve them
                    val raw = it.trim()
                    if (raw.isEmpty()) {
                        context.toast(MR.strings.requires_app_restart)
                        return@EditTextPreference true
                    }
                    val parts = raw.split(',').map { p -> p.trim() }.filter { p -> p.isNotEmpty() }
                    for (p in parts) {
                        try {
                            InetAddress.getByName(p)
                        } catch (e: Exception) {
                            context.toast(errorDohCustomBootstrapInvalid.format(p))
                            return@EditTextPreference false
                        }
                    }
                    context.toast(MR.strings.requires_app_restart)
                    true
                },
            ),
            Preference.PreferenceItem.EditTextPreference(
                preference = userAgentPref,
                title = stringResource(MR.strings.pref_user_agent_string),
                onValueChanged = {
                    try {
                        // OkHttp checks for valid values internally
                        Headers.Builder().add("User-Agent", it)
                        context.toast(MR.strings.requires_app_restart)
                    } catch (_: IllegalArgumentException) {
                        context.toast(MR.strings.error_user_agent_string_invalid)
                        return@EditTextPreference false
                    }
                    true
                },
            ),
            Preference.PreferenceItem.TextPreference(
                title = stringResource(MR.strings.pref_reset_user_agent_string),
                enabled = remember(userAgent) { userAgent != userAgentPref.defaultValue() },
                onClick = {
                    userAgentPref.delete()
                    context.toast(MR.strings.requires_app_restart)
                },
            ),
        )
    }
}
