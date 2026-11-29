package com.dayflow.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dayflow.app.navigation.DayflowApp
import com.dayflow.data.settings.SettingsStore
import com.dayflow.i18n.DayflowLocale
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The single activity.
 *
 * Its only jobs are: apply the chosen language to the base context (so a cold start in Arabic is
 * Arabic on the first frame), hand the theme and locale to Compose, and host the navigation graph.
 * Everything else is a feature module's responsibility.
 */
@AndroidEntryPoint
public class MainActivity : ComponentActivity() {

    private var resolvedLocale: DayflowLocale = DayflowLocale.Default

    override fun attachBaseContext(newBase: Context) {
        // Read synchronously: the language must be correct before the first layout, and the settings
        // store is small enough that this is a single file read.
        val tag = newBase.getSharedPreferences("dayflow_locale", Context.MODE_PRIVATE).getString("tag", null)
        val locale = DayflowLocale.resolve(tag, LocaleController.systemLocaleTags(newBase))
        resolvedLocale = locale
        super.attachBaseContext(LocaleController.wrap(newBase, locale))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: ShellViewModel = androidx.hilt.navigation.compose.hiltViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            LaunchedEffect(state.locale) {
                // Persisting the resolved locale lets the next cold start attach the right context.
                getSharedPreferences("dayflow_locale", Context.MODE_PRIVATE).edit()
                    .putString("tag", state.locale.tag).apply()
            }
            DayflowApp(
                locale = state.locale,
                themeId = state.themeId,
                startOnboarding = state.needsOnboarding,
            )
        }
    }
}

public data class ShellState(
    public val locale: DayflowLocale = DayflowLocale.Default,
    public val themeId: String? = null,
    public val needsOnboarding: Boolean = true,
)

@HiltViewModel
public class ShellViewModel @Inject constructor(
    private val settings: SettingsStore,
) : ViewModel() {

    public val state: StateFlow<ShellState> = settings.flow
        .map { snapshot ->
            ShellState(
                locale = snapshot.locale,
                themeId = snapshot.themeId,
                needsOnboarding = !snapshot.onboardingDone,
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ShellState())

    public fun setLocale(locale: DayflowLocale) {
        viewModelScope.launch { settings.setLocale(locale.tag) }
    }
}
