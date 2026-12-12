# WatchShelf — Master Product, UX/UI & Technical Architecture Blueprint

**Version:** 1.0 (Reflects Implemented Codebase + Production Extension Spec)  
**Product Name:** WatchShelf  
**Package / Application ID:** Namespace `com.example` · Application ID `com.aistudio.watchshelf.vkwpmz`  
**Primary Platform:** Native Android (Kotlin · Jetpack Compose · Material 3 · Min SDK 24 / Target SDK 36)  
**Storage Model:** 100% Device-Local, Offline-First Persistence (Room SQLite + Jetpack DataStore Preferences)  

---

## 1. Executive Overview & Core Value Proposition

### 1.1 App Purpose
**WatchShelf** is a privacy-first, device-local YouTube video and playlist organizer built to replace cluttered browser tabs, buried YouTube "Watch Later" lists, and ephemeral chat self-messages with a clean, visual, color-coded bookshelf. Users save YouTube videos, Shorts, Live streams, and Playlists in seconds—via paste, clipboard detection, or the Android Share Sheet—enrich them automatically via YouTube oEmbed metadata, organize them into custom color-coded folders, filter by watched status, protect their library with a local PIN/password lock, personalize the backdrop with a frosted custom wallpaper, and export portable `.zip` backups.

### 1.2 Target Audience
- **Intentional Learners & Researchers:** Developers, students, and creators curating tutorials, lectures, and reference playlists by topic.
- **Heavy YouTube Viewers:** Users who routinely exceed YouTube's native playlist ergonomics or want lightweight multi-folder triage without YouTube algorithm clutter.
- **Privacy-Conscious Mobile Users:** Individuals who want zero account sign-in, zero cloud tracking, and optional PIN/password app-lock protection for saved media.

### 1.3 Primary Problems Solved
| Problem | WatchShelf Solution |
| :--- | :--- |
| YouTube's built-in "Watch Later" becomes an unsearchable dumping ground | Custom unlimited folders with 14 color tags, live keyword search, and `All / To Watch / Watched` filters |
| Dirty tracking parameters (`?si=`, `?pp=`, `?feature=share`, `&index=`) break or clutter saved links | Deterministic `java.net.URI` parser strips tracking params and normalizes canonical Video & Playlist URLs |
| Multi-step friction when saving videos found inside YouTube or browsers | One-tap clipboard paste button plus `ACTION_SEND` Android Share Sheet receiver (`singleTask`) |
| Embedded video players fail age/copyright/playback restrictions | Tapping any thumbnail delegates directly to the native YouTube app (`vnd.youtube:` / `com.google.android.youtube`) with automatic HTTPS browser fallback |
| Shared devices expose private watch lists | PBKDF2-HMAC-SHA256 App Lock (4-digit PIN, 6-digit PIN, or alphanumeric password) with auto-lock on backgrounding and adjustable frosted glass wallpaper blur |
| Risk of losing curated local collections across device wipes | Zero-permission SAF `.zip` export bundling folders, videos, preferences, and custom wallpaper |

### 1.4 Platform Targets
- **Implemented Primary Target:** Native Android (`minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`), responsive across compact phones (`< 600.dp`), foldables, and tablets/ChromeOS (`>= 600.dp` sidebar layout and up to 3-column adaptive grid).
- **Cross-Platform Parity Design:** All business logic, normalized URL parsing, JSON backup schema (`schemaVersion: 1`), and dual-theme visual tokens are decoupled from platform UI so companion **Web (PWA)**, **iOS (SwiftUI)**, or **Desktop** clients can share identical data models and import/export `.zip` archives.

### 1.5 Key Differentiators
1. **Zero-Account, Zero-Permission Architecture:** No sign-in wall, no analytics telemetry, and zero dangerous runtime permissions (`PickVisualMedia` photo picker + `CreateDocument` SAF picker).
2. **Dual Signature Visual Identity:** Instant runtime toggling between **Dark Shelf** (`#141414` charcoal canvas) and **Warm Cream** (`#FAF6EE` editorial paper) anchored by **Burnt Orange** (`#E85D1A`).
3. **First-Class Playlist Cards Alongside Videos:** Playlists (`/playlist?list=...`) are stored, enriched via oEmbed, badged, organized, and launched natively without database migrations.
4. **Hardware-Accelerated Frosted Wallpaper & Privacy Lock:** User-selected wallpaper renders behind both the dashboard and the lock modal with live `0/10–10/10` Gaussian blur scaling.

---

## 2. User Experience (UX) & User Journeys

### 2.1 Core User Personas
1. **"The Focused Builder" (Compact Phone, Daily Capture):** Shares coding videos from the YouTube app via Android Share Sheet into `Watch Later`, taps cards on commute to open in YouTube, and marks them `Watched` with one tap.
2. **"The Curated Archivist" (Tablet / Foldable, Multi-Folder Triage):** Uses the two-pane desktop-like sidebar (`>= 600.dp`), color-codes topics (e.g., Cobalt Blue for Design, Emerald for Finance, Gold for Rewatch), searches titles/channels, and exports periodic `.zip` backups.
3. **"The Private Viewer" (Shared Device):** Enables 4-digit or 6-digit PIN App Lock with `Lock when minimized` enabled, applies a custom frosted wallpaper at `6/10` blur, and taps `Lock Now` before handing over the phone.

### 2.2 Primary User Journeys & State Transitions

#### Journey A: Onboarding & Cold Launch
1. **Pre-Loaded State (`!securityState.isSecurityLoaded`):** Blank theme-colored surface prevents flashing unlocked content before DataStore security preferences load.
2. **Seeded Defaults (`MainViewModel.init` -> `repository.ensureSeeded()`):** If `folders` table is empty, a Room `@Transaction` seeds three starter folders:
   - `Unsorted` (`0xFF6B7280`, `isDefault = true`, `sortOrder = 0`)
   - `Watch Later` (`0xFF3B82F6`, `isDefault = false`, `sortOrder = 1`)
   - `Rewatch` (`0xFFEAB308`, `isDefault = false`, `sortOrder = 2`)
3. **App Lock Gate:** If `config.isEnabled` (both `app_lock_enabled == true` and valid salted hash exists), `isLocked` initializes to `true`, blurring the underlying `Scaffold` and presenting `AppLockModal` over the frosted backdrop.

#### Journey B: Video & Playlist Capture Loop
1. **Manual Entry / Clipboard Paste:**
   - User types/pastes a URL into `youtube_url_input` or taps the `ContentPaste` icon (`paste_url_button`).
   - Clipboard text is validated via `YouTubeUrlParser.parseInput(clipText)`. If blank or invalid, `ShelfSnackbarEvent.ClipboardEmpty` shows `"No YouTube link found on clipboard"`. If valid, it populates the input field and clears any previous error.
   - User taps `Save` (`save_link_button`) or presses IME `Done`:
     - Keyboard focus clears (`focusManager.clearFocus()`).
     - `YouTubeUrlParser.parseInput(raw)` normalizes the link (stripping `si`, `pp`, `feature`, `index`, `t`, etc.) into a `YouTubeParsedTarget`.
     - **Invalid URL:** Inline error displays below the text bar (`"Please enter a valid YouTube video, Shorts, or playlist link."`). Input text is preserved for user correction.
     - **New Item (`SaveVideoResult.Saved`):** Inserted into the currently selected folder (or `Unsorted` if viewing `All`) with immediate fallback title (`YouTube Video (<id>)` or `YouTube Playlist (<id>)`) and deterministic thumbnail URL (`hqdefault.jpg` for videos, empty for playlists until oEmbed resolves). Input clears, snackbar announces `"Video saved to <Folder>"`, and a background coroutine fetches `title`, `author_name`, and `thumbnail_url` via YouTube oEmbed (`YouTubeMetadataFetcher`), updating Room reactively.
     - **Duplicate Item (`SaveVideoResult.AlreadySaved`):** Detected via unique `videoId` index. If the user is viewing a specific folder, the existing item moves into that folder; otherwise it retains its folder. Input clears and snackbar announces `"Already saved — moved to <Folder>"`.
2. **Android Share Sheet (`ACTION_SEND`):**
   - `MainActivity` (`launchMode="singleTask"`) intercepts `ACTION_SEND` (`text/plain`) in `onCreate` and `onNewIntent`, extracts `Intent.EXTRA_TEXT`, removes the extra to prevent replay on configuration change, and triggers `viewModel.handleSharedText(...)`.
   - Invalid shared text triggers snackbar `"Please enter a valid YouTube video, Shorts, or playlist link."`; valid text saves directly and runs background oEmbed enrichment.

#### Journey C: Consumption, Filtering & Organization Loop
1. **Playback:** Tapping any video/playlist thumbnail (`video_thumbnail_<id>`) calls `YouTubeLauncher.openVideo`:
   - Videos fire `Intent(ACTION_VIEW, "vnd.youtube:<id>")`; Playlists fire `Intent(ACTION_VIEW, "https://www.youtube.com/playlist?list=<id>")` targeted to `com.google.android.youtube`.
   - On `ActivityNotFoundException` or `SecurityException`, falls back to a standard `https://` browser `ACTION_VIEW` intent.
   - If no handler exists on the device, a snackbar reports `"Could not open video link"`.
2. **Folder Management:**
   - Tapping a folder tab/row scopes the grid/list to that folder and updates `All / To Watch / Watched` pill counts dynamically.
   - Tapping `+ New Folder` opens `FolderEditorDialog` with a pre-cycled default color from `FolderColorPalette`.
   - Tapping the edit pencil icon on any custom or default folder opens `FolderEditorDialog` pre-populated with its name and swatch. Default folder (`Unsorted`) hides the `Delete` button (`canDelete = !editingFolder.isDefault`). Deleting a custom folder atomically moves all its videos to `Unsorted` via `deleteFolderSafely()`.
3. **Card Actions:**
   - **Quick Folder Switcher Pill:** Tapping the folder badge dropdown opens an inline `DropdownMenu` listing all folders with color dots; selecting one moves the item immediately in Room.
   - **Watched Toggle:** Tapping the checkmark dims the thumbnail (`alpha = 0.72f` grid / `0.7f` list), shifts title text to `onSurfaceVariant`, adds a top-right `"Watched"` pill on grid thumbnails, and updates filter counts.
   - **Delete with Undo:** Tapping trash deletes the row and emits `VideoDeleted` snackbar with `"Undo"` (`SnackbarDuration.Long`). Clicking Undo re-inserts the video into its original folder (or `Unsorted` if that folder was subsequently deleted).
4. **Search & View Toggle:**
   - Live case-insensitive substring matching across `video.title` and `video.channelName`, scoped to the selected folder and watched filter.
   - Top header layout button crossfades (`220ms`) between multi-column **Grid** and **Compact List**.

#### Journey D: Settings, Security, Custom Wallpaper & Backup
1. **Opening Settings:** Tapping the settings gear icon (`security_settings_button`) in the header opens `SecuritySettingsSheet` (`ModalBottomSheet`, `skipPartiallyExpanded = true`).
2. **Configuring App Lock:**
   - App Lock is **disabled until the user configures a credential** (`hasCredential == true`).
   - Toggling `Enable App Lock` ON when no credential exists transitions the sheet inline to `SecuritySheetMode.SETUP_CREDENTIAL`: user selects `4-Digit PIN`, `6-Digit PIN`, or `Custom Password`, enters + confirms secret (digit-filtered and length-capped for PINs; >= 4 chars for password), and taps `Save Credential`.
   - Toggling App Lock OFF while enabled transitions to `SecuritySheetMode.VERIFY_TO_DISABLE` requiring current credential verification before disabling.
   - Additional controls: `Change PIN / Password`, `Lock Now` (immediately closes sheet and engages lock screen), `Lock when minimized` (`onStop` when `!isChangingConfigurations`), `Confirmation step` (require tapping `Unlock` instead of auto-submitting at PIN length), and `Haptic feedback on error`.
3. **Custom Wallpaper & Blur:**
   - `Wallpaper Blur` slider (`0/10` to `10/10`, 9 discrete steps, default `5/10`) adjusts blur radius `(level * 3).dp` (up to `30.dp`) across the custom wallpaper and the locked dashboard backdrop.
   - Below the slider, **Custom Wallpaper** displays active status, `Choose Image` (launches `PickVisualMedia(ImageOnly)`), and `Clear` (visible when a custom wallpaper is active; deletes file and clears DataStore key).
4. **Local ZIP Backup:**
   - Tapping `Export Backup (.zip)` opens Android's system Save As picker (`CreateDocument("application/zip")`) pre-filled with `watchshelf-backup-YYYYMMDD-HHmm.zip`. Canceling is a silent no-op; completing shows a spinner during export and emits `BackupExported` or `BackupFailed` snackbar.

#### Journey E: Unlock & Edge Cases
- **Auto-Verify vs. Confirmation Step:** When `confirmationStep == false` and auth type is `PIN_4` or `PIN_6`, entering the 4th/6th digit auto-runs PBKDF2 verification. When `confirmationStep == true` or `authType == PASSWORD`, verification runs on tapping `Unlock` (or IME `Done`).
- **Validation Failure:** Clears `enteredSecret`, displays inline error text (`Incorrect PIN — please try again` or `Incorrect password — please try again`), triggers a 360ms horizontal damped shake keyframe animation (`-26 -> +26 -> -18 -> +18 -> -10 -> 0` px), and fires `HapticFeedbackType.LongPress` if enabled.
- **Cancel Button on Lock Modal:** Clears `enteredSecret` and error text while keeping the lock overlay active (`isLocked == true`) so users cannot bypass authentication.
- **Empty States (3 Context-Aware Variants):**
  1. Empty library (`totalVideoCount == 0`): `VideoLibrary` icon — *"Your WatchShelf is empty"*.
  2. Active search or watched filter yielding 0 items: `Search` icon — *"No matching videos"*.
  3. Empty custom folder: `BookmarkBorder` icon — *"No videos in this folder yet"*.

---

## 3. UI Design System & Visual Direction

### 3.1 Aesthetic Direction
**Tactile Editorial Organizer:** Clean, high-contrast utility inspired by physical bookshelves and modern desktop media managers. Sharp card boundaries (`1.dp` hairline outlines), generous 16:9 thumbnail focal areas, subtle translucent folder pills, and a single vibrant accent (**Burnt Orange `#E85D1A`**) that unifies both Dark and Cream themes without neon clutter.

### 3.2 Dual Color System (Exact Hex Tokens)

#### Signature Accent (Shared Across Themes)
| Token | Hex | Usage |
| :--- | :--- | :--- |
| `BurntOrange` (`primary` / `secondary`) | `#E85D1A` | Primary CTAs (`Save`, `Unlock`, `Save Credential`), active toggle tracks, Play icon brand badge, active filter borders |
| `BurntOrangePressed` | `#D14F10` | Pressed/interactive accent reference |
| `onPrimary` / `onSecondary` | `#FFFFFF` | Text and icons on Burnt Orange controls |

#### Theme 1: Dark Shelf (`ThemeMode.DARK_SHELF` — Default)
| Role | Token Name | Hex | Usage |
| :--- | :--- | :--- | :--- |
| `background` | `DarkCanvas` | `#141414` | Root canvas, sidebar, header (when no custom wallpaper) |
| `surface` / `surfaceContainer` | `DarkSurface` | `#1E1E1E` | Video cards, text inputs, dialogs, modal sheets, lock card |
| `surfaceVariant` | `DarkSurfaceVariant` | `#26262A` | Selected folder tabs, empty-state emblem, PIN display, keypad buttons |
| `surfaceContainerHigh` | `DarkSurfaceHigh` | `#2D2D32` | Elevated surface containers |
| `outline` | `DarkOutline` | `#303036` | Card borders, input outlines, chip borders |
| `outlineVariant` | `DarkOutlineVariant` | `#25252A` | Horizontal/vertical dividers, subtle borders |
| `onBackground` / `onSurface` | `DarkOnBackground` | `#F5F5F7` | Primary headings, video titles, body copy |
| `onSurfaceVariant` | `DarkOnSurfaceVariant` | `#A0A0AA` | Channel names, counts, placeholders, inactive icons |
| `primaryContainer` | `DarkPrimaryContainer` | `#3C1E10` | Selected filter pills, selected auth-type chips, lock emblem bg |
| `onPrimaryContainer` | `DarkOnPrimaryContainer` | `#FFC1A4` | Text inside active primary containers |
| `error` | `DarkError` | `#F25555` | URL/credential validation errors, destructive buttons |

#### Theme 2: Warm Cream (`ThemeMode.WARM_CREAM`)
| Role | Token Name | Hex | Usage |
| :--- | :--- | :--- | :--- |
| `background` | `CreamCanvas` | `#FAF6EE` | Editorial warm cream root canvas |
| `surface` | `CreamSurface` | `#FFFFFF` | Crisp white cards, text fields, modals, sheets |
| `surfaceVariant` / `surfaceContainer` | `CreamSurfaceVariant` | `#F2ECE0` | Selected folder chips, input backdrops, keypad buttons |
| `surfaceContainerHigh` | `CreamSurfaceHigh` | `#E9E1D2` | Elevated surface containers |
| `outline` | `CreamOutline` | `#E0D6C5` | Card & button hairline borders |
| `outlineVariant` | `CreamOutlineVariant` | `#ECE4D6` | Section dividers |
| `onBackground` / `onSurface` | `CreamOnBackground` | `#1F1B16` | Deep warm espresso ink for primary text |
| `onSurfaceVariant` | `CreamOnSurfaceVariant` | `#6B6257` | Muted taupe secondary labels |
| `primaryContainer` | `CreamPrimaryContainer` | `#FFE7DB` | Soft peach tint for active pills/chips |
| `onPrimaryContainer` | `CreamOnPrimaryContainer` | `#7D2900` | High-contrast burnt umber text on active containers |
| `error` | `CreamError` | `#D93829` | Error messages & Clear/Delete actions |

#### 14 Curated Folder Swatch Colors (`FolderColorPalette`)
Rendered as a 2x7 grid (`40.dp` touch target, `34.dp` visual circle, `2.5.dp` `onSurface` selection ring):
1. `#E85D1A` (Burnt Orange) · 2. `#EF4444` (Coral Red) · 3. `#F59E0B` (Amber) · 4. `#EAB308` (Gold) · 5. `#84CC16` (Lime Green) · 6. `#22C55E` (Emerald) · 7. `#14B8A6` (Teal) · 8. `#06B6D4` (Cyan) · 9. `#3B82F6` (Cobalt Blue) · 10. `#6366F1` (Indigo) · 11. `#A855F7` (Violet) · 12. `#EC4899` (Magenta) · 13. `#92542A` (Warm Brown) · 14. `#6B7280` (Slate Gray)

### 3.3 Typography Scale (`WatchShelfTypography`)
Bundled local `.ttf` fonts in `res/font/` (`space_grotesk.ttf` for geometric display/numerical clarity; `plus_jakarta_sans.ttf` for legible UI body and card titles):
| Style | Font Family | Weight | Size / Line Height | Letter Spacing | Primary Usage |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `headlineSmall` | Space Grotesk | Bold (700) | `22.sp / 28.sp` | `-0.3.sp` | `Unlock WatchShelf` modal title |
| `titleLarge` | Space Grotesk | SemiBold (600) | `19.sp / 26.sp` | `-0.2.sp` | `WatchShelf` header, sheet/dialog titles |
| `titleMedium` | Plus Jakarta Sans | SemiBold (600) | `15.sp / 21.sp` | `0.sp` | Grid card video titles, settings section headers |
| `titleSmall` | Plus Jakarta Sans | SemiBold (600) | `13.sp / 18.sp` | `0.1.sp` | Compact list video titles |
| `bodyLarge` | Plus Jakarta Sans | Normal (400) | `15.sp / 22.sp` | `0.sp` | Primary body copy |
| `bodyMedium` | Plus Jakarta Sans | Normal (400) | `14.sp / 20.sp` | `0.1.sp` | Placeholders, dropdown items, lock guidance |
| `bodySmall` | Plus Jakarta Sans | Normal (400) | `12.sp / 16.sp` | `0.2.sp` | Channel names, settings subtitles, error text |
| `labelLarge` | Plus Jakarta Sans | SemiBold (600) | `13.sp / 18.sp` | `0.1.sp` | Buttons, folder chip names |
| `labelMedium` | Plus Jakarta Sans | Medium (500) | `12.sp / 16.sp` | `0.2.sp` | Folder switcher pills, filter pills |
| `labelSmall` | Space Grotesk | Medium (500) | `11.sp / 14.sp` | `0.2.sp` | Counts, `Playlist` / `Watched` overlay badges |

### 3.4 Shape System & Spacing Grid
- **Shapes (`WatchShelfShapes`):** `small = 10.dp` (chips, sidebar rows, mini thumbs), `medium = 14.dp` (video cards, keypad buttons, PIN display), `large = 18.dp`, `extraLarge = 24.dp` (dialogs `20.dp`, lock modal `22.dp`).
- **Spacing & Touch Targets:** Base `8.dp` grid (`16.dp` outer horizontal gutter, `14.dp` grid gap, `10.dp` compact list gap). All interactive icons, pills, and buttons enforce `Modifier.minimumInteractiveComponentSize()` (`>= 48.dp x 48.dp` accessible touch targets).

### 3.5 Responsive Layout & Screen Anatomy
- **Adaptive Breakpoints (`BoxWithConstraints` inside `Scaffold` with `WindowInsets.safeDrawing`):**
  - **Compact (`maxWidth < 520.dp`):** Horizontal scrollable `FolderHorizontalStrip` below header + 1-column video grid or compact list.
  - **Medium (`520.dp <= maxWidth < 600.dp`):** Horizontal folder strip + 2-column video grid.
  - **Wide / Tablet / Foldable (`maxWidth >= 600.dp`):** Persistent `248.dp`-wide left `FolderSidebar` separated by `VerticalDivider` + right content pane with 2 columns (`600–1019.dp`) or 3 columns (`>= 1020.dp`).
- **Header (`TopShelfHeader`):** Top row with `34.dp` Burnt Orange rounded-square Play emblem + `"WatchShelf"` title on left; `Settings` gear (`primary` tinted when App Lock is active), `Grid/List` view toggle, and `Light/Dark` theme toggle on right. Second row houses the `OutlinedTextField` (with conditional `Clear` X + `Paste` icon) paired with a `54.dp`-tall Burnt Orange `Save` button.
- **Video Grid Card (`VideoGridCard`):** `14.dp` bordered card -> 16:9 clipped thumbnail with subtle top-to-bottom dark gradient scrim (`0.08 -> 0.34` black alpha), centered `50.dp` dark translucent Play circle (`1.5.dp` white border), optional top-left `"Playlist"` pill (`PlaylistPlay` icon + label), optional top-right `"Watched"` pill -> body padding (`14.dp x 12.dp`) with max-2-line title, 1-line channel, and footer row (`FolderQuickSwitcher` pill on left; `Watched` checkmark + `Delete` trash on right).
- **Compact List Card (`VideoCompactListItem`):** Single-row `10.dp`-padded card with `124.dp`-wide 16:9 mini thumbnail (`34.dp` Play circle + optional `"Playlist"` badge) on left, title/channel/footer actions on right.
- **Frosted Wallpaper Layering:** When `customWallpaperPath != null`, root `Box` renders `AsyncImage(File(path), ContentScale.Crop)` with `Modifier.blur((wallpaperBlur * 3).dp)`, overlaid by `MaterialTheme.colorScheme.background.copy(alpha = 0.62f)`. `Scaffold`, `TopShelfHeader`, and `FolderSidebar` switch to `Color.Transparent` so the frosted image spans cleanly edge-to-edge behind both the main workspace and `AppLockModal`.

### 3.6 Motion & Feedback
- **View Switching:** `Crossfade(animationSpec = tween(220))` between Grid and Compact List.
- **Lock Overlay:** `AnimatedVisibility` `fadeIn` / `fadeOut` (`180ms` tween).
- **Failed Unlock Shake:** `Animatable(0f)` horizontal translation keyframe burst over `360ms` paired with optional `HapticFeedbackType.LongPress`.
- **Transient Feedback:** Material 3 `SnackbarHost` supporting short confirmations and long-duration `Undo` on video deletion.

---

## 4. Core Features & Functional Mechanics (In-Depth)

### 4.1 YouTube URL Normalization & Playlist Parsing (`YouTubeUrlParser`)
- **Accepted Inputs:**
  - Raw 11-char video ID (`^[A-Za-z0-9_-]{11}$`)
  - Share text blobs containing a YouTube URL (`(?:https?://)?(?:www\.|m\.|music\.)?(?:youtube\.com|youtu\.be)...`)
  - Short links (`youtu.be/<id>?si=...&t=...`)
  - Path routes (`/shorts/<id>`, `/live/<id>`, `/embed/<id>`, `/v/<id>`)
  - Standard watch URLs (`/watch?v=<id>&list=...&index=...&si=...`) -> resolves `v` as a video card and strips tracking/playlist context params
  - Pure playlist URLs (`/playlist?list=<playlistId>&si=...`, or `/watch?list=<playlistId>` without `v=`) -> matches `PLAYLIST_ID_REGEX = ^[A-Za-z0-9_-]{10,64}$`
- **Query Parameter Stripping:** `parseQueryParams` inspects `URI.rawQuery` and retains **only** `v` and `list` (first occurrence), discarding `si`, `pp`, `feature`, `index`, `t`, `ab_channel`, etc.
- **Canonical Storage Representation:**
  - **Video:** `storageId = "<videoId>"`, `isPlaylist = false`, `watchUrl = "https://www.youtube.com/watch?v=$videoId"`, `thumbnailUrl = "https://img.youtube.com/vi/$videoId/hqdefault.jpg"`.
  - **Playlist:** `storageId = "playlist:<playlistId>"`, `isPlaylist = true`, `watchUrl = "https://www.youtube.com/playlist?list=$playlistId"`, `thumbnailUrl = ""` (populated asynchronously if oEmbed returns `thumbnail_url`).

### 4.2 Asynchronous Metadata Enrichment (`YouTubeMetadataFetcher`)
- **HTTP Client:** OkHttp (`6s` connect timeout, `6s` read timeout).
- **Endpoint:** `https://www.youtube.com/oembed?url=<URLEncoded(watchUrl)>&format=json`.
- **Behavior:** Non-blocking coroutine launched after `SaveVideoResult.Saved` (or `AlreadySaved` when `channelName` is blank). Parses `title`, `author_name`, and `thumbnail_url`; if `title` is non-empty, executes `dao.updateVideoMetadataWithThumbnail(...)`, which preserves the existing `thumbnailUrl` when oEmbed's `thumbnail_url` is blank (`CASE WHEN :thumbnailUrl != ''`). Fails silently on offline/network errors so the saved card remains usable with its fallback title.

### 4.3 External Playback Delegation (`YouTubeLauncher`)
- **Playlists (`isPlaylistStorageId(videoId)`):** Attempts `Intent(ACTION_VIEW, Uri.parse(watchUrl))` explicitly targeted at `com.google.android.youtube` (`FLAG_ACTIVITY_NEW_TASK`).
- **Videos:** Attempts `Intent(ACTION_VIEW, Uri.parse("vnd.youtube:$videoId"))`.
- **Fallback:** Catches `ActivityNotFoundException` / `SecurityException` and retries an untargeted `Intent(ACTION_VIEW, Uri.parse(watchUrl))` to open in the user's browser. Manifest `<queries>` declares `com.google.android.youtube` and `https` `VIEW` intents for Android 11+ package visibility.

### 4.4 Reactive Filtering, Search & Folder CRUD (`MainViewModel` + `ShelfDao`)
- **Reactive Stream Composition:** Room `Flow<List<FolderEntity>>` and `Flow<List<VideoEntity>>` combine with DataStore `themeMode`/`viewLayoutMode` and mutable filter `StateFlow`s (`selectedFolderId`, `searchQuery`, `watchedFilter`, `urlInput`, `urlErrorRes`, `folderDialog`) into a single `StateFlow<WatchShelfUiState>` (`SharingStarted.WhileSubscribed(5000)`).
- **Scoped Counts:** `unwatchedCount` and `watchedCount` reflect items within `activeSelectedFolderId`, while folder tabs/rows display total items per folder.
- **Safe Folder Deletion:** `ShelfDao.deleteFolderSafely(folderId)` runs in a Room `@Transaction`: rejects if `target.isDefault == true`, reassigns all child videos (`UPDATE videos SET folderId = :toFolderId WHERE folderId = :fromFolderId`) to the default folder (`Unsorted`), and deletes the folder—respecting the `ForeignKey.RESTRICT` constraint.

### 4.5 Cryptographic App Lock (`SecurityCryptoHelper` + `PreferencesStore`)
- **Key Derivation:** PBKDF2 with `PBKDF2WithHmacSHA256`, `16-byte` `SecureRandom` salt, `30,000` iterations, `256-bit` derived key, stored as lowercase hex strings (`secret_salt`, `secret_hash`) in DataStore. Raw secrets are never stored and intermediate `CharArray` / `PBEKeySpec` buffers are zeroed in `finally` blocks.
- **Constant-Time Verification:** `MessageDigest.isEqual(actualHash, expectedHash)` prevents timing side-channel leaks.
- **Lifecycle Enforcement:** `MainActivity.onStop()` calls `viewModel.onAppBackgrounded()` only when `!isChangingConfigurations` (preventing false lockouts on screen rotation). `onAppBackgrounded()` locks immediately if `config.isEnabled && config.lockOnResume`.

### 4.6 Custom Wallpaper Persistence (`PreferencesStore`)
- **Import Flow:** `ActivityResultContracts.PickVisualMedia(ImageOnly)` returns a transient content `Uri`. `saveCustomWallpaperFromUri(uri)` streams bytes on `Dispatchers.IO` into `context.filesDir/wallpapers/wallpaper_<timestamp>.jpg` (using a unique timestamp filename ensures Coil cache invalidation when replacing wallpapers).
- **Cleanup:** Once the new file is non-empty and persisted to DataStore (`custom_wallpaper_path`), any prior wallpaper file is deleted. `securityConfig` verifies `File(path).exists()` on read so dangling paths degrade gracefully to the default theme background.

### 4.7 Portable Local ZIP Backup (`BackupExporter`)
- **Export Flow:** Triggered from Settings via `ActivityResultContracts.CreateDocument("application/zip")`. `ShelfRepository.exportBackupZip` snapshots current `folders`, `videos`, `themeMode`, `viewLayoutMode`, and `securityConfig` (`first()`), then writes two entries on `Dispatchers.IO` via `ZipOutputStream`:
  1. `watchshelf_backup.json`: Pure-Kotlin RFC-8259 JSON builder (`schemaVersion: 1`, `exportedAt`, `folders[]`, `videos[]`, `preferences{}`).
  2. `custom_wallpaper.jpg` *(conditional)*: Included when `customWallpaperPath` points to an existing file.
- **Security Redaction:** `secret_salt`, `secret_hash`, and `app_lock_enabled` are **strictly excluded** from exported JSON so backups never leak credential hashes or lock out future restores.

---

## 5. Information Architecture & Data Model

### 5.1 Navigation & Modal Hierarchy
WatchShelf uses a single-activity, reactive modal/overlay architecture (`MainActivity` -> `WatchShelfScreen`) without fragment backstack complexity:
- **Primary Workspace (`WatchShelfScreen`):**
  - `TopShelfHeader` (Brand, Settings, Layout Toggle, Theme Toggle, Quick Link Input + Save)
  - Folder Navigation (`FolderHorizontalStrip` on `< 600.dp` | `FolderSidebar` on `>= 600.dp`)
  - `SearchAndFilterStrip` (Keyword Search + `All / To Watch / Watched` status pills)
  - `ShelfVideoCollection` (`LazyVerticalGrid` or `LazyColumn` or contextual `EmptyShelfState`)
- **Overlays & Modals:**
  - `FolderEditorDialog`: Modal dialog for creating/editing/deleting folders and choosing from 14 color swatches.
  - `SecuritySettingsSheet`: `ModalBottomSheet` with 3 internal modes (`SecuritySheetMode.OVERVIEW`, `SETUP_CREDENTIAL`, `VERIFY_TO_DISABLE`) covering App Lock, Lock on Resume, Confirmation Step, Haptics, Wallpaper Blur (`0–10`), Custom Wallpaper (`Choose Image` / `Clear`), and Local ZIP Backup.
  - `AppLockModal`: Full-screen hardware-blurred overlay (`testTag = app_lock_backdrop`) rendered above `Scaffold` when `securityState.isLocked == true` (automatically hides `SecuritySettingsSheet` when engaged).

### 5.2 Room SQLite Schema (`WatchShelfDatabase`, `version = 1`, `watchshelf.db`)

#### Entity: `FolderEntity` (Table: `folders`)
| Field | Kotlin / SQLite Type | Constraints / Default | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `Long` / `INTEGER` | `@PrimaryKey(autoGenerate = true)` | Auto-assigned folder ID |
| `name` | `String` / `TEXT` | Non-empty trimmed string | Validated in `MainViewModel.onSaveFolderDialog()` |
| `colorHex` | `Long` / `INTEGER` | ARGB hex literal (`0xFF...`) | Chosen from `FolderColorPalette` |
| `isDefault` | `Boolean` / `INTEGER` | `false` (`true` for `Unsorted`) | Default folder cannot be deleted |
| `sortOrder` | `Int` / `INTEGER` | `0` (`max + 1` on create) | Controls tab/sidebar ordering |
| `createdAt` | `Long` / `INTEGER` | `System.currentTimeMillis()` | Creation epoch millis |

#### Entity: `VideoEntity` (Table: `videos`)
| Field | Kotlin / SQLite Type | Constraints / Default | Notes |
| :--- | :--- | :--- | :--- |
| `id` | `Long` / `INTEGER` | `@PrimaryKey(autoGenerate = true)` | Row primary key |
| `videoId` | `String` / `TEXT` | `Index(unique = true)` | 11-char ID for videos, or `"playlist:<listId>"` for playlists |
| `title` | `String` / `TEXT` | Fallback title initially | Updated by YouTube oEmbed |
| `channelName` | `String` / `TEXT` | `""` | Channel/author name from oEmbed |
| `thumbnailUrl` | `String` / `TEXT` | `hqdefault.jpg` or `""` | Updated by oEmbed if non-empty |
| `watchUrl` | `String` / `TEXT` | Canonical YouTube URL | Clean URL without tracking params |
| `folderId` | `Long` / `INTEGER` | `@ForeignKey(FolderEntity.id, RESTRICT)`, Indexed | Owning folder ID |
| `isWatched` | `Boolean` / `INTEGER` | `false` | Watched toggle state |
| `createdAt` | `Long` / `INTEGER` | `System.currentTimeMillis()` | Descending sort order (`ORDER BY createdAt DESC`) |

### 5.3 Jetpack DataStore Schema (`watchshelf_prefs`)
| Key | Type | Default | Description |
| :--- | :--- | :--- | :--- |
| `theme_mode` | `String` | `DARK_SHELF` | `DARK_SHELF` or `WARM_CREAM` |
| `view_layout_mode` | `String` | `GRID` | `GRID` or `COMPACT_LIST` |
| `app_lock_enabled` | `Boolean` | `false` | Effective only when `secret_salt` & `secret_hash` exist |
| `lock_auth_type` | `String` | `PIN_4` | `PIN_4`, `PIN_6`, or `PASSWORD` |
| `lock_on_resume` | `Boolean` | `true` | Auto-locks in `onStop()` unless config change |
| `confirmation_step` | `Boolean` | `false` | Disables auto-verify on final PIN digit |
| `wallpaper_blur` | `Int` | `5` | Clamped `0..10`; maps to `(level * 3).dp` blur |
| `haptic_feedback_enabled` | `Boolean` | `true` | Vibrates on invalid lock attempt |
| `secret_salt` | `String` | `""` | 16-byte random salt hex (excluded from backups) |
| `secret_hash` | `String` | `""` | 32-byte PBKDF2-HMAC-SHA256 hex (excluded from backups) |
| `custom_wallpaper_path` | `String` | `null` | Absolute path under `filesDir/wallpapers/` |

### 5.4 Exported JSON Backup Schema (`watchshelf_backup.json` inside `.zip`)
```json
{
  "schemaVersion": 1,
  "exportedAt": 1765537476000,
  "folders": [
    {
      "id": 1,
      "name": "Unsorted",
      "colorHex": 4285225600,
      "isDefault": true,
      "sortOrder": 0,
      "createdAt": 1765537000000
    }
  ],
  "videos": [
    {
      "id": 10,
      "videoId": "playlist:PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf",
      "title": "Saved Playlist",
      "channelName": "Creator",
      "thumbnailUrl": "https://i.ytimg.com/vi/.../hqdefault.jpg",
      "watchUrl": "https://www.youtube.com/playlist?list=PLrAXtmErZgOeiKm4sgNOknGvNjby9efdf",
      "folderId": 1,
      "isWatched": false,
      "createdAt": 1765537100000
    }
  ],
  "preferences": {
    "themeMode": "DARK_SHELF",
    "viewLayoutMode": "GRID",
    "wallpaperBlur": 5,
    "lockOnResume": true,
    "confirmationStep": false,
    "hapticFeedbackEnabled": true,
    "hasCustomWallpaper": true
  }
}
```

---

## 6. Technical Architecture & Implementation Roadmap

### 6.1 Technology Stack
- **Language & Build:** Kotlin (`2.4.21`), Android Gradle Plugin (`9.1.1`), KSP (`2.3.14`), Gradle Version Catalog (`gradle/libs.versions.toml`), Java 11 bytecode target.
- **UI Toolkit:** Jetpack Compose BOM `2024.09.00`, Material 3, Material Icons Core & Extended, `enableEdgeToEdge()` with dynamic `SystemBarStyle` synced to `ThemeMode`.
- **Persistence:** Room `2.7.0` (`room-runtime`, `room-ktx`, KSP compiler) + Jetpack DataStore Preferences `1.1.7`.
- **Networking & Media:** OkHttp `4.10.0` (YouTube oEmbed JSON fetch) + Coil Compose `2.7.0` (asynchronous thumbnail and local wallpaper decoding/caching).
- **Concurrency & State:** Kotlin Coroutines (`1.10.2`), `StateFlow`, `Channel(Channel.BUFFERED)`, `collectAsStateWithLifecycle()`.
- **Testing:** JUnit 4 (`4.13.2`), Coroutines Test, Robolectric (`4.16.1`), Compose UI Test (`testTag` hooks on every interactive component).

### 6.2 Module & Package Directory Structure
```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge host, ViewModel factory, Share intent & onStop lock hook
├── model/
│   └── Model.kt                     # ThemeMode, ViewLayoutMode, WatchedFilter, LockAuthType, SecurityConfig
├── data/
│   ├── local/
│   │   ├── FolderEntity.kt          # Room entity (folders)
│   │   ├── VideoEntity.kt           # Room entity (videos + playlists)
│   │   ├── ShelfDao.kt              # Reactive queries, safe delete & seeding transactions
│   │   └── WatchShelfDatabase.kt    # Singleton Room database (watchshelf.db)
│   ├── preferences/
│   │   └── PreferencesStore.kt      # DataStore wrapper, PBKDF2 credential ops & wallpaper storage
│   ├── remote/
│   │   └── YouTubeMetadataFetcher.kt# OkHttp oEmbed fetcher for title, channel & thumbnail
│   └── repository/
│       └── ShelfRepository.kt       # Unified data facade bridging Room, DataStore, oEmbed & BackupExporter
├── ui/
│   ├── MainViewModel.kt             # Unidirectional state orchestration, filtering, lock & backup flows
│   ├── WatchShelfScreen.kt          # Responsive dashboard, SAF/PhotoPicker launchers, frosted backdrop
│   ├── components/
│   │   ├── VideoCards.kt            # VideoGridCard, VideoCompactListItem, FolderQuickSwitcher
│   │   ├── FolderEditorDialog.kt    # Create/Edit/Delete folder modal + 14-color swatch grid
│   │   ├── SecuritySettingsSheet.kt # Settings & Security sheet (App Lock, Blur, Wallpaper, ZIP Backup)
│   │   └── AppLockModal.kt          # PIN/Password overlay with keypad, visibility toggle & shake error
│   └── theme/
│       ├── Color.kt                 # BurntOrange, Dark Shelf, Warm Cream & 14 FolderColorPalette tokens
│       ├── Type.kt                  # Space Grotesk + Plus Jakarta Sans typography scale
│       └── Theme.kt                 # WatchShelfTheme & Material 3 Shapes
└── util/
    ├── YouTubeUrlParser.kt          # URI parser, query-param sanitizer, Video/Shorts/Playlist classifier
    ├── YouTubeLauncher.kt           # Native YouTube app deep-linker with browser fallback
    ├── SecurityCryptoHelper.kt      # PBKDF2WithHmacSHA256 salt/hash generator & constant-time verifier
    └── BackupExporter.kt            # Pure-Kotlin JSON serializer + ZipOutputStream SAF exporter
```

### 6.3 Security, Privacy & Performance Decisions
- **Minimal Permissions:** Declares only `android.permission.INTERNET` for thumbnails and oEmbed metadata. Media selection uses Android Photo Picker (`PickVisualMedia`), and file export uses SAF (`CreateDocument`), requiring zero storage permissions and maintaining strict Google Play policy compliance.
- **No Cleartext Secrets or Leaks:** Credentials never leave memory in plaintext; `BackupExporter` strips auth secrets; `AppLockModal` clears input on lock engagement and `Cancel`.
- **Recomposition & I/O Efficiency:** Room queries emit only on table writes; `LazyVerticalGrid` / `LazyColumn` key items by `video.id` and `folder.id`; file I/O (wallpaper copy/delete, ZIP compression), PBKDF2 hashing (`Dispatchers.Default`), and OkHttp requests (`Dispatchers.IO`) never touch the main UI thread.
- **Pre-API 31 Blur Resilience:** On Android 7.0–11 (`API 24–30`) where `Modifier.blur` is a no-op, the `0.62f` theme-tinted scrim over wallpapers and `AppLockModal`'s `0.38f–0.66f` dark backdrop scrim still guarantee text legibility and lock-screen privacy.

### 6.4 Phased Build & Extension Roadmap
| Phase | Scope | Key Deliverables |
| :--- | :--- | :--- |
| **Phase 1: MVP Core** *(Implemented)* | Local video capture & playback | Room DB (`folders`, `videos`), `YouTubeUrlParser` (Watch/Shorts/Live), oEmbed enrichment, `YouTubeLauncher`, Grid/List views, Dark Shelf & Warm Cream themes |
| **Phase 2: Organization & Capture Polish** *(Implemented)* | Ergonomic triage & responsiveness | Custom color-coded folders (`14` swatches), safe delete + Undo snackbar, `FolderQuickSwitcher` dropdown, `All / To Watch / Watched` filters, clipboard paste, `ACTION_SEND` Share Sheet, tablet sidebar (`>= 600.dp`) |
| **Phase 3: Security, Personalization & Backup** *(Implemented)* | Privacy lock, playlists & portability | PBKDF2 `AppLockModal` (`PIN_4`, `PIN_6`, `PASSWORD`, auto-lock on `onStop`, confirmation step, haptics), settings gear header, custom wallpaper + `0–10` frosted blur, pure Playlist URL support + param stripping, `.zip` backup export |
| **Phase 4: Hardening & Future Extensions** *(Next)* | Restore, multi-select & companion clients | **ZIP Import / Restore** (`ActivityResultContracts.OpenDocument` parsing `watchshelf_backup.json` `schemaVersion: 1` with duplicate merge), **BiometricPrompt** unlock fallback, **Drag-and-Drop / Custom Sort Order** (`sortOrder` column on `VideoEntity`), **Batch Multi-Select** (bulk move/watched/delete), **Room AutoMigration** tests, and optional Web/Desktop sync client sharing the `.zip` archive contract |
