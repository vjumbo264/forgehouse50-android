# Build prompt Nov 30 (fix_round_nov30)
Saved summary (credentials intentionally omitted; secrets live only in Actions secrets).
- n0 Orientation + guard tests. n1 Inactivity pause (FH-007): 60 s idle -> timer pauses, bold Pause overlay, audio pauses; tap resumes (audio resumes only if it was playing). n2 Mark complete stays grey (FH-008): single gate `canComplete = readSeconds >= 300 && endReachedLatch(day)`, latch set by user-originated scroll, persisted per day. n3 Final held build + report.
- Rules: never set a release to `everyone`; never run the ForgeBuild bridge; keep signing cert; higher versionCode; no polish beyond these fixes; never write "admin" in member-facing text.
