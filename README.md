# Mtaani Auth Flow

## Goal

Finish the authentication and onboarding flow today using Supabase Auth and Koin.

## Target flow

```text
Splash
  ↓
Observe Supabase session
  ↓
No session → Login
  ↓
Phone login → OTP verification
  ↓
Authenticated but incomplete profile → Role selection
  ↓
Location not granted → Location permission
  ↓
Customer → customer/home
Vendor → vendor/orders
Rider → rider/deliveries
```

## Files to finish

### App startup and dependency injection

```text
app/src/main/java/com/mtaani/app/
├── MainActivity.kt                         EDIT
├── MtaaniApp.kt                            KEEP / verify Koin startup
│
├── core/
│   ├── di/
│   │   ├── SupabaseModule.kt                EDIT
│   │   ├── Modules.kt                       EDIT
│   │   ├── dataModule.kt                    EDIT
│   │   ├── domainModule.kt                  EDIT
│   │   └── presentationModule.kt            EDIT
│   │
│   ├── navigation/
│   │   ├── AppRoute.kt                      IMPLEMENT
│   │   ├── AppNavHost.kt                    IMPLEMENT
│   │   ├── AuthNavGraph.kt                  IMPLEMENT
│   │   └── RoleNavGraph.kt                  IMPLEMENT
│   │
│   └── util/
│       ├── AppResult.kt                     IMPLEMENT
│       ├── AppError.kt                      IMPLEMENT
│       └── UiText.kt                        IMPLEMENT
```

`MainActivity.kt` should render `AppNavHost()` inside `MtaaniTheme` instead of the temporary `TodoList()` screen.

### Domain authentication layer

```text
domain/
├── model/
│   ├── UserRole.kt                          IMPLEMENT
│   ├── AuthSession.kt                       NEW
│   └── User.kt                              NEW
│
├── repository/
│   └── AuthRepository.kt                    IMPLEMENT
│
└── usecase/auth/
    ├── ObserveSessionUseCase.kt             IMPLEMENT
    ├── SignInUseCase.kt                     IMPLEMENT
    ├── SignOutUseCase.kt                    NEW
    ├── SendPhoneOtpUseCase.kt               NEW
    ├── VerifyPhoneOtpUseCase.kt             NEW
    └── SaveUserRoleUseCase.kt               NEW
```

### Supabase data layer

```text
data/
├── remote/
│   ├── AuthRemoteDataSource.kt              NEW
│   └── dto/
│       ├── AuthSessionDto.kt                 NEW
│       └── UserProfileDto.kt                 NEW
│
└── repository/
    └── AuthRepositoryImpl.kt                IMPLEMENT
```

Add Supabase Auth to `app/build.gradle.kts`:

```kotlin
implementation("io.github.jan-tennert.supabase:auth-kt:3.2.6")
```

Update `SupabaseModule.kt` to install both `Auth` and `Postgrest`.

### Auth presentation screens

```text
presentation/
├── auth/
│   ├── navigation/
│   │   └── AuthNavGraph.kt                  IMPLEMENT
│   │
│   ├── login/
│   │   ├── LoginScreen.kt                   IMPLEMENT
│   │   ├── LoginViewModel.kt                IMPLEMENT
│   │   ├── LoginUiState.kt                  IMPLEMENT
│   │   ├── LoginUiEvent.kt                  IMPLEMENT
│   │   └── di/viewModelModule.kt            IMPLEMENT
│   │
│   ├── phone/
│   │   ├── PhoneAuthScreen.kt               NEW
│   │   ├── PhoneAuthViewModel.kt            NEW
│   │   └── PhoneAuthUiState.kt              NEW
│   │
│   ├── otp/
│   │   ├── OtpScreen.kt                     NEW
│   │   ├── OtpViewModel.kt                  NEW
│   │   └── OtpUiState.kt                    NEW
│   │
│   ├── location/
│   │   ├── LocationPermissionScreen.kt      NEW
│   │   └── LocationPermissionViewModel.kt   NEW
│   │
│   └── role/
│       ├── RoleSelectionScreen.kt           NEW
│       └── RoleSelectionViewModel.kt        NEW
│
└── common/
    ├── LoadingState.kt                      IMPLEMENT
    ├── ErrorState.kt                        IMPLEMENT
    └── UiText.kt                            IMPLEMENT
```

### Android configuration

Update:

```text
app/src/main/AndroidManifest.xml
app/src/main/res/values/strings.xml
app/src/main/res/values/themes.xml
```

Add location permissions if location is part of onboarding:

```xml
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
```

### Tests

```text
app/src/test/java/com/mtaani/app/
├── domain/usecase/auth/
│   ├── SignInUseCaseTest.kt
│   ├── ObserveSessionUseCaseTest.kt
│   ├── SendPhoneOtpUseCaseTest.kt
│   └── VerifyPhoneOtpUseCaseTest.kt
│
├── data/repository/
│   └── AuthRepositoryImplTest.kt
│
└── presentation/auth/
    ├── LoginViewModelTest.kt
    ├── PhoneAuthViewModelTest.kt
    └── OtpViewModelTest.kt
```

## Completion checklist

- [ ] Supabase Auth is installed and configured.
- [ ] Koin provides the Supabase client and auth dependencies.
- [ ] Session state is observed on app startup.
- [ ] Login works.
- [ ] Phone OTP works.
- [ ] Role selection is persisted.
- [ ] Location permission is requested during onboarding.
- [ ] Users are routed to the correct role flow.
- [ ] Sign-out clears the session and returns to login.
- [ ] Auth unit tests pass.
- [ ] `./gradlew :app:assembleDebug` passes.
