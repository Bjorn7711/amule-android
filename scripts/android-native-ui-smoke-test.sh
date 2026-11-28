#!/usr/bin/env bash
set -euo pipefail

repo_root=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
package_name=uk.xgdl.amuleprobe
test_package_name="$package_name.test"
adb_bin=${ADB:-adb}
serial=${ANDROID_SERIAL:-}

if [[ -z "$serial" ]]; then
	mapfile -t devices < <("$adb_bin" devices | awk 'NR > 1 && $2 == "device" { print $1 }')
	if [[ ${#devices[@]} -ne 1 ]]; then
		printf 'Expected one authorised Android device; found %s. Set ANDROID_SERIAL to choose one.\n' "${#devices[@]}" >&2
		exit 2
	fi
	serial=${devices[0]}
fi

adb_device() {
	"$adb_bin" -s "$serial" "$@"
}

if [[ "$(adb_device get-state)" != device ]]; then
	printf 'Android device %s is not ready. Unlock it and authorise USB debugging.\n' "$serial" >&2
	exit 2
fi

cd "$repo_root"
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest

app_apk=app/build/outputs/apk/debug/app-debug.apk
test_apk=app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb_device install -r "$app_apk"
adb_device install -r "$test_apk"

cleanup() {
	adb_device uninstall "$test_package_name" >/dev/null 2>&1 || true
}
trap cleanup EXIT

adb_device shell am instrument -w \
	-e class uk.xgdl.amuleprobe.NativeUiSmokeTest \
	"$test_package_name/androidx.test.runner.AndroidJUnitRunner"

if ! adb_device shell pm list packages | grep -q "^package:$package_name$"; then
	printf 'The app was unexpectedly removed after the smoke test.\n' >&2
	exit 1
fi

printf 'PASS: Native UI smoke test completed; app installation and app data were preserved.\n'
