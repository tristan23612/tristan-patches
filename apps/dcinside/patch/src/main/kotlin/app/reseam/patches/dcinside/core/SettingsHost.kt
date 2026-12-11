package app.reseam.patches.dcinside.core

import app.reseam.patch.settings.settingsHost
import app.reseam.patches.bundle.tristanAbout
import app.reseam.patches.bundle.tristanBrand

val dcinsideSettings = settingsHost("dcinside") {
    compatibleWith(DCINSIDE)
    brand(tristanBrand)
    about(tristanAbout)
}