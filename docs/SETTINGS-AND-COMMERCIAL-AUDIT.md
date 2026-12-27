# Glass TV · Settings and commercial readiness

**Recommendation — run a private usability pilot. Defer paid public distribution.** The most defensible product is a Malaysian family TV home screen that puts favourite apps, local prayer times and weather within a few remote presses. Give households the choice to turn the religious content off. A useful first impression is “I can find my apps, read the next prayer and get back to the original Home if needed.”

This review compares the Android 7.1 beta 1 source at e098117 with beta 2. Findings come from tracing settings to their consumers, building both Android modules, reviewing release artifacts and checking published provider terms. No customer interviews, TV performance measurements, physical remote tests, legal clearance or store approval are implied. The browser preview demonstrates the design and uses sample data.

## 1. What changed in beta 2

Settings opens at **Look & layout**. The profile card sits above seven sections. Right or OK enters a section. Left or Back returns to the sidebar. A second Back closes the panel. Selections are saved immediately. Appearance changes that need a new Home layout take effect when settings closes.

| Section | What belongs here |
|---|---|
| Look & layout | Layout, palette, automatic morning rule, compact Focus layout, compatible background and reduced motion |
| Home & weather | Grid columns where applicable, weather and air quality, independent alerts, navigation sounds, screensaver preview and language |
| Prayer & location | Location and prayer zone, Home prayer area, reading visibility, source and azan settings |
| Child mode | Launcher restrictions, locked apps, hidden apps and PIN |
| Remote & Home | Default launcher status and optional accessibility service |
| Device tools | Cache, restart, sleep and storage |
| About & updates | Glass TV checks and support, device and display facts, Android settings |

**Scope matters.** Tenang, Lautan and Sorot are implemented layouts. Petak and the illustrated manta-ray design remain concepts. The existing profile logic stores look and palette choices. Focus layout, background, motion, weather and shelf controls are shared TV settings. Avoid promising independent children's accounts or full per-profile customisation.

### Conflicts traced and corrected

| Before | Beta 2 | Verify on TV |
|---|---|---|
| The search box displayed only a toast. Opening settings landed on profile management. | Removed the placeholder and opened appearance first. | Enter a category, change an item, return and reopen. |
| Home and Appearance duplicated animation and performance toggles. One could reverse the other. | One Reduce motion control writes both preferences. The backdrop selector hides Moving while reduced. | Test a TV with conflicting old preferences. Toggle twice, reopen and reboot. |
| Every theme showed the same choices. Cancelling first photo setup could leave an empty selection. | Explicit layout, palette and background pickers. Sorot uses app colours. Lautan hides grid count. Light mornings only appears for Tenang Auto. | Cycle all three layouts. Cancel a photo import and return to Still. |
| Dock changes left Sorot's row spacing configured for the previous column count. | Recreate the row decoration when columns change. | Switch among 4, 5 and 6 columns. Confirm row two clears the hero. |
| Disabling weather could leave the AQI chip visible. A test alert switch could persist an artificial warning. | Hide both chips, guard asynchronous updates and remove the artificial warning path. Alerts remain separately selectable. | Disable weather during sync. Test an alert using an isolated fixture. |
| Hiding the prayer shelf could leave Sorot's strip visible. Source controls were offered for hidden readings. | The strip follows shelf visibility. Reading options follow their parent switches. Azan stays independent. | Toggle the shelf under each layout. Check alarms and return from the zone selector. |
| Child app selections saved immediately but Back skipped the grid refresh. Counts could stay stale. | Refresh apps and counts on picker dismissal. | Compare Back and Done. Try grid, Lautan and Recents with a locked app. |
| The “Gemini” menu used local actions and a fixed safe-air recommendation. Its cache action reported success without checking results. | Removed the misleading assistant and unconditional safety advice. | Check the weather screen with stale, unavailable and poor-air data. No medical claims. |
| A selectable update hour had no scheduling consumer. The panel advertised silent installation and a fixed 60 fps. | Describe actual on-Home checks after 12 hours, require installation confirmation and display measured display properties only. | Check manual retry, disabled checks and update rejection. Refresh rate is not frame rate. |

Relevant sources are ModernSettingsDialog, PanelOptions, MainActivity, StatusChips, Backdrop, Tenang, DevicePerformance, AppUpdateManager, UpdatePolicy and dialog_ota_coffee.xml. The new JVM tests cover grid eligibility, the morning rule and motion/background combinations. Dialog focus, visual contrast, network behaviour and device-specific actions still need hardware QA.

## 2. What to sell

[FLauncher](https://play.google.com/store/apps/details?id=me.efesser.flauncher) already advertises ad-free app organisation. [Projectivy](https://play.google.com/store/apps/details?id=com.spocky.projengmenu) offers a launcher with in-app purchases. Their listings establish alternatives, not local demand or a price benchmark.

**Start with one clear offer.** Keep a reliable launcher, one complete theme, accessibility, prayer basics, offline fallback, security fixes and recovery available to everyone. Test an optional one-time premium design pack with original artwork, additional layouts, per-profile styling and curated day/night palettes. Include a full-screen preview before purchase. Do not gate prayer reminders or essential accessibility behind payment. Consider a separate setup service only after measuring support time by model.

**Pricing experiment.** Test RM19.90 versus RM29.90 as hypotheses for a one-time pack, with the same content and no subscription. Recruit ten households for usability first. Only after rights and release checks, test paid demand with a larger audience. Measure completed purchases, refunds, support time and seven-day retention. Compare net receipts after store fees, taxes, variable data cost and support. A one-time fee should not silently fund an unlimited weather service. No sales forecast is justified yet.

## 3. Release blockers

| Priority | Evidence | Required before charging |
|---|---|---|
| Blocker | HomeWeather and WeatherAirQuality use Open-Meteo public endpoints. The [free API terms](https://open-meteo.com/en/terms) specify non-commercial use. | Obtain a commercial plan, substitute a permitted service or omit those calls from the paid edition. Meet attribution obligations. Hiding the widget currently does not stop all sync. |
| Blocker | AndroidManifest requests REQUEST_INSTALL_PACKAGES, the launcher downloads APK updates and the phone installer bundles an APK. [Google Play policy](https://support.google.com/googleplay/android-developer/answer/16558241?hl=en) restricts self-updating and APK bundling under that permission. | Separate store and direct builds. For Play, remove the self-updater, install permission and external upgrade prompts. Use Play delivery, review payments and accessibility declarations, target SDK and TV quality requirements. Evaluate the companion separately. Keep a user-confirmed direct path for supported devices. |
| Blocker | The published APKs use an Android Debug certificate. The local beta uses a different signer. There is no tested production upgrade or entitlement recovery here. | Secure the original key, validate upgrade continuity and document recovery. Decide on package identity before store enrollment. Verify signed in-place installs, purchase restoration and rollback on test devices. |
| Blocker | WallpaperUploadServer provides local HTTP photo management while open. No session authorization was evident in the reviewed handler. | Before wider distribution, disable this feature or require expiring pairing, restrict actions to the paired session, confirm deletion on TV, bound image processing and close on timeout. Use only a trusted test network meanwhile. |
| Blocker | The repository's [MIT licence](../LICENSE) permits sale subject to retaining notices. That alone does not clear third-party works. | Ship MIT and font notices. Verify Amiri Quran, Outfit, avatar animation, the six console-labelled WAVs, azan recordings, verse translations, sermon excerpts, icons and artwork. Replace anything without documented commercial rights. Use original art and branding. |
| Blocker | WeeklyAyah, PrayerTimes, MinbarManager and WeatherAirQuality use multiple external sources. Coordinates, media access and accessibility permissions require plain disclosures. | Inventory each provider, data field, retention and licence. Publish privacy and support pages. Explain sensitive permissions before requesting them. Provide an offline mode and a way to clear uploaded content. |
| Pilot gate | Vendor restrictions affect Home assignment, overlays, standby, reboot and cache management. Some nested dialogs still use Malay in English or Indonesian mode. | Document supported devices, allow ordinary app use if Home assignment fails, provide restoration instructions and complete locale testing. Keep advanced maintenance out of first-run setup. |

## 4. Pilot acceptance plan

1. Test a 1 GB Android TV box, Google TV and a 4K TV. Include API 26 if it remains supported. Record model, OS, launcher identity, locale and display density.
2. Give ten households a remote and no coaching. Ask them to select a theme, launch an app, change location, hide a reading and restore the previous Home. Target at least nine independent completions for each task and zero trapped devices.
3. Test 50 app returns, 100 installed apps, network loss, reboot and overnight idle. Proposed budgets are p95 warm Home under 500 ms, key response under 100 ms and no full rebuild on unchanged returns. Measure first, then publish only reproducible results.
4. Validate prayer timing against the selected zone, including midnight, stale data and disabled audio. Check Arabic marks and long Malay, English and Indonesian labels. Keep the last verified schedule with a visible age.
5. Give each purchase a receipt, restore option and clear refund and support route. Do not launch until a fresh install, a signed upgrade and a recovery drill pass on each advertised device family.
