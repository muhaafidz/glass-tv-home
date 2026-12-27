# Glass TV 8.0 · Android TV release candidate

**Private testing only.** This branch builds 8.0.0-rc9. The published download, updater feed and TV installation scripts still point at the earlier public release. There are no changes to webOS. No paid product has been published.

## Which build to try

| | Glass TV Studio | Glass TV Home |
|---|---|---|
| Package | com.gathin.tvhome.studio | com.gathin.tvhome |
| Recommended use | Offline, paid download candidate | Full-featured sideload testing |
| Home screens | Lautan, Petak, Ufuk, Rimba, Kaca, Senyap, Angkasa, Warisan | Lautan, Petak, Ufuk, Rimba, Kaca, Senyap, Angkasa, Warisan, Tenang, Sorot |
| Apps | Installed TV apps exposing a Leanback launch activity | Existing app discovery, profiles and locks |
| Local services | Clock and date | Includes network weather, prayer, daily reading and device tools |
| Distribution | Standalone APK for tests and unsigned AAB for release preparation | Test APK or companion installer 1.2.0-rc9 |
| Android | TV with Android 8 or later, targets API 36 | Android 8 or later, targets API 34 |

Use Studio to try the design alongside an existing installation. Open it from Apps and leave default Home unchanged for the first test. Some manufacturers restrict launcher selection. If the TV supports it, use **Settings → Default home** to choose a launcher. Select the previous launcher again before removing Studio. Android settings names vary by device. Avoid disabling the original launcher. If the default picker is unavailable, open Studio as an app.

**Signing matters.** Local test builds have a different certificate from the public 7.0.0 APKs. An in-place upgrade of a public installation will fail. Keep the existing app and its data. Use a separate test device for the full build. The installer embeds the full launcher only.

## Getting around

1. On first launch choose English, Bahasa Melayu or Bahasa Indonesia. Move up and down to preview a layout and press OK. Choose reduced motion if desired and start. The full build offers optional town selection. Back revisits the previous step. Skip keeps current preferences.
2. Lautan uses an illustrated manta ray and an angled vertical list. Petak uses a clock and a three-column grid. Ufuk puts six shortcuts in a horizontal dock below a sunset. Press Left or Right to move across the dock and through pages in All apps. Rimba has three rows of two shortcuts beside a forest scene. Use Up and Down for rows and Left and Right for columns. Each of the eight shared layouts remembers its own colour. There are five palettes per layout.
3. Hold OK on an app for **Pin to favourites, Move, Hide from Home, App info** or Cancel. Pin stars are optional. The default is four favourites. Confirm before replacing the last one. Move reorders apps inside the selected group. Unpinning may leave an app visible as a suggestion. With fewer favourites than the selected capacity, the eight shared layouts fill remaining spaces from the other apps.
4. Choose **Settings → My apps** for the full list. Restore a hidden app from **My apps → Restore hidden apps** in Home or **Hidden apps** in Studio. Hiding an icon does not uninstall an app. Child Mode has independent restrictions and Home requires its PIN to manage apps while active. App order is shared on the TV. Each edition keeps its own data.
5. In all eight shared layouts, press Menu or move up from the first row to the top-right control and press OK. Use All apps to browse beyond the shortcuts. Back returns to the shortcuts. Studio only shows apps with a TV launch activity.
6. Select **Settings → Run setup again** in Studio. In Home open **Appearance → Run setup again**. Existing Home installations with launch history skip first-run setup. Fixed layouts hide grid size, compact layout and wallpaper controls. Daily reading moves to the quick menu if enabled.

## RC9 · Quick settings and graphics

Hold Menu for at least half a second and release to open **Home shortcuts**. On remotes without this key, open **Settings → Features → Home shortcuts**. Home requires the existing PIN in Child Mode. Select a row and move through the choices to preview them with sample tiles. OK saves one choice. Back cancels the current choice.

**Adaptive tint** adds the focused app’s colour to the background in the eight shared themes. Tenang and Sorot retain their own ambient effects. Minimal mode and Senyap suppress favourite stars. A pin badge keeps stars visible in the banner and icon presentations on other shared themes.

| Graphics mode | Behaviour |
|---|---|
| Standard | Up to 6 MiB of cached app artwork. Banners up to 420 px, icons up to 192 px. |
| Low memory | Up to 2 MiB of cached app artwork. Banners up to 288 px, icons up to 128 px. Pauses focus glow and adaptive tint. |
| Safe graphics | Uses the low memory budget, substitutes initials for app artwork and pauses automatic startup launch. Return to Standard or Low memory to restore saved preferences. |

Artwork budgets also stay within one sixteenth of the app heap. They cover the app artwork cache only. Android reports whether the device is low RAM. RC9 defaults to Low memory on such devices and on devices with a memory class of 128 MiB or less. The user can override this. Safe graphics is a manual troubleshooting option available from the running launcher.

RC9 uses version codes 88 for the two launchers and 13 for the installer. Upgrade over matching RC8 test builds. Public update channels remain unchanged.

## RC8 · Home shortcuts

Open **Settings → Features → Home shortcuts** in either edition. Preferences apply across themes in the same edition. RC7 upgrades start with four slots, default artwork, visible pin stars and focus glow off. RC8 uses version codes 87 for both launchers and 12 for the installer.

| Control | What changes |
|---|---|
| Favourites | Choose 4, 6, 8 or 12. Reducing capacity keeps extra pins saved. Increase it to restore them. Suggestions fill available slots. |
| Artwork | Default preserves each edition’s previous artwork. Banners uses the app’s TV banner where available, with an icon fallback. Icons only loads app icons and hides app labels. Initials and monochrome preferences still apply. |
| Pin stars | Show or hide favourite marks without changing the saved order. Minimal mode and Senyap hide the marks on Home. |
| Focus glow | Adds a soft highlight sampled from installed artwork. Neutral or missing artwork uses the theme accent. |

The eight shared themes show four shortcuts per page, with **All apps** and **Settings** on each page. In a dock, continue Right past the fourth app to reach the next group. Press Down to reach All apps. In other arrangements move Down past the last row. Page and channel keys also switch groups where Android forwards them. Back from All apps returns to the originating group. The library still uses six apps per page.

Tenang and Sorot keep their scrolling grids and configured column counts. Additional pins appear first in subsequent rows. These two grids already use TV banners by default. The launcher reads artwork locally and has no bundled streaming service logos.

## RC7 · Browsing larger libraries

By default the first four apps are shortcuts. All eight shared themes use **All apps** to show the entire visible library, six apps at a time. The number on the shortcut counts visible apps, including favourites. The library header shows the current page and total pages. The footer tracks the selected app. Tenang and Sorot keep their scrolling grids.

- Press OK on **All apps** and keep moving down through rows, or right through a horizontal dock. Back returns to the shortcut.
- Page Up and Page Down or Channel Up and Channel Down jump a page if Android forwards those keys.
- Hold OK on **All apps** to browse alphabetically. Above 36 apps, pick a starting letter first if there are multiple groups. Numbers and symbols use **#**. Select an app to focus it in the library and press OK to launch. The picker leaves manual order intact.
- Installed apps appear automatically if they are visible to the current profile and expose a supported launch activity. Studio shows Android TV activities. Hidden, disabled, restricted and phone-only apps may be absent.
- RC7 uses version codes 86 for both launchers and 11 for the installer. Install only over matching test builds. No app data reset is required.

## RC6 themes and upgrade

Install the matching test APK over RC5. Both launchers use version code 85 and the installer uses 10. Existing choices carry over.

| Theme | Artwork | Default app layout |
|---|---|---|
| Kaca | Translucent tiles over pastel ribbons | Grid |
| Senyap | Black with a centered clock in dock mode. Favourite names appear on focus and labels remain visible in All apps. | Dock |
| Angkasa | Ringed planet and star field | Dock |
| Warisan | Gold floral and diamond motifs inspired by songket | Two columns |

Choose one of these four in **Layout**. Each has five colours and remembers its own arrangement. Open **Settings → App layout** in Studio or **Settings → Appearance → App layout** in Home. Preview a choice, press OK to save or Back to cancel. Choose Default to restore the theme’s original arrangement. Close Home settings to apply changes. In Home these choices follow the active profile. Senyap always hides the brand and pin marks on the home screen.

## RC5 changes and upgrade notes

- RC5 uses version code 84 in both launchers and 9 in the installer. Use the same test signing identity for RC4 upgrades. Leave your existing public installation intact.
- **Re-select the startup app once after upgrading from RC4.** RC5 records the installation time to avoid opening a different installation without confirmation. Re-select after uninstalling and reinstalling an app. Other feature choices carry over.
- Missing apps no longer erase pins, order, hidden status or folder choices. The first available pins fill the selected capacity. If a previous favourite returns, the visible stars may change. **Settings → Features → Forget missing app** lets you explicitly remove one unavailable component and its saved choices. Only do this after confirming permanent removal.
- Home and Studio discover apps on background workers. Artwork is loaded on demand, bounded in size and cached against a memory budget. On a cold launch a label may appear before its artwork. The Home grid waits at most 350 ms for its initial layout before allowing an incomplete frame. This is a drawing delay limit, not a startup benchmark.
- Studio supports the Android 13+ Back callback in addition to older remote keys. Folder cancellation and settings return paths have been revised. Use the dedicated Studio preview images for offline demos. They still contain sample apps.
- **Home** no longer tries to change screen timeouts, screensaver, accessibility or notification access automatically. Existing TV settings remain in place. Review optional services under **Remote & Home**. The TV decides which controls are available. Both profile pickers use the same Child Mode checks. A parent PIN is required to switch out of Child Mode. Restrictions apply only inside this launcher.
- **Home** reuses the weather detail cache for Home. Weather and air quality expire independently after 30 minutes. Widgets change visibility. Online services controls network access. Keep Home private pending service licensing and distribution review. Navigation feedback uses TV system effects with the previous mute preference preserved. The reminder chime fallback uses the TV notification tone.
- **Installer** keeps Android 7 support for the companion by using the platform Base64 API. The launcher target device still needs Android 8 or later.

## Optional features

Open **Settings → Features** in either edition. Minimal mode, folders, icon styling and startup launch start off. They apply across layouts in the same edition.

- **Minimal mode** hides favourite stars, the Home brand and navigation hints on the eight shared layouts. The library keeps its page information. Tenang and Sorot hide the greeting and favourite marks. Sorot also hides its remote hint. App names, Settings and saved favourites remain available.
- **Folders** keeps All apps one press away. Open All apps and move up from the first row to the Folders button. On Tenang and Sorot use the top bar, press Menu or choose **Settings → My apps → Folders**. Hold OK on an app and choose Folders to create a group or change membership. Select Folders again in Features to edit groups or turn them off. Membership survives turning the feature off. Hidden apps stay out of folder lists. Deleting a folder leaves the apps installed.
- **App icons** offers Monochrome and Themed initials. Hold OK on an app and choose Icon style to make an exception. Choose Follow theme to remove the exception. Selecting Original globally suspends all overrides.
- **Startup app** uses the first eligible Home visit after a reboot. Select Off to disable. The TV must expose Android’s boot counter and make Glass TV the default launcher. Opening Glass TV from Apps alone does not trigger it. If the app is missing, RC5 briefly checks again while the launcher stays in focus. Interaction or leaving the launcher cancels the pending launch. It saves the attempt before opening the app, skips missing or hidden apps and skips Home Child Mode. It adds no service, permission or boot receiver. Standby usually does not reboot a TV.
- **Reset features** asks for confirmation and clears folder membership, styles and startup choices. It resets shortcut preferences to their defaults. Pins, app order, hidden apps and the selected layout stay intact.

## Earlier RC3 changes for testers

- RC3 test APKs use the same local test certificate as RC2. Install only over a matching test build. Studio imports RC2's ambiguous group of four as suggestions in the previous order. Pin the ones you actually want to keep. Home keeps the previous manually arranged order underneath its new favourites.
- In **Studio → Layout** or **Colour**, browse the small illustration with the remote. OK commits and Back cancels. The previous row stays selected. In **Home → Appearance**, choose a preview, then close Settings to apply the new theme. Miniatures are representative. Installed app logos vary by device.
- **Home → Local services → Online services** defaults to off, including on upgrade. Enable it to allow location-based weather, air quality, prayer and reading requests, update checks, media downloads and user-initiated transfers. Weather uses selected or default coordinates. Disabling widgets only hides those widgets. Disabling online services blocks new launcher requests. Previously cached data may remain and an in-progress request may finish. Other apps and Android can still use the network.
- Weather and air quality have separate observation times. The dashboard dates the last good forecast. A dash indicates unavailable data. Studio remains offline and does not include those services.
- Pair phone uploads with the current QR code. Closing the dialog ends that session. The link grants access to the corresponding transfer page, including photo management on the wallpaper page. Use only on trusted private Wi-Fi. HTTP does not encrypt traffic. Keep the QR and URL private.

### Manual RC9 checks still required

| Scenario | Expected result |
|---|---|
| Upgrade from RC4 | Confirm pins, hidden apps, folders and icon overrides persist. Startup requests reselection. |
| Package update with a temporarily missing favourite | Confirm stars, hidden status and order recover. Fill the available slot without displacing a visible favourite. Reinstall the startup app and check reselection. |
| Child profiles in Home | Try both profile pickers. Check enrollment, locked and hidden apps, profile editing, PIN cancellation and switching to an adult profile. |
| System settings in Home | Record TV sleep, screensaver, accessibility and notification access before opening. Check they remain unchanged through setup, Skip and reboot. |
| Back on API 36 | Walk back through setup, library pages, folder editors and settings with a remote. Verify focus and fallback launcher recovery. |
| Folders, locks and app changes | Add two apps. Hide one and lock the other in Home Child Mode. Confirm hidden apps disappear and locked apps require the PIN. Disable and re-enable folders. |
| Icon overrides | Set initials, override one app with Original, scroll, switch layout and reboot. Restore Original globally and check recycled tiles for stale filters. |
| Startup app on a supported TV | Reboot with Glass TV as default. Return Home repeatedly and restart the launcher process. Verify one launch only. Repeat with the app hidden, with Child Mode active and with a different default. Expect zero launches. |
| Upgrade from RC2 with four Studio suggestions | Order retained, no implicit stars. Pin one, install another app and reboot. Only the explicit choice is starred. |
| Long OK in every layout | Same actions. Back cancels. Reorder favourites independently. The next pin after reaching capacity asks before replacement. |
| Hide and restore all available apps | Settings remains reachable without a Menu key. No hidden app overrides a Child Mode restriction. |
| Return from a page-two app while another package changes | Focus follows the selected component if it still exists. Check remotes with repeat enabled. |
| Offline setup, Skip and reboot | Verify no outbound launcher HTTP requests. Enable services, revoke and verify no new requests. |
| Weather provider fails or responds partially | Independently check stamps, missing values, location changes and stale readings. |
| Phone pairing | Check a valid transfer on a private network, then close the dialog. Confirm previous pairing expires and incomplete transfers leave no installed image. |

## Store copy for Studio

**Glass TV Studio**

*Eight TV themes, up to twelve favourite apps and a home screen that works offline.*

Explore the stars with Angkasa, try the gold patterns of Warisan or keep the room dark with Senyap. Pick a colour, pin the apps your household uses most and reach the rest from All apps. Everything works with a directional remote. Reduce motion for gentler navigation. Group your apps in folders, choose matching initials or hide extra hints with Minimal mode.

Studio runs offline and has no ads, subscriptions or account sign-in. It launches TV apps already installed on your device. Streaming services, content and subscriptions are separate. Some TVs allow you to choose Studio as your default home. On others, launch it from Apps.

**Suggested offer** — test one upfront price with a small group of households. Use store purchase and reinstall controls. There is no in-app billing, licence server or entitlement enforcement in this build. The source remains under its existing licences. Validate willingness to pay before setting a public price. Track setup completion, time to open a favourite and requests for help in observed tests with consent.

### Studio privacy draft

Glass TV Studio reads the names, icons and launch identifiers of installed Android TV apps to display and open them. It saves favourite, hidden and ordered app identifiers, language, layout, colour, motion and setup choices locally. Optional features can also store folder names, membership, icon choices, a startup app identifier, its installation timestamp and the last recorded Android boot count on the device. Studio has no Internet permission, ads, analytics or developer account system. Its code sends no app list or preferences off the device. Clearing Studio storage or uninstalling removes its saved choices. Android, the store and apps opened from Studio have their own data practices.

Before publishing, add the actual seller identity, privacy contact, effective date and support URL, host the reviewed notice and complete store declarations. This draft applies only to Studio. Home has network services and different data flows.

## Build and checks

Use JDK 17, SDK platforms 34 and 36 and build tools 34.0.0. The pinned AGP 8.5.2 warns that its tested range ends at SDK 34. Validate an AGP upgrade before submitting Studio. Run from the repository root.

```sh
CLEANYOURTV_STRICT=1 python3 -m unittest discover -s tests
cd launcher
bash gradlew --no-daemon -Pstudio testReleaseUnitTest lintRelease assembleRelease :studio:bundleRelease
bash verify-release.sh
unzip -p installer/build/outputs/apk/release/installer-release.apk assets/glass-tv-home.apk | cmp - app/build/outputs/apk/release/app-release.apk
bash gradlew -Psnapshots :app:verifyPaparazziDebug --tests '*.DeckSnapshots' --tests '*.ShortcutSnapshots' --tests '*.HdSnapshots' --tests '*.UhdSnapshots'
```

The Studio release bundle is generated at `launcher/studio/build/outputs/bundle/release/studio-release.aab`. Protect the upload key and sign a final bundle with Android Studio or jarsigner. Enrol the intended package in Play App Signing and use the internal track first. Studio builds separately from the Home distribution signing policy. Increment the version code for subsequent uploads. Home needs its original signing identity to upgrade existing installs. See `launcher/signing.gradle`.

## Before taking payment

- [ ] Confirm rights to the Glass TV name and artwork, retain MIT and Outfit OFL notices and complete a dependency and store policy review. The new artwork uses original geometry. Do not market it with game branding.
- [ ] Verify cold start, first-run Back and Skip, reboot, focus restoration, app launch and return, long OK, removal of pinned apps, empty app list, 1–3 apps, 7+ apps and long labels on real remotes. Include a remote without a Menu button.
- [ ] Check all three languages, 12/24-hour clocks, reduced motion, all palettes, overscan and readability at viewing distance on a low-memory 720p TV, a 1080p TV and a 4K device. Measure startup, heap and frame timing on hardware. Test sleep and wake.
- [ ] Verify optional Home assignment and recovery on each advertised model. Test purchase, reinstall, signed upgrade and refund through the intended store. Publish support terms, device limits, privacy information and authentic device screenshots. Review the proposed icon, TV banner and feature art in `launcher/studio/branding`. Native previews in this repo use sample data.
- [ ] Keep Home and the installer out of the Studio listing. Confirm commercial rights for network services and media. Review phone pairing, updates, privileged actions and signing separately before selling Home. See [RC9 verification](RC9-VERIFICATION.md).
