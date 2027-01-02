# clearsteps

A plain step counter for Android 14 and newer, without ads and without an account. It shows today's
steps and how they compare with your usual day. It has no internet access: your steps stay on your
phone. In 17 languages.

- Terms: [GLOSSARY.md](GLOSSARY.md)
- Decisions: [docs/adr](docs/adr)
- Backup file: [docs/export-format.md](docs/export-format.md)

## Building

Android SDK and JDK 17. In PowerShell:

    .\gradlew.bat assembleDebug testDebugUnitTest
    $env:ANDROID_SERIAL='emulator-5582'; .\gradlew.bat connectedDebugAndroidTest

The device tests expect the emulator's time zone to be Europe/Berlin. For test data see
`app/src/debug/java/eu/clearsteps/app/SeedActivity.kt`. If all of `HealthConnectSourceTest` finds no
steps, turn the write access of the debug app off and on again in Health Connect: without that the
system may leave the app out of its totals. `StoreScreens` draws the pictures for the store and only
runs when asked.

## License

Source-available, not open source. See [LICENSE](LICENSE).
