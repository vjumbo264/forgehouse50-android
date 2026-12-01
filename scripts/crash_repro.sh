#!/usr/bin/env bash
# Emergency crash reproduction (runs inside the emulator). Usage: crash_repro.sh <apidir> <apk-dir>
# For every scenario: install, launch, wait, record whether the process is alive and capture FATAL EXCEPTION.
OUT="$1"; APKS="$2"; PKG=com.forgebuild.forgehouse50
mkdir -p "$OUT"
RES="$OUT/summary.txt"; : > "$RES"
launch() { adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1; }
check() { # name
  sleep 20
  adb shell input tap 540 1200 >/dev/null 2>&1; sleep 3
  adb logcat -d > "$OUT/$1.log" 2>&1
  PID=$(adb shell pidof $PKG | tr -d '\r')
  if grep -q "FATAL EXCEPTION" "$OUT/$1.log" && grep -A25 "FATAL EXCEPTION" "$OUT/$1.log" | grep -q "$PKG"; then
    echo "CRASH  $1" | tee -a "$RES"
    grep -A30 "FATAL EXCEPTION" "$OUT/$1.log" | head -45 > "$OUT/$1.trace"
    echo "::error title=CRASH $1::$(head -12 "$OUT/$1.trace" | tr '\n' ' ' | cut -c1-900)"
  elif [ -z "$PID" ]; then echo "DEAD-NO-FATAL $1" | tee -a "$RES"
  else echo "OK     $1" | tee -a "$RES"; fi
  adb exec-out screencap -p > "$OUT/$1.png" 2>/dev/null
}
fresh() { # ver
  adb uninstall $PKG >/dev/null 2>&1
  adb install "$APKS/v$1.apk" >/dev/null 2>&1 || { echo "INSTALL-FAIL fresh v$1" | tee -a "$RES"; return; }
  adb logcat -c; launch; check "fresh_v$1"
}
upgrade() { # from to
  adb uninstall $PKG >/dev/null 2>&1
  adb install "$APKS/v$1.apk" >/dev/null 2>&1 || { echo "INSTALL-FAIL base v$1" | tee -a "$RES"; return; }
  adb logcat -c; launch; sleep 12; adb shell am force-stop $PKG
  adb install -r "$APKS/v$2.apk" > "$OUT/install_${1}_${2}.txt" 2>&1 || { echo "INSTALL-FAIL upgrade v$1->v$2: $(cat $OUT/install_${1}_${2}.txt | tr '\n' ' ')" | tee -a "$RES"; return; }
  adb logcat -c; launch; check "upgrade_v$1_to_v$2"
}
for v in 50 51 52; do fresh $v; done
for from in 40 45 50 51; do upgrade $from 52; done
upgrade 40 51
cat "$RES"
