# Band 7 Experimental Transfer Implementation Plan
> Implement locally, test first, no physical transfer in this development run.
Goal: authenticated Band 7 watchface-only install using BLE, with read-back and safe rejection.
Spec: docs/superpowers/specs/2026-12-31-band7-transfer-design.md
1. Add offline tests for B-163 SEC2 vectors, framing, authorization challenge, strict list parsing and watchface type 08 metadata/CRC, progress offsets, complete/finalize failure, and rejection of foreign formats. Run red.
2. Implement Band7Protocol.java with bounded parsing, ephemeral session and strict transfer state machine using a testable transport interface; run green.
3. Implement Band7Gatt.java Android-only binding, explicit user key and per-attempt confirmation, read-only challenge and install route in MainActivity. Leave Band9 original path. Prevent accidental write on unsupported/ambiguous model; require explicit recognized Band7 candidate, matching native format and user key. No secret logging or storing.
4. Run all tests plus signed build; verify APK and document test-only status and tester instructions.
Review focus: malformed ZIP, other model, authentication rejection, disconnect, impossible progress, same ID already exists, wrong list response, no key leakage. No phone installation or write on this turn without actual need.
