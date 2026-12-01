# Crash report: app closes instantly on open (Dec 1)

**Status:** root cause not confirmed from a stack trace. Emulator runs (API 30/33/34/35; fresh installs of v50/v51/v52 and upgrades from v40/v45/v50) did not crash, but they could not reach the signed-in state.

**Most likely cause (matches the owner's Titanium Backup restore crash):** `SessionStore` opened `EncryptedSharedPreferences` with no error handling at `MainActivity.onCreate` and in 7 other entry points (workers, boot receiver, notifications). When the encrypted file and the Android Keystore key are out of step (backup restore, OS keystore reset, corrupted file) it throws on every launch until reinstall.

**Hardening shipped in v53:** `SecurePrefs` resets only that store on failure and otherwise falls back to memory (member signs in again; nothing else is touched); crash-loop guard + safe mode; local crash record with Copy details; secure prefs excluded from auto-backup. Tests: `CrashHardeningTest`.

**Not covered:** other crash causes (dependency/Compose mismatch, device specific). Safe mode and the crash record exist to expose and survive them.
