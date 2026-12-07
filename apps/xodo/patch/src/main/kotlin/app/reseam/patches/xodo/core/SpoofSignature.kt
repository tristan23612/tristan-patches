package app.reseam.patches.xodo.core

import app.reseam.patch.alwaysReturn
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patches.xodo.XodoPatchStrings

@Suppress("unused")
val spoofSignature = patch(XodoPatchStrings.spoofSignature) {
    description(XodoPatchStrings.spoofSignatureDescription)
    compatibleWith(XODO)

    execute {
        method("signature check method") {
            strings("completeReaderMainActivity")
        }.alwaysReturn()
    }
}