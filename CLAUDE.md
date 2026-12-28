# ExTrack redesign
Also follow the repo's `AGENTS.md`.
Read `design-handoff/HANDOFF.md`, then `design-handoff/DESIGN.md`, before changing UI.
- Rebuild one screen at a time; replace old layouts, never layer on top of them.
- After each screen: `./gradlew testDebugUnitTest assembleDebug`, install, screenshot, compare, show the owner, wait.
- Never remove a feature or a view id without updating the Java that uses it.
