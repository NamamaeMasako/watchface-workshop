# v0.6.0 Beta: multi-model local import

This branch adds standard Band 7/8/9/10/11 discovery and local format-family parsing, previews and collection entries. Only the existing authenticated Band 9 transfer continues to be available. 7/8/10/11 transport is not implemented: do not authenticate, disconnect the official health app, attempt writes, or claim physical installation.

| Selected model | Local imported family | Write gate |
| --- | --- | --- |
| Band 7 standard | Zepp OS ZIP .bin, target platform 260, SOMH TGA preview | blocked |
| Band 8 standard | Known 192×490 static native format (RGB565 RLE preview) | blocked |
| Band 9 standard/NFC | Existing strict native Lua RLE10 | original authenticated paired-device gate |
| Band 10/11 standard | Shared 212×520 Lua/raw BGRA preview profile (cannot identify exact generation from binary alone) | blocked |

Local import checks only known file families, not all possible OEM binaries; a match is not physical proof. Unsupported, malformed, oversized or ambiguous packages fail closed. The app does not execute watchface JS/Lua. History retains old WFH1 records and infers format from validated bytes, content-hash de-duplicates; only Band9 may be marked uploaded. No new permissions.

Offline fixtures are purely generic geometric test designs produced by the public Skill's model-specific routes; Band8 fixture was actually compiled using v4.51 offline and contains a generic test ID. Do not install fixtures without an explicit hardware test request.

Test: `pwsh -File test.ps1`, followed by `pwsh -File build.ps1`. Seven test entry points include old Band9 regressions, new format/model matrix, malformed files, preview decode and exact bytes in history, and hard write boundary. Physical test remains necessary.
