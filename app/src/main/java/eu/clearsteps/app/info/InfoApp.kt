package eu.clearsteps.app.info

import eu.clearsteps.app.R

/** What the shared info page (InfoScreen.kt) shows about this app. */
val ThisApp = InfoApp(
    name = "clearsteps",
    icon = R.drawable.ic_launcher_foreground,
    websiteLanguages = setOf(
        "en", "de", "ar", "es", "fr", "hi", "id", "it", "nl", "pl", "pt-br", "ru", "sl", "tr", "uk", "zh-hans", "zh-hant",
    ),
    // From `gradlew :app:dependencies --configuration releaseRuntimeClasspath`.
    libraries = listOf(
        InfoLibrary("Jetpack Compose, Material 3", Apache2),
        InfoLibrary("AndroidX (Activity, Core, DataStore, Lifecycle, Navigation, Room, SQLite, Window)", Apache2),
        InfoLibrary("Kotlin Standard Library, kotlinx.coroutines, kotlinx.serialization", Apache2),
        InfoLibrary("Guava ListenableFuture, Okio, JSpecify", Apache2),
        InfoLibrary("Protocol Buffers (AndroidX DataStore)", Protobuf),
    ),
)
