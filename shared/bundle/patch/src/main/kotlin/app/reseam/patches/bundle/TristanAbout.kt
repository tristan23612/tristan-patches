package app.reseam.patches.bundle

import app.reseam.bundle.settings.BundleStrings
import app.reseam.patch.settings.About
import app.reseam.patch.settings.Link
import app.reseam.patch.settings.Vector

val tristanAbout =
    About(
        actions = listOf(
            Link(BundleStrings.bundleGithubSourceCode, "https://github.com/tristan23612/tristan-patches", Vector.lucide("square-code")),
            Link(BundleStrings.bundleApkUpdate, "https://github.com/tristan23612/reseam-patches-dcinside-prebuilt/releases/latest", Vector.lucide("download")),
        )
    )