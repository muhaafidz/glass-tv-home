# Glass TV 8.0 RC8 • Verification guide

**Private testing.** RC8 builds on 267ec5e. No TV was connected to the build machine. No timing, frame-rate or RAM result below is presented as a device measurement.

## What changed

| Area | Implementation | Verify on a TV |
|---|---|---|
| Shortcuts | Up to 12 pins, four per page in shared layouts. | Start with four, pin twelve, reduce to six and return to twelve. Check order and replacement, temporary removal, Child Mode, profile swaps, Back from the library and page keys. In horizontal docks move right from slot four and down to All apps. |
| Artwork | Local TV banner with fallback, icons only, stars and sampled glow. | Change modes while artwork is loading. Check missing banners, monochrome, initials, reduced motion, plain icons, minimal mode, large fonts and rapidly recycled cells. Compare low-end frame times and memory with RC7. |
| Appearance | Four more shared themes with independently saved arrangements. | Start from RC5 and check existing preferences. Try each new theme with grid, dock and columns. Cancel a preview, restart, switch profiles and repeat. In Senyap check focus labels and the library with slow-loading icons. |
| App list | Saved order, pins and hide choices are independent of discovery. Availability determines the four visible favourites. Both editions index lookups. | Update an app, remove storage temporarily and restore it. Compare stars and order. Deliberately forget a missing entry and verify only its saved choices disappear. |
| Child Mode | Both selectors use the same switch and enrollment flow. Exiting requires the PIN. Changing profiles and editing restrictions refreshes the visible app list. | Open the child profile through Settings and Quick menu. Hide one app and lock another. Try the grid, folder, startup and management paths. Cancel PIN entry. Return to adult mode. |
| System integration | Home no longer requests fine location or secure settings writes. System options open Android settings. Navigation feedback follows the TV. Legacy navigation samples are outside the production source set. | Record the original settings, skip setup and restart. Confirm the device settings have not changed. Confirm notification access and the accessibility service remain voluntary. |
| Startup | Current Home, boot count, setup, visibility and installation checks. Pending work cancels on interaction or pause. A worker records the boot before launching and eligibility is checked again. | Reselect the target after RC4. Try two full reboots, process restart, standby, no default picker, an app that loads late, a missing app and an app reinstall. Expect at most one launch per reboot. |
| Navigation | All apps opens directly. Folders appears at the top of the library or grid. Studio and the setup dialog register modern Back callbacks. | Use a remote without Menu. Check empty, sparse and multi-page lists, Back from setup, an edit dialog, a second library page, and return from an app. Verify on Android 16 as well as older TVs. |
| UI | Both editions use Settings → Features. Preview colours and focus styling reflect icon choices. Studio has separate offline sample images. | Compare all 40 shared palettes, high and low contrast app logos, long names, non-Latin initials, time formats, overscan and reduced motion. Review Malay, Indonesian and English with native speakers. |
| Data | A single weather cache supplies the dashboard and detail screen. Weather and air quality expire independently. Network use stays opt-in. | Exercise location changes and partial or stale results. Check no new launcher requests after disabling online services. A display switch only changes visibility. |
| Performance | Home discovers apps and cards off the UI thread. Both editions load visible artwork into memory-budgeted caches. Package changes are coalesced. Home avoids repeat shelf work and hidden media polling on deck layouts. | Trace first usable focus and the time to complete artwork separately. Check icons while rapidly changing pages, memory pressure and package updates. Review Sorot colour changes and Tenang dock placement. |

See [the RC8 guide](GLASS-TV-8.md) for build commands. Run full lint and the release suites separately from Paparazzi. Additional RC8 tests check all starting positions in each layout geometry at counts 1–12, capacity changes and direct dock movement. Navigation tests also cover 856 reachability graphs for the eight shared themes. They check 1, 2, 3 and 6 columns with 1–100 apps and selected larger sizes through 10,000. A separate order test checks 10,000 synthetic items. A 1,000-item rendering fixture inserts apps before focus, removes the selected app, clears the catalog and restores one app. This does not measure hardware performance or simulate physical remote keys.

On device, try 0, 1, 4, 6, 7, 36, 37 and 101 apps. Verify A–Z selection during installs, removal on the last page, repeated page keys, returning from launches and hidden apps. Test both scrolling grids separately. Confirm new apps appear after resume. Check 720p and 4K with long localized labels. Measure time to display the alphabetical picker on older devices. Screenshot fixtures use sample apps. Always review actual TV captures before store submission.

## Proposed pilot targets

Use the same hardware, Android build, app count and network conditions for RC7 and RC8. Test a low-memory 720p device on the oldest supported OS, a 1080p Google TV device and an Android 16 device with a 4K display. Record actual rendering resolution. Test all ten Home layouts and all eight Studio layouts.

- Time 20 cold launches and 30 warm returns. Target p95 under 2 seconds to usable cold focus and under 500 ms warm. Timestamp actual focus, not just Activity creation.
- Trace 200 D-pad actions with Perfetto and frame timing. Target p95 response under 100 ms, fewer than 5% missed frames and no navigation stalls over 250 ms.
- Compare settled process memory after five passes over 100 apps, 20 layout changes and 30 launch/return cycles. Investigate retained dialogs and sustained growth. Record crashes, missing tiles or focus loss as blocking defects.
- Ask pilot households to finish setup, pin an app, create a folder, restore a hidden app, turn off a feature and recover their prior Home. Do not disable the original launcher.

## Release boundaries

The packaged Android APKs use a local test signer. Keep them off public download channels. Use a controlled Studio signing identity and internal distribution track for purchase, refund, offline entitlement, reinstall, update and recovery tests. Validate the Android Gradle plugin against API 36 before store submission. Finalize privacy, support, seller identity, artwork rights and genuine device screenshots.

Home and the companion installer are separate products. Before selling connected Home, resolve commercial service access and attribution including [Open-Meteo](https://open-meteo.com/en/pricing), media rights, updater ownership, pairing and platform permission review. No credentials, production keys or commercial subscriptions are bundled.
