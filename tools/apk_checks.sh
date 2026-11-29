#!/usr/bin/env bash
# m2: static analysis of a release APK. Fails (exit 1) on any red flag.
# usage: tools/apk_checks.sh <apk> <expected_versionCode>
set -uo pipefail
APK="$1"; EXPECT_CODE="$2"
EXPECT_PKG="com.forgebuild.forgehouse50"
EXPECT_CERT="80DA9D1CA94AE7942D7D9CBAC2F6B95D85686043C9EAB5EE0478BB2AB62C03F0"
BT=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
FAIL=0
bad(){ echo "RED FLAG: $*"; FAIL=1; }
echo "== build-tools: $BT"

echo "== apksigner"
SIGOUT=$("$BT/apksigner" verify --verbose --print-certs "$APK" 2>&1) || bad "apksigner verify failed"
echo "$SIGOUT" | grep -E "Verified using|Number of signers|SHA-256" 
echo "$SIGOUT" | grep -q "Verified using v2 scheme.*: true" || bad "not signed with APK Signature Scheme v2"
echo "$SIGOUT" | grep -q "Verified using v3 scheme.*: true" || echo "note: v3 scheme not present"
CERT=$(echo "$SIGOUT" | grep -i "certificate SHA-256" | head -1 | sed 's/.*: *//' | tr -d ': ' | tr a-f A-F)
[ "$CERT" = "$EXPECT_CERT" ] || bad "certificate fingerprint mismatch ($CERT)"

echo "== aapt2 badging"
BADGE=$("$BT/aapt2" dump badging "$APK" 2>&1)
echo "$BADGE" | grep -iE "^package:|sdkVersion|^native-code|^application-debuggable|testOnly|^uses-permission: name='android.permission.REQUEST_INSTALL" 
PKG=$(echo "$BADGE" | sed -n "s/^package: name='\([^']*\)'.*/\1/p")
CODE=$(echo "$BADGE" | sed -n "s/.*versionCode='\([0-9]*\)'.*/\1/p" | head -1)
[ "$PKG" = "$EXPECT_PKG" ] || bad "applicationId is $PKG"
[ "$CODE" = "$EXPECT_CODE" ] || bad "versionCode $CODE != expected $EXPECT_CODE"
echo "$BADGE" | grep -qi "testOnly" && bad "APK is testOnly"
echo "$BADGE" | grep -q "application-debuggable" && bad "APK is debuggable"
MINSDK=$(echo "$BADGE" | sed -nE "s/^(min)?[sS]dkVersion:'([0-9]+)'.*/\2/p" | head -1)
TARGETSDK=$(echo "$BADGE" | sed -nE "s/^targetSdkVersion:'([0-9]+)'.*/\1/p" | head -1)
echo "minSdk=$MINSDK targetSdk=$TARGETSDK"
[ -n "$MINSDK" ] && [ "$MINSDK" -le 26 ] || bad "minSdk is '$MINSDK' (expected <= 26)"

echo "== native libraries / ABIs"
ABIS=$(unzip -Z1 "$APK" | grep '^lib/' | cut -d/ -f2 | sort -u | tr '\n' ' ')
if [ -z "$ABIS" ]; then
  echo "No native libraries: the APK is ABI-independent (installs on arm64-v8a, armeabi-v7a, x86, x86_64)."
else
  echo "ABIs shipped: $ABIS"
  for need in arm64-v8a armeabi-v7a x86_64; do
    echo "$ABIS" | grep -qw "$need" || bad "native libs missing ABI $need (32-bit or x86 phones would fail to install)"
  done
fi

echo "== zipalign"
if "$BT/zipalign" -c -P 16 4 "$APK" 2>/dev/null; then echo "zipalign OK (4-byte, 16 KB page aligned)"
elif "$BT/zipalign" -c 4 "$APK"; then echo "zipalign OK (4-byte)"; else bad "APK is misaligned"; fi

echo "== size"; ls -l "$APK" | awk '{print $5" bytes"}'
[ $FAIL -eq 0 ] && echo "ALL STATIC CHECKS PASSED" || { echo "STATIC CHECKS FAILED"; exit 1; }
