package cool.swise.zyvralis.data.repository

import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Process-wide change signal for the profile index.
 *
 * The UI and the background worker use separate manager instances, so a shared
 * revision counter is what makes an automatic update visible without a restart.
 */
object ProfileIndexEvents {
    val revision = MutableStateFlow(0)

    fun bump() {
        revision.value += 1
    }
}
