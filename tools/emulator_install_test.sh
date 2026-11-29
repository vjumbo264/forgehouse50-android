#!/usr/bin/env bash
# m2: runs inside the emulator. usage: emulator_install_test.sh <new.apk> <prev_dir>
set -uo pipefail
NEW="$1"; PREV_DIR="$2"; PKG=com.forgebuild.forgehouse50
fail(){ echo "INSTALL TEST FAILED: $*"; adb logcat -d | tail -40; exit 1; }
launch_ok(){
  adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 12
  adb shell pidof $PKG >/dev/null || fail "app is not running after launch ($1)"
  adb logcat -d | grep -q "FATAL EXCEPTION.*" && adb logcat -d | grep -A5 "FATAL EXCEPTION" | grep -q "$PKG" && fail "crash on launch ($1)"
  echo "launch OK ($1)"
}
echo "== API $(adb shell getprop ro.build.version.sdk) ABI $(adb shell getprop ro.product.cpu.abi)"
adb uninstall $PKG >/dev/null 2>&1
echo "== fresh install"
adb install "$NEW" || fail "fresh install"
launch_ok fresh
adb uninstall $PKG >/dev/null 2>&1
PREV=$(ls "$PREV_DIR"/*.apk 2>/dev/null | head -1)
if [ -n "$PREV" ]; then
  echo "== upgrade install over $PREV"
  adb install "$PREV" || fail "install of previous release"
  adb install -r "$NEW" || fail "upgrade install"
  launch_ok upgrade
else
  echo "no previous APK available: upgrade test skipped (fresh install test still enforced)"
fi
echo "ALL INSTALL TESTS PASSED"
