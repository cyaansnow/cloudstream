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
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.utils.DataStoreHelper
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings

class SetupFragmentMedia : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val ctx = inflater.context
        val settingsManager = PreferenceManager.getDefaultSharedPreferences(ctx)
        val prefKey = getString(R.string.prefer_media_type_key)
        val sortedTypes = enumValues<TvType>().sorted()
        val stored = settingsManager.getStringSet(prefKey, null)

        val initialIndices = sortedTypes.mapIndexedNotNull { index, type ->
            val isChecked = stored?.contains(type.ordinal.toString()) ?: (type != TvType.NSFW)
            if (isChecked) index else null
        }.toSet()

        fun saveSelection(indices: Set<Int>) {
            val values = sortedTypes
                .filterIndexed { index, _ -> index in indices }
                .map { type -> type.ordinal.toString() }
                .toSet()
            settingsManager.edit { putStringSet(prefKey, values) }
            DataStoreHelper.currentHomePage = null
        }

        if (stored == null) saveSelection(initialIndices)

        val items = sortedTypes.map { SetupChoiceItem(id = it.name, title = it.name) }

        return ComposeView(ctx).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                var selectedIndices by remember { mutableStateOf(initialIndices) }
                CloudStreamThemeAppSettings {
                    SetupMultiSelectScreen(
                        step = 4,
                        totalSteps = 5,
                        title = stringResource(R.string.preferred_media_settings),
                        subtitle = stringResource(R.string.preferred_media_subtext),
                        items = items,
                        selectedIndices = selectedIndices,
                        onToggle = { index ->
                            val next = if (index in selectedIndices) {
                                selectedIndices - index
                            } else {
                                selectedIndices + index
                            }
                            selectedIndices = next
                            saveSelection(next)
                        },
                        primaryLabel = stringResource(R.string.next),
                        onPrimary = {
                            findNavController().navigate(R.id.navigation_setup_media_to_navigation_setup_layout)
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
