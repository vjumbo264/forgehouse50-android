#!/usr/bin/env bash
# m2: derive per-ABI APKs from the universal APK, re-signed with the SAME release key.
# usage: tools/make_abi_apks.sh <universal.apk> <tag>   (needs keystore/release.jks + KEYSTORE_PASSWORD/KEY_ALIAS/KEY_PASSWORD)
set -euo pipefail
SRC="$1"; TAG="$2"
BT=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
ALL="arm64-v8a armeabi-v7a x86_64 x86"
for abi in arm64-v8a armeabi-v7a x86_64; do
  OUT="forgehouse50-${TAG}-${abi}.apk"; TMP="tmp-${abi}.apk"
  cp "$SRC" "$TMP"
  DEL=("META-INF/*")
  for o in $ALL; do [ "$o" = "$abi" ] || DEL+=("lib/$o/*"); done
  zip -q -d "$TMP" "${DEL[@]}" || true
  "$BT/zipalign" -f -P 16 4 "$TMP" "$OUT" 2>/dev/null || "$BT/zipalign" -f 4 "$TMP" "$OUT"
  "$BT/apksigner" sign --ks keystore/release.jks --ks-key-alias "$KEY_ALIAS" \
    --ks-pass env:KEYSTORE_PASSWORD --key-pass env:KEY_PASSWORD \
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true "$OUT"
  "$BT/apksigner" verify --print-certs "$OUT" | grep -i "SHA-256"
  echo "per-ABI lib dirs in $OUT: $(unzip -Z1 "$OUT" | grep '^lib/' | cut -d/ -f2 | sort -u | tr '\n' ' ')"
  rm -f "$TMP" "$OUT.idsig"
done
ls -l forgehouse50-${TAG}-*.apk
