# clearsteps

A plain step counter for Android 14 and newer, without ads and without an account. It shows today's
steps and how they compare with your usual day. Version 1.0 has no internet access: your steps stay
on your phone.

- Terms: [GLOSSARY.md](GLOSSARY.md)
- Decisions: [docs/adr](docs/adr)
- Backup file: [docs/export-format.md](docs/export-format.md)

## Building

Android SDK and JDK 17. In PowerShell:

    .\gradlew.bat assembleDebug testDebugUnitTest
    $env:ANDROID_SERIAL='emulator-5582'; .\gradlew.bat connectedDebugAndroidTest

The device tests expect the emulator's time zone to be Europe/Berlin. For test data see
`app/src/debug/java/eu/clearsteps/app/SeedActivity.kt`.

## License

Source-available, not open source. See [LICENSE](LICENSE).
