
## Nov 30 (fix_round_nov30)
- Idle = 60 s, one constant. Audio playing does not count as activity. Sheets close when the pause overlay appears (they are separate windows and cannot be covered).
- End-reached is layout-driven, not event-edge-driven; restores/jumps never count; latch persists per day.
