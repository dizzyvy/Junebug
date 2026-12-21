# Feature access audit

This matrix records the normal user entry points for the 19 roadmap tasks after the Home and Favorites view-mode changes. `ACCESSIBLE` means the user can reach the action through visible navigation; `CONDITIONAL` means a documented edition, system, permission, or state condition applies; `AUTOMATIC` and `INTERNAL` identify behavior that does not need a manual control. View-mode controls are separate for Home, Favorites, and individual system screens.

| Task | Capability | Mobile entry point and status | Android TV entry point and status | Findings |
| --- | --- | --- | --- | --- |
| P1-01 | Search | Main navigation → Search — ACCESSIBLE | BrowseSupport search → TV search — ACCESSIBLE | Search, clear/recovery, and result actions remain in the existing route. |
| P1-02 | Library setup and indexing | Home setup cards; Settings → ROMs — ACCESSIBLE / CONDITIONAL | Home settings row → Choose directory/Rescan; failure row — ACCESSIBLE / CONDITIONAL | Setup and retry are exposed; failure and empty states depend on scan state. |
| P1-03 | Game context actions | Long-press a game card or row — ACCESSIBLE | Long-press a game card — ACCESSIBLE | Existing favorite, info, name, artwork, and launch actions use shared handlers/managers. |
| P1-04 | Custom covers | Long-press game → artwork actions — ACCESSIBLE | Long-press game → artwork actions — ACCESSIBLE | Add, replace, and remove use existing cover manager and picker paths. |
| P1-05 | Launch error recovery | Launch result/error presentation — AUTOMATIC / CONDITIONAL | Launch result/error presentation — AUTOMATIC / CONDITIONAL | Errors are surfaced by the launch flow; settings deep-link remediation remains a documented gap. |
| P1-06 | Save states | In-game menu → Save states, when core supports states — CONDITIONAL | In-game menu → Save states, when core supports states — CONDITIONAL | Not a library-level action; availability follows core support and state files. |
| P2-01 | TV navigation and focus | Not applicable to mobile | Home browse and Leanback navigation — ACCESSIBLE | Dedicated TV fragments, presenters, and preferences provide remote navigation. |
| P2-02 | Storage and SAF recovery | Settings → ROMs and Home failure/setup actions — ACCESSIBLE / CONDITIONAL | Home settings row → Choose directory/Rescan; settings — ACCESSIBLE / CONDITIONAL | Recovery controls are available when setup or storage state requires them. |
| P2-03 | Save synchronization | Settings → Misc → Save Sync — CONDITIONAL | Home Save Sync row and Settings → Misc — CONDITIONAL | Availability follows supported/configured edition and service state. |
| P2-04 | Library organization and view modes | Home → Recently Played, Favorites, Discover: shared Home list/grid; Favorites: independent list/grid; Systems → system: existing list/grid — ACCESSIBLE | Systems and game browsing use TV-specific Leanback presentation — ACCESSIBLE | Home and Favorites previously lacked a mode choice. Their modes now have separate persisted keys; individual-system controls remain unchanged. Runtime verification of the new controls is pending. |
| P2-05 | Metadata and artwork | Game cards and info; long-press → custom artwork — AUTOMATIC / ACCESSIBLE | Game cards/info; long-press → artwork — AUTOMATIC / ACCESSIBLE | Metadata/artwork loading is automatic; user-selected artwork is reachable from game actions. |
| P2-06 | Visual consistency and accessibility | Existing mobile screens/components — AUTOMATIC | Existing TV screens/components — AUTOMATIC | Cross-cutting quality work; no separate destination is expected. |
| P3-01 | Recently played games | Home → Recently Played — ACCESSIBLE | Home → Recent row when games exist — CONDITIONAL | Game launch and context actions are available from the collection. |
| P3-02 | Game information | Long-press game → Info — ACCESSIBLE | Game context menu → Info — ACCESSIBLE | Both routes reach the game details screen. |
| P3-03 | Library health | Systems → Library Health — ACCESSIBLE | Settings/system browse surfaces — ACCESSIBLE | Existing health summary is reached from the normal system navigation. |
| P3-04 | System readiness | Long-press game → Info/readiness — ACCESSIBLE / CONDITIONAL | Game menu readiness summary — ACCESSIBLE / CONDITIONAL | BIOS/core details and links depend on system/core requirements. |
| P3-05 | External emulator integration help | Top-bar Help — ACCESSIBLE | Help/settings information — ACCESSIBLE | Help explains the integration boundary; external target availability remains limited as documented. |
| P4-01 | Portable backup and restore | Settings → Misc → Portable saves — ACCESSIBLE | Settings → Misc → Portable backup — ACCESSIBLE | Export/import and recovery actions exist; physical SAF round-trip is still required to verify the reported failure. |
| P4-03 | Emulator compatibility information | System/core selection and BIOS settings; inventory is documentation — CONDITIONAL / INTERNAL | Core/BIOS settings; compatibility inventory is documentation — CONDITIONAL / INTERNAL | Compatibility is limited to configurations listed and verified in the compatibility inventory. |

## Validation boundary

This audit traces source-level navigation and controls; it does not replace device interaction testing. The user has reported runtime verification for P2-01, P2-02, P2-03, P2-05, P2-06, P3-01 through P3-05, and P4-03. The newly added Home and Favorites view controls still need user runtime verification. P4-01 remains open until the user successfully exports and restores a freshly created archive through the device document provider.
