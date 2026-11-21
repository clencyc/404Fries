# Copilot instructions

## Project shape

- This is a single-module Android app (`:app`) built with Kotlin, Jetpack Compose, Material 3, and Navigation Compose. Dependencies and plugin versions are managed through `gradle/libs.versions.toml` where possible.
- The source packages are organized by responsibility: `core` contains app-wide infrastructure/design system/navigation, while `data`, `domain`, and `presentation` contain feature and Clean Architecture layers. The intended dependency direction is presentation → domain → data; keep feature behavior out of core infrastructure.
- App startup is `MtaaniApp` (Koin) → `MainActivity` (splash and theme) → `AppNavHost`. `SessionViewModel` exposes Supabase Auth session status; `AppNavHost` chooses the authenticated or unauthenticated graph.
- Supabase is configured in `core/di/SupabaseModule.kt`, which installs Auth and Postgrest and provides the client through Koin. Keep Supabase URL/key configuration in local Gradle properties (`supabase.url`, `supabase.key` in `local.properties`); do not put project secrets in source control or expose service-role credentials to Android.
- Auth routes are declared in `core/navigation/RoleNavGraph.kt`. The current unauthenticated flow starts at the welcome screen, then collects email, phone, verifies a Supabase SMS OTP, and collects a delivery location. Onboarding temporarily keeps email/phone in the auth graph's `SavedStateHandle`; profile persistence uses the authenticated user's ID and the `profiles` table.
- Shared Compose colors, typography, shapes, and spacing live in `core/designsystem`. Prefer `MtaaniTheme` and `MtaaniTokens` over duplicating app-wide styling values.
- `README.md` describes an intended broader auth/role/location flow and includes a completion checklist; it is not a precise inventory of implemented behavior. Check the actual route graph and non-empty source before assuming a listed feature exists. Several package files are placeholders.

## Build, test, and lint

Run commands from the repository root with the Gradle wrapper:

```bash
./gradlew :app:assembleDebug
./gradlew :app:compileDebugKotlin
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

Run one unit-test class with Gradle's `--tests` filter, for example:

```bash
./gradlew :app:testDebugUnitTest --tests 'com.mtaani.app.ExampleUnitTest'
```

The Android Gradle configuration requires `local.properties` to define `supabase.url` and `supabase.key`; Gradle configuration fails if either is missing. Do not copy their values into documentation or logs.

## Codebase conventions

- Add navigation destinations as route constants and register them in the appropriate `NavGraphBuilder` graph. Preserve the current auth nested graph and use its shared back-stack entry for onboarding values that must survive screen navigation.
- Use the existing Supabase Kotlin client from Koin for Auth and Postgrest calls. Phone numbers sent to Supabase Auth should be E.164 formatted. OTP generation and verification belong to Supabase Auth; the SMS hook is only the provider-delivery integration.
- Profile writes use the authenticated user's UUID as `profiles.id` and Postgrest upsert conflict key `id`. The backend table must enforce owner-scoped Row Level Security; never use a service-role key from the app.
- Keep shared UI components and tokens in the design system; feature-specific screens belong under `presentation/<role-or-feature>`.
- Existing source packages include both `com.mtaani.app` and legacy/test package paths under `com.fries404.app`. Follow the package of the code being changed and avoid broad package moves unless explicitly requested.
