# Glass TV Home 7.1 beta 1

This source branch leaves the published 7.0.0 downloads and OTA feed unchanged. The phone installer 1.2 beta 1 now embeds the launcher built from the same source tree.

## Trying the preview

Open Settings → Appearance → Focus layout (Susun atur Fokus) and close settings. The layout preference applies to this TV. Switch it off to restore the previous layout. The existing look, palette and wallpaper selections stay intact.

- Tenang gives the daily verse more width. The prayer card shows the next prayer time and countdown. Select the card for the timetable.
- Lautan aligns the app rows, limits long labels and keeps the full schedule under SOLAT.
- Sorot keeps its prayer strip and puts the app title and controls on a tinted panel. With motion enabled the title settles in 150 ms.

Under Child Mode, set and repeat a new PIN before enabling restrictions. Return to the switch or child profile after saving. Existing credentials migrate on successful verification. Owners who used the legacy default should change it immediately. Five failed attempts trigger a 30-second wait. PIN verification needs the local Android Keystore. There is no remote reset. These controls apply to launcher actions only.

## Build and signing

Use JDK 17 and Android SDK 34 from the launcher directory.

    ./gradlew testReleaseUnitTest assembleRelease

Local builds use the local Android debug identity unless a signing keystore is configured. Test them on a spare device or emulator. A different certificate cannot replace an existing install. Do not remove a working Home app to work around a signature mismatch.

For distribution, supply GLASS_KEYSTORE, GLASS_KEY_ALIAS, GLASS_STORE_PASSWORD and GLASS_KEY_PASSWORD from private storage. Run the following command.

    ./gradlew -Pdistribution testReleaseUnitTest assembleRelease

The signing check requires the certificate used by both 7.0.0 release artifacts. Keep the original private key out of source control. The original certificate uses an Android Debug subject. Any key rotation requires a separately tested migration, especially on Android 8. Verify the final APKs independently with apksigner and confirm the embedded launcher matches before promotion. Reserve a new, higher version code for the next public update.

The update client accepts the current GitHub launcher URL or its direct raw equivalent and downloads from the fixed raw URL without redirects. It checks the package name, advertised version, currently installed signer and size. It assumes the existing signing identity and HTTPS release feed. It does not support signer rotation or independently signed metadata yet.

## Before rollout

1. Test API 26, a low-memory Android TV and current Google TV. Confirm Home, Back, standby, alarms and the actual default Home handler after a reboot. Keep a working system launcher and a recovery route.
2. Check that ADB location setup works with the shell's DUMP permission and ordinary apps cannot change the zone. Test disabled network access, invalid downloads, a denied Home change and the previous signed install upgrading without data loss.
3. Compare 50 warm returns with 10 and 100 apps. Check TvHome.Perf for unchanged tiles. Verify updates, removals, hidden apps and profile switches refresh the right rows. Measure focus latency, memory and frame timing on hardware.
4. Check all three looks at 720p, 1080p and 4K with Arabic marks, long titles, light palettes, reduced motion, missing prayer data and a photo background. Exercise the settings switch, prayer details and focus restoration with the remote.
5. Confirm enrollment, cancellation, legacy migration, lockout after restart and restricted app launches through the grid, list and recent apps. Test loss of Keystore access on a disposable profile.
