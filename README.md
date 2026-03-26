# MyPasswordManager

Android password manager sample: PIN lock, Room database, encrypted password storage (Android Keystore–backed AES), biometric unlock, and optional seed entries for demos.

## Requirements

- [Android Studio](https://developer.android.com/studio) (recommended) or compatible IDE with Android Gradle Plugin **8.12.x**
- **JDK 17+** (project targets JVM 11 for app bytecode; Gradle uses your installed JDK)
- Android **SDK** with API **36** (compileSdk); device or emulator with API **26+**

## Open and run

1. Clone the repository.
2. Open the project root in Android Studio and wait for Gradle sync.
3. `local.properties` is **not** in git. Android Studio creates it and sets `sdk.dir` to your SDK path. If you use the command line only, copy `local.properties.example` to `local.properties` and edit `sdk.dir`.
4. Run the `app` configuration on a device or emulator.

### Command line

```bash
./gradlew installDebug
```

(Use `gradlew.bat` on Windows.)

## Demo defaults (not for production)

| Item | Value |
|------|--------|
| **Default master PIN** (first launch) | `1234` — change it under in-app security settings. |
| **Seed entries** | Five fictional rows are inserted **once** when the DB is empty; see `PasswordSeedData.kt`. Plaintext values there are **demo-only** and must not be reused as real passwords. |

After changing seed data in code, clear app data or reinstall to see new seeds (seed flag + existing rows prevent re-insertion).

## Tech stack (high level)

- Kotlin, Material 3, Room + KSP, Coroutines, AndroidX Biometric

Versions are defined in `gradle/libs.versions.toml`.

## Security note

This project is intended for **learning and coursework**. It is not a substitute for a audited password manager. Do not store high-value secrets relying only on this demo.

## License

See [LICENSE](LICENSE).
