package io.github.thephaseless.barber

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val model: MainViewModel by viewModels()

    // Set at every start, so the instructions come up each time the app is opened without the permission.
    private var showInstructions by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val dark = isSystemInDarkTheme()
            MaterialExpressiveTheme(
                // Wallpaper colours where Android has them (12 and later), the library's own scheme elsewhere.
                colorScheme = when {
                    Build.VERSION.SDK_INT >= 31 ->
                        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

                    dark -> darkColorScheme()

                    else -> expressiveLightColorScheme()
                },
            ) {
                // The grant arrives over adb while the app is open, so no lifecycle event announces it.
                LaunchedEffect(model.canWrite) {
                    // Only while the activity is on screen: a delay loop would otherwise keep ticking in the background.
                    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                        while (!model.canWrite) {
                            delay(1000)
                            model.refresh()
                        }
                    }
                }
                IconsScreen(model, onShowInstructions = { showInstructions = true })
                if (showInstructions && !model.canWrite) {
                    PermissionDialog(onDismiss = { showInstructions = false })
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        model.refresh()
        showInstructions = true
        model.updater.checkIfDue()
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }
}
