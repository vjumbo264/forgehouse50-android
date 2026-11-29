# ForgeHouse 50: install help ("App not installed")

## What was checked (v46 static analysis, Nov 29)
- Package `com.forgebuild.forgehouse50`, versionCode strictly increasing (v40 .. v46), not testOnly, not debuggable.
- minSdk 26, targetSdk 37. Native libraries are shipped for arm64-v8a, armeabi-v7a, x86, x86_64, so 32-bit phones are covered.
- Certificate SHA-256 equals the release key (80:DA:9D:1C:...:03:F0).
- v46 was signed with scheme v2 only. From v47 the APK is signed with v1+v2+v3 (same key).
- Fresh and upgrade installs pass on emulators (API 33, 34, 35) in CI. The updater refuses to offer a version that is not newer than the installed one.
- No single cause was provable from the build. From v47 the app installs through the system PackageInstaller and shows the real reason, with "Copy details". Reasons are counted anonymously for leaders.

## What to tell members
1. Download the APK again directly from the link (WhatsApp copies can be cut short). Do not rename the file.
2. "Newer version already installed": nothing to do, the app is up to date.
3. "Signature conflict / conflicts with an existing package": an older copy signed with a different key is installed (or in another user, work profile, Dual Apps/Second Space). Uninstall ForgeHouse 50 everywhere (Settings > Apps, also in the other space), then install again. Progress is saved on the account, not the phone.
4. "Incompatible": send the copied details (device, Android, ABI) to Victor. There is a single universal APK that works on all phone types.
5. "Storage" or "Blocked": free space, and allow installs from the app that opened the file.

## Confirmed cause (Nov 29, InstallerX screenshot on v44 -> v46)
Error: `INSTALL_PARSE_FAILED_NO_CERTIFICATES ... APK Signature Scheme v2: SHA-256 digest of contents did not verify`. The v46 file on GitHub is intact (size and SHA-256 match release.json), so the copy on the phone was damaged in transfer. Re-download directly from the GitHub release page and compare the size (v47: 10,805,785 bytes). The app now also verifies the SHA-256 of an update before installing.
