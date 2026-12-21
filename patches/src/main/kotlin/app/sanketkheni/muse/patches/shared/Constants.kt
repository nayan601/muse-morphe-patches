package app.sanketkheni.muse.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    const val LOG_TAG = "MuseMorphe"

    val COMPATIBILITY_MUSE = Compatibility(
        name = "Muse",
        packageName = "com.facebook.aura",
        description = "Meta Muse",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x0081FB,
        targets = listOf(
            // The patches locate the targets structurally, so they are not tied to a version.
            AppTarget(
                version = null,
                description = "Any version (structural matching tested on 21.0.0.12.138)",
            ),
        ),
    )
}
