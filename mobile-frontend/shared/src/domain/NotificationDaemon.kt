package sjrah.saku.domain

/**
 * One app the mobile daemon can read notifications from.
 *
 * [packageName] is the Android application id the listener filters on: the daemon never reads a
 * notification it cannot attribute to a package the user switched on, which is also what keeps the
 * consent list honest — switching an app off is switching its notifications off.
 */
data class WatchedApp(
    val id: String,
    val name: String,
    val packageName: String,
    val kind: String,
    /**
     * Pre-ticked the first time the daemon is turned on: the apps behind the pockets Saku already
     * tracks. The rest of the list is offered, not assumed.
     */
    val suggested: Boolean = false,
)

/** The banking and e-wallet apps the daemon knows how to parse, in the order Settings lists them. */
val sampleWatchedApps = listOf(
    WatchedApp("jago", "Bank Jago", "com.jago.digitalbanking", "Bank", suggested = true),
    WatchedApp("bca", "BCA mobile", "com.bca", "Bank", suggested = true),
    WatchedApp("mandiri", "Livin' by Mandiri", "id.bmri.livin", "Bank"),
    WatchedApp("bni", "BNI Mobile", "src.com.bni", "Bank"),
    WatchedApp("gopay", "GoPay", "com.gojek.gopay", "E-wallet", suggested = true),
    WatchedApp("dana", "DANA", "id.dana", "E-wallet"),
    WatchedApp("ovo", "OVO", "id.co.ovo", "E-wallet"),
    WatchedApp("shopeepay", "ShopeePay", "com.shopeepay.android", "E-wallet"),
)

/** What a first run watches without asking: the apps whose pockets already exist in the app. */
val defaultWatchedAppIds: Set<String> = sampleWatchedApps.filter { it.suggested }.map { it.id }.toSet()

/**
 * How many of [apps] are switched on — the count both the summary line and the localized template
 * fill in, so the two can never disagree about what the row watches.
 *
 * Ids in [watched] that are not in [apps] are ignored: a user can uninstall an app between sessions,
 * and the row should not claim to watch something the device no longer has.
 */
fun watchCount(apps: List<WatchedApp>, watched: Set<String>): Int = apps.count { it.id in watched }

/**
 * The count line the settings row shows — `3 of 8 apps`.
 */
fun watchSummary(apps: List<WatchedApp>, watched: Set<String>): String {
    val count = watchCount(apps, watched)
    return "$count of ${apps.size} apps"
}

/** What the daemon's status dot and line say right now. */
enum class DaemonStatus {
    Off,
    WaitingForAccess,
    NoApps,
    Listening,
}

/** The status read: consent first, then whether any app is actually allowed. */
fun daemonStatus(enabled: Boolean, accessGranted: Boolean, watched: Set<String>): DaemonStatus = when {
    !enabled -> DaemonStatus.Off
    !accessGranted -> DaemonStatus.WaitingForAccess
    watched.isEmpty() -> DaemonStatus.NoApps
    else -> DaemonStatus.Listening
}
