# What Cirrus changes in SmartTube's own files

Cirrus lives in `smarttubetv/src/stcirrus/` (code, resources, manifest) and `smarttubetv/cirrus.gradle`.
Resources of this flavor replace SmartTube's when they have the same name. Everything else comes from
SmartTube as it is, except the few lines below. After merging a new SmartTube release, check them first.

| File | Change | Why |
| --- | --- | --- |
| `smarttubetv/build.gradle` | last line applies `cirrus.gradle` | declares the flavor |
| `.gitignore` | `keystore.properties`, `*.jks` | the signing key never enters the repository |
| `build.gradle` | last lines | version of ZXing; no PNG copies of the vector pictures, which only Android 4 reads |
| `common/build.gradle` | last line | ZXing, for the QR codes |
| `common/.../utils/Utils.java` | `toQrCodeLink()` | `QrCode` draws the code. SmartTube asks api.qrserver.com for it, which so receives the activation code of the account |
| `common/.../misc/BackupAndRestoreManager.java`, `common/.../misc/GDriveBackupManager.java` | calls to `BackupAccounts` | the backups lie in the shared storage of the TV: the keys of the accounts are left out, and restoring keeps those of the TV |
| `common/.../misc/BackupAndRestoreManager.java` (`hasAccessOnlyToAppFolders()`), `common/.../utils/AppDialogUtil.java` (import of subscriptions) | the permission of the storage as in SmartTube 32.99, `StorageAccess` | SmartTube asks to read all the files of the TV since 33.02. The manifest of Cirrus removes this permission: the backups stay in the folder of the app on Android 11 and later |
| `tv/ui/browse/video/GridFragmentHelper.java` | `sSideSpace` instead of the constant `0.1f` | number of columns beside the rail |
| `tv/ui/browse/video/MultipleRowsFragment.java` | `createCardPresenter()`, `createShortsPresenter()` | the previews of the home page play in the showcase, not in the cards |
| `tv/ui/widgets/embedplayer/EmbedPlayerView.java` | `QUALITY_HIGH` | sharper preview for the showcase |
| `tv/ui/dialogs/AppPreferenceManager.java` | `pref.setSummary("%s")` on lists, summary and icon on buttons | shows the current choice under the title, and the icons of "More" in the player |
| `tv/ui/mod/leanback/misc/SeekBar.java` | the class is no longer `final` | `PlayerSeekBar` draws the bar of Breeze |
| `tv/ui/mod/leanback/playerglue/tooltips/ControlButtonPresenterSelector.java` | `vh.view.setTag(action)` | `RoundButton` chooses its size and its icon |
| `tv/ui/playback/PlaybackFragment.java` | `createPlayerGlue(context, adapter, listener)` | `CirrusPlayerGlue` puts the buttons in one row |
| `tv/ui/playback/PlaybackFragment.java` (`createSubtitle()`), `common/.../playback/controllers/CommentsController.java` | `CommentCount` | the number of comments in words, not with an emoji |
| `common/.../models/data/Video.java`, `common/.../playback/controllers/VideoStateController.java` | `isWatchedIncognito` | a private video is never sent to Atoll |
| `common/.../misc/MotherActivity.java` | `ThemeOverlay`, called after the last `setTheme()` of `onCreate` | `CirrusTheme` lays the colors of the chosen theme |
| `common/.../presenters/settings/MainUISettingsPresenter.java` | no `mRestartApp` after a color scheme | the new color is shown at once |
| `common/.../presenters/AppDialogPresenter.java` | `DialogHost` | the settings show the options of SmartTube's dialogs in their own page |
| `common/.../presenters/BrowsePresenter.java` | `onChannelFocused(channel)` | the strip of the library shows the videos of a channel |
| `common/.../presenters/dialogs/AppUpdatePresenter.java` | `setUpdater()`, called instead of the updater of SmartTube | the updates come from this repository, see below |
| `leanback-1.0.0/.../RowsSupportFragment.java` | two null checks on `getFragmentHost()` | the rows are hosted without `BrowseSupportFragment` |

Files at the root: `README.md`, `PRIVACY.md`, `LICENSE` (one more copyright line), `.reuse/dep5` and `.github/` are
Cirrus's own; `images/` and `fastlane/`, which present SmartTube, are removed. When a merge brings them back, keep ours.

Every changed line carries `MOD: Cirrus` or mentions Cirrus: `git grep -n Cirrus -- . ':!smarttubetv/src/stcirrus'`.

## Classes of SmartTube that Cirrus extends or replaces

Look at `smarttubetv/src/stcirrus/java`, and at `smarttubetv/src/stcirrus/AndroidManifest.xml` for the
components that are removed (permissions of the microphone, of all the files and of the devices nearby, `SplashActivityAlt`) or replaced (browse and dialog screens,
`SplashActivity`).

`SplashActivity` is declared again without its place on the home screen of the TV: eight `activity-alias`, one per
theme, each have the icon and the card of that theme, and `LauncherIcon` keeps one of them on. The links that it opens
are a copy of SmartTube's: `LauncherIconTest` fails when SmartTube changes them.

`PlayerBar` is in SmartTube's package `playerglue/tweaks` because `ControlBar` is not public.

## Updates from the app

`update/` reads `check.json` on the branch `update` of this repository, at most once a day. Same file as Breeze:

```json
{
  "version": "1.4", "date": "2027-01-05", "major": false,
  "apks": {"armeabi-v7a": {"url": "https://github.com/…/Cirrus-armeabi-v7a.apk", "sha256": "…", "size": 36000000}, "arm64-v8a": {}},
  "notes": {"fr": ["…"], "en": ["…"]}
}
```

The links must be on GitHub, over https. The size, the SHA-256, the package, the version code and the signing key of the
APK are checked before Android's installer opens. To publish a version: create the release with its APKs, write the file
with `tools/cirrus_check.py`, and push it on `update` last, once the APKs can be downloaded.

## What is left out of the APK

SmartTube ships everything it compiles. `cirrus.gradle` leaves out what nothing uses, in builds of Cirrus only
(36.7 MB -> 31.2 MB for a 32-bit TV):

- the code that nothing reaches in the general libraries (androidx, Kotlin, RxJava, Guava, Material), with R8. The list
  is in `src/stcirrus/r8-rules.pro`; SmartTube, ExoPlayer, leanback, okhttp, gson, V8 and any library that is not in the
  list are kept whole. Nothing is renamed nor rewritten, so the traces of a crash read as before;
- the pictures and layouts that nothing shows. The styles are all kept (`res/raw/cirrus_keep.xml`): SmartTube finds its
  color schemes by their names;
- the languages of Google's libraries in which nothing of the app is translated. The list follows the `values-*` folders;
- the PNG copies of the vector pictures, the library `52Kit-core` (five Roboto fonts, never used) and the `.proto` files.

A release build differs from the debug one for this reason: after a merge, open the release APK on a TV before publishing
it. If a class is missing there (`ClassNotFoundException`, `NoSuchMethodError`), add its package to `r8-rules.pro`.

## Libraries newer than those of SmartTube

SmartTube still runs on Android 4 and stays on libraries that no longer get security fixes. `cirrus.gradle` puts newer
ones in the APK (okhttp, okio, gson, protobuf, Cronet): SmartTube is compiled with its own, and `LibraryLinksTest` checks
that all it calls exists in the newer ones. When a merge makes this test fail, the call that it names would crash on the TV.

## Links with the other apps

- Breeze (`dev.orikami.breeze`) opens a clip here: `ACTION_VIEW` on `https://www.youtube.com/watch?v=ID&t=Ns`, package
  `dev.orikami.cirrus`, boolean extra `finish_on_ended`. Handled by SmartTube (`SplashPresenter`, `IntentExtractor`).
- « Listen in Breeze »: the same link, sent to Breeze (`link/BreezeLink.java`).
- Atoll (`dev.orikami.atoll`) shows the video to resume: `link/AtollLink.java` calls its provider when Cirrus leaves the
  screen. Both sides check the certificate of the other one.

## Checks

- `./gradlew :smarttubetv:testStcirrusDebugUnitTest` draws the screens as 1920x1080 pictures in
  `smarttubetv/build/cirrus-previews/`. The `readme-*` ones, in English, become `docs/screenshots/` (1280x720, WebP).
- `./gradlew :smarttubetv:assembleStcirrusRelease` builds the signed APKs (`keystore.properties` at the root).
  After a change in the resources, run `:smarttubetv:clean` first: « Unable to locate resourceFile » is Android's build
  tool losing track of them.
