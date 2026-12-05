# Battery Health (Android · Kotlin · Jetpack Compose · Material 3)

minSdk 28 (Android 9) · targetSdk / compileSdk 35 (Android 15)

## Build

```bash
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk  (debug-key signed)
./gradlew assembleDebug
```

Or open the folder in Android Studio (Ladybug or newer, JDK 17) and sync.
Create `local.properties` with `sdk.dir=/path/to/Android/sdk` if Android Studio doesn't do it for you.

## Opening the app (there is NO launcher icon)

* Settings → Apps → Battery Health → **Additional settings in the app**  (`APPLICATION_PREFERENCES`)
* Accessibility button shortcut: Settings → Accessibility → Battery Health → enable shortcut,
  then tap the Accessibility button (nav bar or floating button).
  On Android 13+ sideloaded apps first need *App info → ⋮ → Allow restricted settings*.
* From Android Studio: Run configuration → Launch Options → *Nothing*, or
  `adb shell am start -n com.batteryhealth.app/.MainActivity`

## Shizuku

Install & start Shizuku, open the app, tap **Sync now**, grant permission. Commands run only on that tap:

1. `dumpsys batterystats` → `Capacity:` (design) + `Last learned battery capacity:` (current full)
2. fallback: `/sys/class/power_supply/{battery,bms}/charge_full[_design]`, `dumpsys battery` → `mSavedBatteryAsoc`
   (values > 100,000 are µAh and divided by 1,000)
3. cycle count: `dumpsys battery` (`cycle_count`) → `dumpsys batterystats` → sysfs `cycle_count` → `mSavedBatteryUsage`;
   otherwise shown as **Not exposed by device**
4. Maximum capacity % = learned / design × 100

Results + a timestamped history entry are saved in SharedPreferences, so you can stop Shizuku immediately.

## Zero background work

No background services, WorkManager, notifications or receivers. `BatteryShortcutService` declares no event
types and `canRetrieveWindowContent=false`; it only reacts to the Accessibility button click.

## Structure

```
app/src/main/java/com/batteryhealth/app/
  MainActivity.kt · BatteryShortcutService.kt · BatteryViewModel.kt
  data/  BatteryModels · BatteryParser · BatteryRepository · ShizukuShell
  ui/    BatteryHealthScreen · LearnMoreScreen · HealthChart · SettingsComponents · theme/Theme.kt
```

Before publishing, replace the debug `signingConfig` in `app/build.gradle.kts` with your own release keystore.
