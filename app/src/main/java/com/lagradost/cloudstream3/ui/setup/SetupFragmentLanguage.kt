package com.lagradost.cloudstream3.ui.setup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.preference.PreferenceManager
import com.lagradost.cloudstream3.BuildConfig
import com.lagradost.cloudstream3.CloudStreamApp.Companion.setKey
import com.lagradost.cloudstream3.CommonActivity
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.ui.settings.appLanguages
import com.lagradost.cloudstream3.ui.settings.getCurrentLocale
import com.lagradost.cloudstream3.ui.settings.nameNextToFlagEmoji
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings

const val HAS_DONE_SETUP_KEY = "HAS_DONE_SETUP"

class SetupFragmentLanguage : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val ctx = inflater.context
        val settingsManager = PreferenceManager.getDefaultSharedPreferences(ctx)
        val tags = appLanguages.map { it.second }
        val current = getCurrentLocale(ctx).replace('_', '-')
        val initialIndex = tags.indexOf(current).takeIf { it >= 0 }
            ?: tags.indexOf(current.substringBefore('-'))
        val items = appLanguages.mapIndexed { idx, lang ->
            SetupChoiceItem(id = tags[idx], title = lang.nameNextToFlagEmoji())
        }
        val iconRes = when {
            BuildConfig.DEBUG -> R.drawable.cloud_2_gradient_debug
            BuildConfig.FLAVOR == "prerelease" -> R.drawable.cloud_2_gradient_beta
            else -> R.drawable.cloud_2_gradient
        }

        return ComposeView(ctx).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                var selectedIndex by remember { mutableIntStateOf(initialIndex) }
                CloudStreamThemeAppSettings {
                    SetupSingleSelectScreen(
                        step = 1,
                        totalSteps = 5,
                        title = stringResource(R.string.app_language),
                        items = items,
                        selectedIndex = selectedIndex,
                        onSelect = { idx ->
                            selectedIndex = idx
                            val langTagIETF = tags[idx]
                            CommonActivity.setLocale(activity, langTagIETF)
                            settingsManager.edit {
                                putString(getString(R.string.locale_key), langTagIETF)
                            }
                        },
                        primaryLabel = stringResource(R.string.next),
                        onPrimary = {
                            val nextDestination = if (
                                PluginManager.getPluginsOnline().isEmpty() &&
                                PluginManager.getPluginsLocal().isEmpty()
                            ) {
                                R.id.action_navigation_global_to_navigation_setup_extensions
                            } else {
                                R.id.action_navigation_setup_language_to_navigation_setup_provider_languages
                            }
                            findNavController().navigate(
                                nextDestination,
                                SetupFragmentExtensions.newInstance(true),
                            )
                        },
                        secondaryLabel = stringResource(R.string.skip_setup),
                        onSecondary = {
                            setKey(HAS_DONE_SETUP_KEY, true)
                            findNavController().navigate(R.id.navigation_home)
                        },
                        headerIconRes = iconRes,
                    )
                }
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        fixSystemBarsPadding(view, padTop = false, padBottom = false)
    }
}
