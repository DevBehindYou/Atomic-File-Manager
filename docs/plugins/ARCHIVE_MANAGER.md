# Archive manager — v0.2

Starting Atomic plugin version: **v0.2**, recorded 24 October 2026. See [record/version rules](README.md). It does not rename library versions or certify every format/provider.

Source inspected: `ecf1dc5834c125c9612be74128fc4ac34e65a046` (24 October 2026). The version-only increment changes inventory metadata, not the linked viewer engines.

## Implementation, features and limits

[ArchiveFormats.kt](../../app/src/main/kotlin/com/devbehindyou/atomicfilemanager/domain/usecase/ArchiveFormats.kt) recognizes ZIP, TAR, TAR.GZ/BZ2/XZ, GZ/BZ2/XZ, 7z and RAR. Listing streams headers; 7z uses an owned seekable spool. Recognition is separate from successful/encrypted/multipart support. [InspectArchiveUseCase.kt](../../app/src/main/kotlin/com/devbehindyou/atomicfilemanager/domain/usecase/InspectArchiveUseCase.kt) inspects entries; [ArchiveOperationsHelper.kt](../../app/src/main/kotlin/com/devbehindyou/atomicfilemanager/domain/usecase/ArchiveOperationsHelper.kt) creates ZIPs/extracts through existing progress and staged publication.

Password ZIP reads use the existing zip4j path and memory-consumed passwords. This does not add password handling to other formats. RAR is read-only here; valid variants need representative fixtures. Code bounds include 100,000 entries, a 10 GiB extraction ceiling and ZIP-creation depth/cycle guards. Unsafe paths, collisions, cancellation and corruption have rejection/cleanup paths preserving unrelated files.

Creation is ZIP, not arbitrary format creation/update. Encryption/multipart, symlink/case-collision semantics, provider behavior and genuine pause/resume remain unaccepted. Guard ceilings are not complete bomb/security certification. A dependency declaration is not valid-RAR/encryption acceptance or a license review.

## Tasks

| ID | Priority / state | Task and exit evidence |
| --- | --- | --- |
| ARC-T01 | P0 / open acceptance | Valid/corrupt/encrypted formats across backends; traversal/absolute paths/symlinks/duplicates/case collisions/bombs/low space/interruption/overwrite |
| ARC-T02 | P0 / open acceptance | Actual process-kill journal repair/publication/cleanup preserving unrelated files; host simulations and physical acceptance separately |
| ARC-T03 | P1 / deferred audit/research | Browse/extract/create/modify/encrypted-read/write/multipart matrix; engine/API/size/license/security evaluation |
| ARC-T04 | P1 / deferred | Supported entry search/sort/selection and creation controls; pause/resume/ETA only when real and meaningful |

## Bugs and risks

Retain existing integrity/ancestry fixes; do not duplicate completed work because the future intake requests similar protection. No new archive bug is reproduced here; assign `ARC-Bnn` to a future confirmed failure with evidence. RAR recognition plus corrupt-input rejection is not valid-RAR acceptance. Process death, provider publication/aliases/collisions and malicious formats remain open gates.

## Validation and continuation

`ArchiveFormatsTest`, `ArchiveOperationsTest` and `ArchiveIntegrityTest` include dispatch, TAR/compressor/7z paths, password ZIP/AES, traversal/collision/corrupt/cancel cleanup, opaque IDs and recursive destinations. Read the [existing plan](../roadmap/FEATURE_UPGRADE_PLAN.md), [progress](../roadmap/FEATURE_UPGRADE_PROGRESS.md) and exact PR records for accepted source. This baseline runs no new compression/extraction/device mutation and grants no milestone credit. U11/U13 and the [advanced intake](../roadmap/ADVANCED_BUILT_IN_PLUGINS_INTAKE.md) remain incomplete. New evidence must name exact source/fixtures/providers.

## Changelog

- **v0.2 — 24 October 2026:** establish independent version and maintained format/task/bug/risk/evidence record. No new engine, encrypted writes or complete archive-safety claim is introduced.
## Inspection identity/cancellation candidate — 26 October 2026

ARC-R01 is a source-backed browse risk: `InspectArchiveUseCase` accepts repeated normalized entry paths, while the actual archive list uses each returned path as its lazy-row key. Repeated TAR file headers or ZIP slash aliases can therefore supply duplicate browse identities. ARC-R02 is a source-backed lifetime risk: inspection catches `CancellationException` as corruption and has no cooperative per-header cancellation checkpoint. Existing extraction collision/cancellation guards do not establish the inspection contract. Neither is called a newly reproduced bug until the frozen parent baseline is executed.

Frozen test-only baseline `11f4a85549979f1614cff95b858c01ecb7fa7a1a` adds six actual-inspector/real TAR and ZIP consumers. Four target repeated identities, normalized slash aliases, stream cancellation propagation and bounded post-cancel header scanning; two controls preserve distinct nested basenames/archive order and denied acquisition. Source correction `8bbd595` rejects duplicate normalized browse paths through the existing `SuspiciousArchive` failure/UI, checks cancellation between entries and rethrows cancellation while existing stream/archive scopes close. The final candidate includes the identical corrected baseline file; no engine, extraction, password/publication, destination, dependency or permission behavior is changed.

The additional path set is bounded by the existing 100,000-entry ceiling and indexes the same path strings held by entries; no process-memory/performance measurement is inferred. Duplicate directory headers are conservatively rejected too. This is exact browse-key normalization (backslash-to-slash and current leading-slash handling), not case-folding, filesystem alias equivalence or complete archive-path policy. Synchronous decoder/header work may remain noninterruptible until a checkpoint. Full bombs/ratios/depth/symlink/case/security/provider/process-kill and performance acceptance remain open.

See [the candidate validation record](../testing/ARCHIVE_INSPECTION_CANDIDATE.md). Scoped formatting/diff checks pass; no Gradle, native, CI or integration test has run for this candidate. ARC-T01–T04, ARC1–ARC5 and version v0.2 remain as previously tracked; no complete capability-group credit is earned.

- **26 October 2026, v0.2 candidate:** retain test-first inspection identity/lifetime contracts and the small source correction separately from accepted extraction safeguards. Preserve all wider format, browse/actions, mutation and physical acceptance tasks.

## Scoped acceptance, 6 November 2026

Duplicate-path rejection and inspection cancellation passed host checks. The FILE inspection case passed on each API 28 and 34 emulator. PR #92 merged into feature integration as `ac668e5`. ARC1–ARC5 and wider archive workflows remain open. [Validation record](../testing/ARCHIVE_INSPECTION_CANDIDATE.md)

### Native revamp archive browser

- The extraction review uses a centered title with a visible Close button, a grouped destination label and picker, and wrapping footer actions. Its native journey checks the title alignment and both dismissal controls while retaining the original archive and any explicitly created folder.

The contents card shows the real inspected entry count. Browse explicit and implicit folders one level at a time, move up with the button or Back, and open individual entry details. The detail sheet retains the original archive path and reports the inspected size metadata. Folder grouping only affects display. It does not feed paths to the extraction engine.

The archive extraction review defaults to the parent folder and can select another existing destination through the shared folder picker. The review validates folder identity and writable, rename-capable access before queuing extraction. On a writable local destination, New folder opens the existing filename validation form. Confirming creation makes the folder and opens it in the picker. Extract here remains a separate confirmation. A previously created folder stays in place if the user cancels extraction.

- **7 December 2026:** Added explicit local destination creation to the extraction review. No archive-format or engine changes. Automatic destination staging, wider provider validation and the visual matrix remain open.


## v0.3 — Archive screen audit

| Screen | Audit and change |
| --- | --- |
| Archive contents and folders | Added a cancellable name filter scoped to the current archive folder. Empty folders and empty search results have distinct messages. Close or Back clears the filter; entering another folder resets it. |
| Entry details | Filtered rows still open the original entry path and metadata. The existing TAR regression covers duplicate names in different folders. |
| Extraction review and destination | The pending review layout and new-folder chooser stay on their existing stack. The archive and destination are rechecked before queueing extraction. Password, cancellation and source integrity retain their native tests. |

The v0.3 update includes archive folder search and the updated extraction review. [PR #195](https://github.com/DevBehindYou/Atomic-File-Manager/pull/195)
