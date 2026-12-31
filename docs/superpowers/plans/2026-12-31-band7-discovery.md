# Band 7 discovery implementation plan
Goal: staged model detection; separate safe transfer eligibility.
Spec: docs/superpowers/specs/2026-12-31-band7-discovery-design.md
Tech: native Java Android, existing JDK17, SDK34.
- [x] Isolate local branch, run existing tests.
- [x] Extract classifier with legacy behavior and add red test for Band 7, variants, detection sources, address-specific authorization.
- [x] Implement exact model rules, source-aware roster, UI gates, bounded optional scan, clear stale selection.
- [x] Run pure regression suite, build APK v0.5.2, verify signer and permission manifest.
- [ ] Install on Pixel 10 only if attached; verify existing data and UI without transferring. External tester receives APK after verified build.
Review focus: null names, unrelated device names, duplicate addresses, scan-only result, stale authorization after switch, unsupported Band 7 install.