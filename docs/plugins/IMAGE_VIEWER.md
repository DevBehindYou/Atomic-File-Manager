# Image viewer — v0.3 candidate

## Release A — inspection, memory and accessibility

Built on [the media layout change](https://github.com/DevBehindYou/Atomic-File-Manager/pull/201).
This candidate advances the image descriptor from v0.2 to v0.3.

| Task | Implementation | Remaining checks |
| --- | --- | --- |
| IMG-A1 | A decoded preview stays underneath 512 px regions. The active page owns a cancellable worker and a cache of up to one eighth of the heap, capped at 40 MiB. Source pixels is available for sampled upright JPEG, PNG and WebP local files up to 64 MiB with matching size and modification time when the platform opens a region decoder. | Rotated regions, remote seekable adapters, 100 MP grids and measured latency remain open. |
| IMG-A2 | Choose the preview edge by heap size, retry at half the edge on memory pressure and reject inputs over 160 MP. | Low-memory physical runs, extreme aspect ratios and sustained paging remain open. |
| IMG-A3 | File details adds megapixels and the configured preview edge. Coordinates require explicit disclosure before the separate maps action. | Colour profiles, XMP and provider metadata remain open. |
| IMG-A8 | Add the EXIF image description when available, settled page announcements, localized zoom labels and button-based panning. | TalkBack traversal and switch access require physical checks. |

The candidate adds host checks for tile boundaries, sampling, heap budgets and hidden coordinates.
The device regression opens a disposable 4096 × 512 PNG and checks that a single green source column occupies
one physical pixel. CI and device results belong to the candidate PR. Wider image acceptance remains open,
including details after a gallery jump, HDR, keyboard controls and the adaptive two-pane layout.

### Earlier v0.2 checkpoints

Starting Atomic plugin version: **v0.2**, recorded 24 October 2026. See [record/version rules](README.md). This is not an image decoder version or a release acceptance claim.

Source inspected: `ecf1dc5834c125c9612be74128fc4ac34e65a046` (24 October 2026). The version-only increment changes inventory metadata, not the linked viewer engines.

## Implementation, features and limits

[ImageGallery.kt](../../app/src/main/kotlin/com/devbehindyou/atomicfilemanager/ui/components/ImageGallery.kt) provides ordered gallery paging, pinch/pan and double-tap zoom; paging is disabled while the active image is zoomed. [ImagePreviewHelper.kt](../../app/src/main/kotlin/com/devbehindyou/atomicfilemanager/data/preview/ImagePreviewHelper.kt) uses worker decoding, a default 2048px preview limit, bounded optional metadata, all eight EXIF transforms and cancellation/private-allocation cleanup.

Current source adds typed load failures, explicit Retry for recoverable errors, and source/revision/decoder/attempt-owned loading and transforms. **That existing U09 slice passes its focused host and selected native gates; PR #80 current-head CI and guarded feature integration pass; wider acceptance remains open.** A replacement must not publish the previous bitmap under its new name. Unchanged identity/revision is not continuously polled for changed bytes.

Format recognition is not a decoder matrix. A sampled bitmap does not establish animation support. Very large images use reduced previews; region/tiling, crop, annotation and saved editing are absent. The UI must not recycle a bitmap a frame may still draw.

## Tasks

| ID | Priority / state | Task and exit evidence |
| --- | --- | --- |
| IMG-T01 | P0 / accepted into feature integration | PR #80 head3ef374a passes CI40106431841 and guarded merge82e7e94; preserve evidence and track wider touch/provider acceptance under IMG-T02 |
| IMG-T02 | P0 / open acceptance | Corrupt/missing/denied/disconnected inputs, rapid switching and recreation/transform behavior across supported APIs/providers |
| IMG-T03 | P0 / scoped GIF repair accepted into feature integration | PR #101: actual animated playback, finite completion, Replay, ownership and API28 compatibility; high-resolution strategy remains separate |
| IMG-T04 | P1 / deferred | Metadata/view controls and safe edit/save-copy workflows with original-integrity tests |

## Bugs and risks

| Bug ID | Scope / state | Evidence owner |
| --- | --- | --- |
| IMG-B01 | Recoverable load failure lacks explicit Retry; fixed in feature integration by PR #80; wider matrix tracked separately | IMG-T01 and linked current validation record |
| IMG-B02 | Replacement can retain old pixels under a new name; fixed in feature integration by PR #80; wider matrix tracked separately | IMG-T01 and linked current validation record |
| IMG-B03 | Same-ID known revision does not start a fresh decode; fixed in feature integration by PR #80; wider matrix tracked separately | IMG-T01 and linked current validation record |

Source replacement, same-ID revision and missing Retry are IMG-T01 targets. The active [validation record](../testing/IMAGE_LOAD_RECOVERY_VALIDATION.md) owns actual regression results and retained fixture failures; failed host capture fixtures are not reproduced production defects. Broader format, memory, touch and recreation scenarios remain open checks, not invented confirmed bugs.

## Validation and continuation

Current existing-U09 checkpoint: source `ecf1dc5834c125c9612be74128fc4ac34e65a046`, app tree `9988d56611aaf331a9659c9364e0d648e0b52608`. The three corrected unchanged-source consumers fail for the intended behaviors before the fix; retained window-capture fixture failures remain separately classified. Corrected source passes 30 affected host cases, ktlint/Detekt, debug/AndroidTest APKs and debug Lint in **9m44s**, exit0. Six selected API34 native cases pass in **26.134s**: two unchanged decoder EXIF/BMP methods plus four Storage/Analysis/Browse/session surfaces. Installed hash, fixture cleanup, unchanged access, runner removal and selected Home are verified in the linked [validation record](../testing/IMAGE_LOAD_RECOVERY_VALIDATION.md). New Retry/replacement assertions are host Compose consumers; this is not physical gesture/recreation or full-format acceptance. [PR #80](https://github.com/DevBehindYou/Atomic-File-Manager/pull/80), final head `3ef374a50ce67bde39f33723938aa0eb18f343a8`, passes both required jobs in CI `40106431841`; review and a clean guarded trial preceded feature-integration merge `82e7e94ff7fcdbf8d7a84a121054f6d27658fe42`. These results precede the separate v0.2 metadata/test addition; they do not validate the version consumer.

Historical checkpoint `4792db8`: [viewer audit](../testing/BUILT_IN_VIEWER_AUDIT.md) and [preview validation](../testing/PREVIEW_TOOLS_VALIDATION.md) record selected API34 EXIF/BMP and image/folder thumbnail evidence. Thumbnails do not certify full-screen animation.

Host consumers: `GalleryTest`, `ImagePreviewHelperTest`, `PreviewTypeTest`, `PreviewExternalActionTest`; active `ImageLoadRecoveryComposeTest` covers replacement/revision/explicit retry. Native `ImageOrientationDeviceTest` checks all eight JPEG transforms and BMP using owned cache fixtures and original hashes. Record current source/build results separately. U09 and the [future eight-plugin intake](../roadmap/ADVANCED_BUILT_IN_PLUGINS_INTAKE.md) remain incomplete and separately tracked.

## Changelog

- **v0.2 — 24 October 2026:** establish independent version and maintained record. Existing capabilities are documented; IMG-T01 passes focused host/selected native/CI/review gates and is accepted into feature integration through PR #80; broader IMG-T02 acceptance remains open. No new engine or completed advanced-image claim is introduced.
## Focused transform candidate — 26 October 2026

**IMG-T05 / P0 / source candidate; validation pending.** The separately audited IMG1 group now has an isolated focused transform increment: tap/pinch centroid preservation, fitted-bitmap pan bounds, viewport clipping and size-change re-clamping. Existing revision/Retry ownership and fit-scale one-finger paging remain. See [candidate validation](../testing/IMAGE_FOCUSED_TRANSFORMS_VALIDATION.md) and [modernization scope/progress](modernization/PLUGIN_PROGRESS.md).

The tap-location and letterbox gaps are source observations until the parent retains controlled unchanged-source failures. Four pointer/native-pixel consumers and eight pure geometry contracts are prepared; the author ran no Gradle or device tests. Host/CI/device acceptance is open, and no full IMG1 or whole-plugin percentage credit is earned. Fit-width/original controls, restoration, animation/editing/high-resolution and the complete GIF journey remain open. Version stays v0.2.

## GIF defect and stable target — 29 October2026

IMG-B04: animated GIF files currently display one static frame through BitmapFactory; confirmed source defect and user report. Native API28 playback is an isolated candidate under validation, with real-pixel/Stop/Replay/lifecycle/original-integrity tests and input/dimension limits. No GIF pass is yet claimed. See [GIF candidate evidence](../testing/GIF_PLAYBACK_CANDIDATE.md) and [v0.2.1 stable acceptance](../roadmap/STABLE_0_2_1_ACCEPTANCE.md). Plugin metadata remains v0.2 and IMG2/IMG6 remain open.

### 30 October repair checkpoint

[PR #101](https://github.com/DevBehindYou/Atomic-File-Manager/pull/101), source60031fa, passes normal CI host/static/packaging. API34 native:7/8 passed; finite fixture first-frame capture missed its brief initial frame. API28 aborts in native heap-buffer reads before completing the first case. Callback disposal crash from9c96985 is not reproduced in the passing API34 looping/lifecycle/disposal case. The direct-buffer compatibility repair and finite-fixture observation correction remain candidates until current-source native checks pass. Original failures and exact artifact identities are retained in [GIF evidence](../testing/GIF_PLAYBACK_CANDIDATE.md). No complete IMG2/IMG6 credit.

### 5 November accepted GIF repair

IMG-B04's static-only GIF path is repaired by PR #101, tested `fb856a6`, feature-integration merge `33152a5`. Current-head host/static CI and eight native cases on each of API28/API34 pass; compatible local packaging completes in 12m13s, and all eight physical API34 GIF/static/source-integrity cases pass in 13.586s. See [exact artifact/signing identities, evidence and boundaries](../testing/GIF_PLAYBACK_CANDIDATE.md#accepted-bounded-playback-repair---5-november-2026). This supersedes the earlier pending checkpoints for that bounded repair. Stop/Replay, input/dimension caps and source/lifecycle ownership are accepted; wider IMG2/IMG6, provider/resource/accessibility and complete Image modernization remain open. Version stays v0.2; no complete-group credit or stable v0.2.1 release is claimed.

## Explicit view modes and coordinate restoration candidate — 26 October 2026

**IMG-T06 / P0 / source candidate; parent validation pending.** Fit screen, Fit width and1:1 preview pixels are explicit Atomic chip controls. The existing6× fit zoom ceiling remains; a mode outside it is disabled with an honest limit explanation. Preview-pixel scale uses the actual decoded/EXIF-oriented bitmap capped by the helper's default2048px preview, not original-file full resolution. Small upscaled previews may shrink to their decoded pixel size. Below-fit images keep one-finger gallery paging; they cannot pan outside a smaller-than-viewport image.

Mode plus numerical source-normalized zoom/translation are saveable within the source/revision/helper attempt; viewport changes reproject and clamp them. The proposal preserves loader Retry, sampled decode, actual folder order and focused tap/pinch behavior. See [test-first source/limits](../testing/IMAGE_VIEW_MODES_CANDIDATE.md): six actual saved-state/pixel/control consumers and eight additional pure contracts are prepared but uncompiled/unrun. Original/full-resolution strategy, immersive visibility/restoration, physical rotation/large-font/provider acceptance, animation/editing and fullIMG1 remain open. Plugin version staysv0.2 with no complete-group credit.

### 7 November C002 slice — File info details and clean-copy cancellation

IMG-B05 to IMG-B06 (Claude Code C002, host-verified only). If File info closed while **Share without location / metadata** was running, an unowned clean copy was left in the cache. That copy is now deleted when the caller is cancelled. Photo details now reset when the image or its revision changes, so a replaced image never shows the previous camera or location. A rewritten file at the same path is read again. There are 25 focused host tests, each defect has a failing control on unchanged logic, and ktlint and detekt pass. See [C002 validation](../testing/PREVIEW_DETAILS_CANCELLATION_C002.md). No device run and no IMG group credit are claimed. Version stays v0.2.

### R08 native image presentation candidate — 18 November 2026

The image viewer gains a bounded 4:3 stage, current gallery position, and a lazy filmstrip of real folder images. Zoom buttons use the same bounded transform as gestures. Existing fit modes, decoder limits, GIF Stop/Replay and source selection are preserved. The zoom-button regression is prepared. Current-head host and native checks and the visual matrix remain open. The plugin version stays v0.2.

The pager now uses the zoom state reported by the active page for swipe eligibility. The native GIF fixture exercises retained zoom when a page becomes active again alongside playback, Stop and Replay.

### Adaptive viewer sizing

The single-image and gallery stages use the available preview height. The filmstrip and still-image fit controls have their own space. Fit screen can display the whole image without a toolbar covering its lower edge. Existing GIF and decoder limits still apply.

### Phone pinch correction

On the API 34 phone, the off-center pinch regression drifted after zoom began with side letterboxing. Pinches now keep their original transform and focal point across pointer movement so intermediate pan limits do not discard the intended translation. A changed finger set starts a new gesture baseline. Physical retest is required.


## IMG-B07: Canvas height and filmstrip placement

The gallery fills the available viewport, with a one-row media header and a filmstrip anchored just above the bottom. When paging, the strip keeps the selected and next thumbnails visible where space allows. Existing fit, pinch, swipe and GIF behavior stays in the same viewer. [Candidate and validation](https://github.com/DevBehindYou/Atomic-File-Manager/pull/201)
