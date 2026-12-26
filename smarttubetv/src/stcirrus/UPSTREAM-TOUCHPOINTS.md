# What Cirrus changes in SmartTube's own files

Cirrus lives in `smarttubetv/src/stcirrus/` (code, resources, manifest) and `smarttubetv/cirrus.gradle`.
Resources of this flavor replace SmartTube's when they have the same name. Everything else comes from
SmartTube as it is, except the few lines below. After merging a new SmartTube release, check them first.

| File | Change | Why |
| --- | --- | --- |
| `smarttubetv/build.gradle` | last line applies `cirrus.gradle` | declares the flavor |
| `.gitignore` | `keystore.properties`, `*.jks` | the signing key never enters the repository |
| `tv/ui/browse/video/GridFragmentHelper.java` | `sSideSpace` instead of the constant `0.1f` | number of columns beside the rail |
| `tv/ui/dialogs/AppPreferenceManager.java` | `pref.setSummary("%s")` on lists | shows the current choice under the title |
| `tv/ui/mod/leanback/misc/SeekBar.java` | track colour read from the resources | the video shows through the bar |
| `leanback-1.0.0/.../RowsSupportFragment.java` | two null checks on `getFragmentHost()` | the rows are hosted without `BrowseSupportFragment` |

Every changed line carries `MOD: Cirrus` or mentions Cirrus: `git grep -n Cirrus -- . ':!smarttubetv/src/stcirrus'`.

## Classes of SmartTube that Cirrus extends or replaces

Look at `smarttubetv/src/stcirrus/java`, and at `smarttubetv/src/stcirrus/AndroidManifest.xml` for the
components that are removed (updater, microphone permission) or replaced (browse and dialog screens).

## Checks

- `./gradlew :smarttubetv:testStcirrusDebugUnitTest` draws the screens as 1920x1080 pictures in
  `smarttubetv/build/cirrus-previews/`.
- `./gradlew :smarttubetv:assembleStcirrusRelease` builds the signed APKs (`keystore.properties` at the root).
