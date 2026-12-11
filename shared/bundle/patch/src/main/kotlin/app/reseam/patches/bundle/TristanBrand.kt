package app.reseam.patches.bundle

import app.reseam.patch.settings.Brand
import app.reseam.patch.settings.Color
import app.reseam.patch.settings.ColorScheme
import app.reseam.patch.settings.Font
import app.reseam.patch.settings.Logo
import app.reseam.patch.settings.TextStyle
import app.reseam.patch.settings.Typography
import app.reseam.patch.settings.Vector

val tristanBrand =
    Brand(
        name = "Tristan",
        light = Brand.DEFAULT.light,
        dark = Brand.DEFAULT.dark,
        logo = Logo(light = vector("/brand/logo-light.svg"), dark = vector("/brand/logo-dark.svg")),
        font = Font(resource("/brand/InterVariable.ttf").readBytes()),
        typography =
            Typography(
                headlineSmall = TextStyle(size = 24f, lineHeight = 32f, weight = 600, tracking = -0.48f),
                titleLarge = TextStyle(size = 22f, lineHeight = 28f, weight = 600, tracking = -0.22f),
                titleMedium = TextStyle(size = 16f, lineHeight = 24f, weight = 600),
                bodyLarge = TextStyle(size = 16f, lineHeight = 24f, weight = 400),
                bodyMedium = TextStyle(size = 14f, lineHeight = 20f, weight = 400),
                labelLarge = TextStyle(size = 14f, lineHeight = 20f, weight = 500),
                labelMedium = TextStyle(size = 12f, lineHeight = 16f, weight = 500),
            ),
    )

private object Files

internal fun resource(path: String) =
    Files::class.java.getResource(path) ?: error("$path is missing from the bundle's patch jar")

internal fun vector(path: String) = Vector.svg(resource(path).readText())