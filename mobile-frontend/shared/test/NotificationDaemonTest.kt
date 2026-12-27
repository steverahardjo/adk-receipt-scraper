package sjrah.saku.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationDaemonTest {

    @Test
    fun `every app has a unique id and package`() {
        val ids = sampleWatchedApps.map { it.id }
        val packages = sampleWatchedApps.map { it.packageName }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(packages.size, packages.toSet().size)
    }

    @Test
    fun `the default watch list is the suggested subset, not the whole list`() {
        assertEquals(
            sampleWatchedApps.filter { it.suggested }.map { it.id }.toSet(),
            defaultWatchedAppIds,
        )
        assertTrue(defaultWatchedAppIds.isNotEmpty())
        assertTrue(defaultWatchedAppIds.size < sampleWatchedApps.size)
        assertTrue(defaultWatchedAppIds.all { id -> sampleWatchedApps.any { it.id == id } })
    }

    @Test
    fun `the summary counts watched apps against the list the device has`() {
        assertEquals("8 of 8 apps", watchSummary(sampleWatchedApps, sampleWatchedApps.map { it.id }.toSet()))
        assertEquals("0 of 8 apps", watchSummary(sampleWatchedApps, emptySet()))
        assertEquals("3 of 8 apps", watchSummary(sampleWatchedApps, defaultWatchedAppIds))
    }

    @Test
    fun `an id the device no longer has is not counted`() {
        val watched = defaultWatchedAppIds + "uninstalled-app"
        assertEquals("3 of 8 apps", watchSummary(sampleWatchedApps, watched))
    }

    @Test
    fun `the shared watch count matches what the summary and localized rows print`() {
        assertEquals(3, watchCount(sampleWatchedApps, defaultWatchedAppIds))
        assertEquals(3, watchCount(sampleWatchedApps, defaultWatchedAppIds + "uninstalled-app"))
        assertEquals(0, watchCount(sampleWatchedApps, emptySet()))
        assertEquals(sampleWatchedApps.size, watchCount(sampleWatchedApps, sampleWatchedApps.map { it.id }.toSet()))
    }

    @Test
    fun `turning an app on adds only that app`() {
        val preferences = SakuPreferences(watchedApps = emptySet())
        preferences.setWatchedApp("dana", true)
        assertEquals(setOf("dana"), preferences.watchedApps)

        preferences.setWatchedApp("ovo", true)
        assertEquals(setOf("dana", "ovo"), preferences.watchedApps)
    }

    @Test
    fun `turning an app off removes only that app and tolerates repeats`() {
        val preferences = SakuPreferences()
        val before = preferences.watchedApps
        val target = before.first()

        preferences.setWatchedApp(target, false)
        assertEquals(before - target, preferences.watchedApps)

        preferences.setWatchedApp(target, false)
        assertEquals(before - target, preferences.watchedApps)
    }

    @Test
    fun `the daemon starts off and reads nothing until access is granted`() {
        val preferences = SakuPreferences()
        assertFalse(preferences.notificationDaemon)
        assertFalse(preferences.notificationAccessGranted)
        assertTrue(preferences.watchedApps.isNotEmpty())

        // The watch list is consent for *what* to read; it does not switch the daemon on by itself.
        preferences.setWatchedApp(sampleWatchedApps.first().id, true)
        assertFalse(preferences.notificationDaemon)
    }

    @Test
    fun `the daemon status names the first thing missing`() {
        assertEquals(DaemonStatus.Off, daemonStatus(enabled = false, accessGranted = false, watched = emptySet()))
        assertEquals(DaemonStatus.WaitingForAccess, daemonStatus(true, false, setOf("jago")))
        assertEquals(DaemonStatus.NoApps, daemonStatus(true, true, emptySet()))
        assertEquals(DaemonStatus.Listening, daemonStatus(true, true, setOf("jago")))
    }

    @Test
    fun `emptying the watch list is kept, not reset to the defaults`() {
        val preferences = SakuPreferences(watchedApps = emptySet())
        assertEquals(emptySet(), preferences.watchedApps)
        assertEquals("0 of 8 apps", watchSummary(sampleWatchedApps, preferences.watchedApps))
    }
}
