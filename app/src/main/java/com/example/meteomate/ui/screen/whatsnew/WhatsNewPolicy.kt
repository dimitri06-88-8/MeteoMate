package com.example.meteomate.ui.screen.whatsnew

// Independent of the public app version: 2.0 can receive a new changelog.
internal const val WHATS_NEW_REVISION = 1

fun shouldShowWhatsNew(
    lastSeenVersionCode: Int,
    currentVersionCode: Int,
    isUpdatedInstall: Boolean,
    lastSeenRevision: Int = 0,
    currentRevision: Int = 0
): Boolean =
    (currentVersionCode > lastSeenVersionCode ||
        (currentVersionCode == lastSeenVersionCode && currentRevision > lastSeenRevision)) &&
        (lastSeenVersionCode > 0 || isUpdatedInstall)
