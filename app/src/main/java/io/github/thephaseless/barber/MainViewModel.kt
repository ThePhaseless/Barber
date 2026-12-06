package io.github.thephaseless.barber

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The screen's state. The setting itself is the only store: the state is read again on every [refresh]. */
class MainViewModel(private val app: Application) : AndroidViewModel(app) {
    private val slotArray = readSlotArray(app)
    private val defaultHidden: Set<String>
    private val probed: Set<String>

    init {
        // Not kept in a field: lint flags a context held by a view model, and it is needed again only for the icons.
        val systemUi = systemUiContext(app)
        defaultHidden = readDefaultHidden(systemUi)
        val probes = PROBED_SLOTS.map { it.second } + CLOCK_IGNORED_PROBE
        probed = probes.filter { resourceExists(app, systemUi, it) }.toSet()
    }

    // Every entry the setting has held since the start, so a row does not vanish when it is switched on.
    private var seen = emptySet<String>()

    private var iconJob: Job? = null

    var canWrite by mutableStateOf(false)
        private set

    /** The rows that are switched off. */
    var hidden by mutableStateOf(emptySet<String>())
        private set

    /** Whether the setting holds a value, so there is something for [reset] to clear. */
    var customized by mutableStateOf(false)
        private set

    // Here, not in the activity, so a closed dialog stays closed when the screen rotates.
    var showInstructions by mutableStateOf(true)

    /** The slots to list, in status bar order. */
    var slots by mutableStateOf(emptyList<String>())
        private set
    var icons by mutableStateOf(emptyMap<String, ImageBitmap>())
        private set

    val updater = Updater(app, viewModelScope)

    fun refresh() {
        canWrite =
            app.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED
        val raw = try {
            Settings.Secure.getString(app.contentResolver, ICON_BLACKLIST)
        } catch (e: SecurityException) {
            // A system that refuses the read: the rows still show, switched off.
            canWrite = false
            null
        }
        customized = raw != null
        val entries = hiddenSlots(raw, defaultHidden)
        hidden = hiddenRows(entries)
        seen = seen + entries
        val ids = deviceSlots(slotArray, probed::contains, seen, Build.VERSION.SDK_INT)
        if (ids != slots) {
            slots = ids
            val size = (24 * app.resources.displayMetrics.density).roundToInt()
            // A load for a list that is out of date must not finish after the new one and replace its icons.
            iconJob?.cancel()
            iconJob = viewModelScope.launch {
                icons = withContext(Dispatchers.Default) { loadSlotIcons(app, systemUiContext(app), ids, size) }
            }
        }
    }

    fun setVisible(slot: String, visible: Boolean) = update { withSlot(it, slot, hidden = !visible, defaultHidden) }

    /** Clears the setting, so the system default applies again. */
    fun reset() = update { null }

    /**
     * Writes what [change] makes of the value the system holds at this moment, not of the copy on screen,
     * so a change made outside the app while it was open is kept.
     */
    private fun update(change: (String?) -> String?) {
        try {
            val current = Settings.Secure.getString(app.contentResolver, ICON_BLACKLIST)
            Settings.Secure.putString(app.contentResolver, ICON_BLACKLIST, change(current))
            refresh()
        } catch (e: SecurityException) {
            canWrite = false
        }
    }

    override fun onCleared() = updater.close()
}
