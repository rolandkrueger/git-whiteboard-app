package ui

import kotlinx.browser.window

/** The only place that touches `localStorage`; every failure (blocked storage, private mode) reads as "not set". */
object ViewSettingStore {
    private const val HIGH_CONTRAST_KEY = "gitWhiteboard.highContrast"

    var highContrast: Boolean
        get() = try {
            window.localStorage.getItem(HIGH_CONTRAST_KEY) == "true"
        } catch (e: Throwable) {
            false
        }
        set(value) {
            try {
                window.localStorage.setItem(HIGH_CONTRAST_KEY, value.toString())
            } catch (e: Throwable) {
                // Storage unavailable: the choice just is not remembered
            }
        }
}
