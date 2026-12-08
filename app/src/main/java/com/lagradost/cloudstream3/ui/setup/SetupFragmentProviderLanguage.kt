package com.lagradost.cloudstream3.ui.setup

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.preference.PreferenceManager
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.AllLanguagesName
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.utils.AppContextUtils.getApiProviderLangSettings
import com.lagradost.cloudstream3.utils.SubtitleHelper.getNameNextToFlagEmoji
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings

class SetupFragmentProviderLanguage : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val ctx = inflater.context
        val settingsManager = PreferenceManager.getDefaultSharedPreferences(ctx)
        val currentLangTags = ctx.getApiProviderLangSettings()

        val languagesTagName = APIHolder.apis.withLock {
            listOf(Pair(AllLanguagesName, getString(R.string.all_languages_preference))) +
                APIHolder.apis.map { Pair(it.lang, getNameNextToFlagEmoji(it.lang) ?: it.lang) }
                    .toSet().sortedBy { it.second.substringAfter("\u00a0").lowercase() }
        }

        val initialIndices = currentLangTags.map { langTag ->
            languagesTagName.indexOfFirst { lang -> lang.first == langTag }
        }.filter { it > -1 }.toSet()

        val items = languagesTagName.map { (tag, name) ->
            SetupChoiceItem(id = tag, title = name)
        }

        return ComposeView(ctx).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                var selectedIndices by remember { mutableStateOf(initialIndices) }
                CloudStreamThemeAppSettings {
                    SetupMultiSelectScreen(
                        step = 3,
                        totalSteps = 5,
                        title = stringResource(R.string.provider_lang_settings),
                        subtitle = stringResource(R.string.provider_languages_tip),
                        items = items,
                        selectedIndices = selectedIndices,
                        onToggle = { index ->
                            val next = if (index in selectedIndices) {
                                selectedIndices - index
                            } else {
                                selectedIndices + index
                            }
                            selectedIndices = next
                            val selectedLanguages = next.map { languagesTagName[it].first }.toSet()
                            settingsManager.edit {
                                putStringSet(ctx.getString(R.string.provider_lang_key), selectedLanguages)
                            }
                        },
                        primaryLabel = stringResource(R.string.next),
                        onPrimary = {
                            findNavController().navigate(
                                R.id.navigation_setup_provider_languages_to_navigation_setup_media,
                            )
                        },
                        secondaryLabel = stringResource(R.string.previous),
                        onSecondary = {
                            findNavController().popBackStack()
                        },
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
