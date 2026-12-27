#!/usr/bin/env bash
# Run after the documented release build with -Pstudio and full lint.
set -euo pipefail
cd "$(dirname "$0")"
bash studio/verify.sh
home=app/build/outputs/apk/release/app-release.apk
installer=installer/build/outputs/apk/release/installer-release.apk
tools="${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/34.0.0"
for apk in "$home" "$installer"; do
    "$tools/apksigner" verify "$apk"
    unzip -tq "$apk"
done
unzip -p "$installer" assets/glass-tv-home.apk | cmp - "$home"
permissions=$("$tools/aapt" dump permissions "$home")
if grep -Eq 'android.permission.(WRITE_SECURE_SETTINGS|ACCESS_FINE_LOCATION)' <<<"$permissions"; then
    echo "Unexpected Home permission" >&2
    exit 1
fi
files=$(unzip -Z1 "$home")
if grep -Ei '\.wav$' <<<"$files"; then
    echo "Review bundled navigation audio" >&2
    exit 1
fi
python3 - <<'PY'
from pathlib import Path
import xml.etree.ElementTree as ET

for name in ('studio', 'app', 'installer'):
    root = Path(name, 'build')
    issues = ET.parse(root / 'reports/lint-results-release.xml').findall('issue')
    errors = [i for i in issues if i.get('severity') in {'Error','Fatal'}]
    if errors:
        raise SystemExit(f'{name} has {len(errors)} lint errors')
    results = list((root / 'test-results/testReleaseUnitTest').glob('TEST-*.xml'))
    suites = [ET.parse(file).getroot() for file in results]
    count = sum(int(s.get('tests')) for s in suites)
    if not count or any(int(s.get(k,0)) for s in suites for k in ('failures','errors','skipped')):
        raise SystemExit(f'Check {name} test results')
    print(f'{name} passed {count} release tests, {len(issues)} lint findings below error severity')
PY
