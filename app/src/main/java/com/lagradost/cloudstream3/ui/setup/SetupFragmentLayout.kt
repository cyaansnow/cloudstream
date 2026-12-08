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
import com.lagradost.cloudstream3.CloudStreamApp.Companion.setKey
import com.lagradost.cloudstream3.R
import com.lagradost.cloudstream3.utils.UIHelper.fixSystemBarsPadding
import com.lagradost.cloudstream4.compose.CloudStreamThemeAppSettings

class SetupFragmentLayout : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val ctx = inflater.context
        val settingsManager = PreferenceManager.getDefaultSharedPreferences(ctx)
        val prefNames = resources.getStringArray(R.array.app_layout)
        val prefValues = resources.getIntArray(R.array.app_layout_values)
        val currentLayout = settingsManager.getInt(getString(R.string.app_layout_key), -1)
        val initialIndex = prefValues.indexOf(currentLayout)
        val items = prefNames.mapIndexed { idx, name ->
            SetupChoiceItem(id = prefValues[idx].toString(), title = name)
        }

        return ComposeView(ctx).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                var selectedIndex by remember { mutableIntStateOf(initialIndex) }
                CloudStreamThemeAppSettings {
                    SetupSingleSelectScreen(
                        step = 5,
                        totalSteps = 5,
                        title = stringResource(R.string.app_layout),
                        subtitle = stringResource(R.string.app_layout_subtext),
                        items = items,
                        selectedIndex = selectedIndex,
                        onSelect = { position ->
                            selectedIndex = position
                            settingsManager.edit {
                                putInt(getString(R.string.app_layout_key), prefValues[position])
                            }
                            activity?.recreate()
                        },
                        primaryLabel = stringResource(R.string.setup_done),
                        onPrimary = {
                            setKey(HAS_DONE_SETUP_KEY, true)
                            findNavController().navigate(R.id.navigation_home)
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
