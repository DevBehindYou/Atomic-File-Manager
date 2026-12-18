# Video player — v0.2

Starting Atomic plugin version: **v0.2**, recorded 24 October 2026. See [record/version rules](README.md). This is not the Media3 dependency version or decoded-playback acceptance.

Source checkpoint: `3b0ede60f1804d5277b43810a6c42c2611cc77a5` (24 October 2026). The existing U09 preparation-recovery increment changes failure/attempt ownership; the engine, helper staging cap and shared player lifecycle remain unchanged.

## Implementation, features and limits

[VideoPreviewContent.kt](../../app/src/main/kotlin/com/devbehindyou/atomicfilemanager/ui/components/preview/VideoPreviewContent.kt) binds Media3 PlayerView controls for play/pause, seek, available speed settings, buffering and dimensions/duration. Shared [PreviewPlayer.kt](../../app/src/main/kotlin/com/devbehindyou/atomicfilemanager/ui/components/preview/PreviewPlayer.kt) owns the player, binds its lifecycle and pauses on STOP; post-player playback failures expose retry. [MediaPreviewHelper.kt](../../app/src/main/kotlin/com/devbehindyou/atomicfilemanager/data/preview/MediaPreviewHelper.kt) uses direct readable local/content URIs or owned remote staging capped at 512 MiB, with cancellation/cleanup.

Codec/container support depends on the device. A prepared URI or host-created player is not decoded-video evidence. Remote inputs are staged within a cap, not universally streamed. Rotation/resume, comprehensive subtitle/track controls, PiP, playlists, background modes and advanced gestures remain unaccepted.

## Tasks

| ID | Priority / state | Task and exit evidence |
| --- | --- | --- |
| VID-T01 | P0 / accepted into feature integration | Explicit preparation retry now passes frozen no-loop/staging/cleanup consumers; PR #82 passes exact-head CI/review/guarded integration; track real playback separately under VID-T02 |
| VID-T02 | P0 / open acceptance | Real codec/container fixtures, corruption, seek/stalls, rapid switching, recreation/position and disconnection |
| VID-T03 | P0 / source candidate; acceptance pending | Pinned engine audio-focus/noisy-output policy, calls, Bluetooth/headset loss and STOP/re-entry |
| VID-T04 | P1 / deferred research | Supported subtitle/tracks, resume/aspect/rotation and optional PiP/background controls, with engine/API/size/license evidence |

## Bugs and risks

**VID-B01 — preparation failure has no explicit Retry:** reproduced by two actual unchanged-source Compose assertions; fixed in feature integration by PR #82 after host/review/CI gates; broader playback acceptance stays open. See VID-T01 and [the validation record](../testing/VIDEO_PREPARATION_RECOVERY_VALIDATION.md).

The prior preparation surface discarded the typed failure and could not recover without reopening. The current keyed source/attempt retains the returned error and exposes explicit Retry only when recoverable; new attempts clear loading/failure/prepared/player state. VID-T01 has two intended old-source failures and a passing cancellation control, then all 33 affected host cases/static/APKs/Lint pass. Four current native app surfaces pass; these are not decoded-video acceptance. PR #82 is accepted into feature integration; preserve the STOP/ownership work and wider acceptance boundary. Some remote helper failures become `IoFailure`; that does not support provider-specific diagnosis.

No current decoded-playback device matrix, seek/frame benchmark or focus acceptance is established here. These are open checks rather than fabricated newly observed failures.

## Validation and continuation

Historical `4792db8` [viewer audit](../testing/BUILT_IN_VIEWER_AUDIT.md) and [preview validation](../testing/PREVIEW_TOOLS_VALIDATION.md) distinguish acquisition/lifecycle changes from decoded playback. `PreviewPlayerLifecycleTest`, `MediaPreviewOwnershipTest` and `MediaPreviewHelperTest` cover STOP, direct sources, staging limits, IO/cancellation/cleanup, not every codec. VID-T01 is an existing U09 increment. [Current validation](../testing/VIDEO_PREPARATION_RECOVERY_VALIDATION.md) records source3b0ede6/treeaa40f2ab57da681e0e9e3135bb30ff8e26092948, 33 host cases/static/APKs/Lint in11m26s and four API34 app-surface cases in23.58s, with exact hashes and limits. [PR #82](https://github.com/DevBehindYou/Atomic-File-Manager/pull/82), final headde85c88, passes CI40115420936 and a clean guarded feature merge338f37ddd54bb679d448124a054e42148d360fb9. The [advanced intake](../roadmap/ADVANCED_BUILT_IN_PLUGINS_INTAKE.md) and its research stay separate and deferred.

## Changelog

- **v0.2 — 24 October 2026:** establish independent version and maintained record; preserve Media3 controls/ownership limits. VID-T01 preparation Retry passes host/review and selected app-surface checks and is accepted into feature integration through PR #82; real playback remains separate from implemented lifecycle work. No new engine or advanced-video acceptance is claimed.
## Focus/output policy candidate — 26 October 2026

The shared player source now delegates audio focus and becoming-noisy handling to pinned Media3 through media audio attributes and its built-in route-interruption receiver. The foreground preview lifecycle, STOP pause, release, preparation/retry behavior and staging limits stay in place. No custom focus listener, service, manifest permission or new dependency is added. Media usage applies to both audio and video; unspecified content type avoids mislabelling every file as music, film or speech.

The [focused candidate validation](../testing/MEDIA_PREVIEW_AUDIO_POLICY_VALIDATION.md) records the behavior-preserving bare-builder baseline8bdd603, seven real-player callback consumers on API27/34 and primary API research. Scoped formatting passed; configured parent host/device/CI/review gates are pending, so this is neither a tested focus fix nor complete modernized-plugin credit. Physical audio/video, audible ducking, calls, headset/Bluetooth events and API35+ top-app focus remain explicit acceptance work. Existing plugin version remainsv0.2 until a versioned, accepted release is justified.

## 7 November C011 — native focus interruption journey

The shared Audio/Video preview player gets its first real-platform focus check (Claude Code C011). The checks cover permanent loss pausing without auto-resume, transient loss suppressing and then resuming, and ducking that keeps playing at the same user volume. These run on hosted API 28 and API 34 emulators with an owned silent WAV. This is a test only; no production change. The original hosted run passed three cases each on API 28 and API 34. See the linked record for the tested source and app tree. Headset or Bluetooth unplug (becoming noisy) cannot be triggered natively without hardware, and calls are not covered. See [C011 record](../testing/PREVIEW_AUDIO_FOCUS_NATIVE_C011.md). Version stays v0.2; no VID or AUD group credit is claimed.

## Revision-aware resume (C012) — 7 November 2026

The Video preview now restores the intentional position, play/pause request and speed of an exact source revision when a player is recreated or reopened. A revision is the source id plus its modification time and size. A replacement file at the same id starts over and its stale entry is cleared. A point the file cannot reach, a finished video, or the first second at 1× is not restored.

State lives in a bounded, private SharedPreferences store (`VideoResumePreferences`, 200 entries, SHA-256 keys, versioned codec). Writes happen on pause/speed/end/STOP/close and at most every 15 s while playing, and seeking alone never writes. The shared player, staging helper and STOP pause policy are unchanged.

The [C012 record](../testing/VIDEO_RESUME_C012.md) has the 2/2 failing base control, 79 passing host cases and the new API 28/34 `video-resume-native.yml` decoded-PCM journey (pending). Rotation still closes the preview dialog in host screens, and AppContainer wiring waits on C003. These are open items, not accepted behavior. Plugin version stays v0.2.

## Native video stage candidate

The real Media3 surface sits in a bounded 16:9 frame with available dimensions and duration below it. Media3 continues to provide playback, seeking and speed. The source-recreation test checks stage geometry alongside retention of the exact revision. Prototype-specific transport and the expanded-player interaction remain open. Host and Android validation are pending.

### Revamp video transport

The regular player uses the same labeled seek and playback controls as the audio viewer. The speed menu targets the existing Media3 player. Expanded mode gives the stage more space and uses Media3’s on-screen controls. Expanding and collapsing keeps the same playback session. The Compose recreation test checks that identity and resume behavior.

The codec matrix, expanded screen visual matrix and physical focus acceptance remain open.

### Adaptive viewer sizing

The playback frame uses the decoded video proportions, including pixel aspect ratio, with prepared metadata as a fallback. The seek and playback controls follow the frame. Short windows can scroll, and expanded presentation keeps the existing Media3 player and resume session.


## VID-B03: Portrait playback and controls

The supplied 1080 by 1920 WebM reproduced a narrow playback frame on the installed phone. The first proportions candidate widened the frame but could push playback controls below the viewport. The updated video screen reserves measured space for controls, uses a compact header, and provides full screen with an Exit control and the same player instance. [Candidate and validation](https://github.com/DevBehindYou/Atomic-File-Manager/pull/201)
