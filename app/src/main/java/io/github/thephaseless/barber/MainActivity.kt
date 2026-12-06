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
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val model: MainViewModel by viewModels()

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
                IconsScreen(model, onShowInstructions = { model.showInstructions = true })
                if (model.showInstructions && !model.canWrite) {
                    PermissionDialog(onDismiss = { model.showInstructions = false })
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        model.refresh()
        model.updater.checkIfDue()
    }

    override fun onStop() {
        super.onStop()
        // The instructions come up again at every return to the app without the permission, but not after a
        // rotation: the new activity's onStart cannot tell the two apart, this one's onStop can.
        if (!isChangingConfigurations) model.showInstructions = true
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }
}
