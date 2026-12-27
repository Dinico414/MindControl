package com.xenonware.mindcontrol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Covers the `ACTIVITY:` action encoding: the picker writes it, [SettingsManager.parseActivityAction]
 * reads it back, and the service needs the exact component to start.
 */
class ActivityActionTest {

    @Test
    fun roundTripKeepsComponentAndLabel() {
        val action = SettingsManager.activityAction(
            "com.example.app",
            "com.example.app.SettingsActivity",
            "Settings"
        )

        assertEquals("ACTIVITY:com.example.app/com.example.app.SettingsActivity||Settings", action)
        val parsed = SettingsManager.parseActivityAction(action)
        assertEquals("com.example.app", parsed?.packageName)
        assertEquals("com.example.app.SettingsActivity", parsed?.className)
        assertEquals("Settings", parsed?.label)
    }

    @Test
    fun nestedActivityClassSurvivesTheRoundTrip() {
        // Kotlin/Java nested classes carry a `$`, which must not be mistaken for anything else.
        val action = SettingsManager.activityAction(
            "com.android.settings",
            "com.android.settings.Settings\$BluetoothSettingsActivity",
            "Bluetooth"
        )
        assertEquals(
            "com.android.settings.Settings\$BluetoothSettingsActivity",
            SettingsManager.parseActivityAction(action)?.className
        )
    }

    @Test
    fun relativeClassNameIsExpandedAgainstThePackage() {
        val parsed = SettingsManager.parseActivityAction("ACTIVITY:com.example.app/.MainActivity")

        assertEquals("com.example.app", parsed?.packageName)
        assertEquals("com.example.app.MainActivity", parsed?.className)
    }

    @Test
    fun missingLabelFallsBackToTheClassName() {
        val parsed = SettingsManager.parseActivityAction("ACTIVITY:com.example.app/.MainActivity")

        assertEquals("com.example.app.MainActivity", parsed?.label)
    }

    @Test
    fun nonActivityActionsAreRejected() {
        assertNull(SettingsManager.parseActivityAction(SettingsManager.PREFIX_APP + "com.example.app"))
        assertNull(SettingsManager.parseActivityAction(SettingsManager.ACTION_NONE))
        assertNull(SettingsManager.parseActivityAction(""))
    }

    @Test
    fun malformedActivityActionsAreRejected() {
        assertNull(SettingsManager.parseActivityAction("ACTIVITY:"))
        assertNull(SettingsManager.parseActivityAction("ACTIVITY:com.example.app"))
        assertNull(SettingsManager.parseActivityAction("ACTIVITY:/MainActivity"))
        assertNull(SettingsManager.parseActivityAction("ACTIVITY:com.example.app/"))
    }
}
