#!/usr/bin/env bash
# Run from launcher after assembling the unsigned release.
set -euo pipefail
apk=studio/build/outputs/apk/release/studio-release-unsigned.apk
bundle=studio/build/outputs/bundle/release/studio-release.aab
aapt="$ANDROID_HOME/build-tools/34.0.0/aapt"
permissions=$("$aapt" dump permissions "$apk")
echo "$permissions"
if grep -q 'uses-permission' <<< "$permissions"; then
    echo "Review new Studio permissions before shipping."
    exit 1
fi
badging=$("$aapt" dump badging "$apk")
grep -F "package: name='com.gathin.tvhome.studio'" <<< "$badging"
grep -F 'leanback-launchable-activity:' <<< "$badging"
grep -F "targetSdkVersion:'36'" <<< "$badging"
for archive in "$apk" "$bundle"; do
    unzip -tq "$archive"
    files=$(unzip -Z1 "$archive")
    grep -F 'assets/Glass-TV-MIT.txt' <<< "$files"
    grep -F 'assets/Outfit-OFL.txt' <<< "$files"
    if grep -Ei '\.(apk|wav|ogg|mp3|m4a|aac|flac|so)$' <<< "$files"; then
        echo "Unexpected Studio content. Review the package."
        exit 1
    fi
done
