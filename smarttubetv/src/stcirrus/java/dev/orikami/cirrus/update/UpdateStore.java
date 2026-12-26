package dev.orikami.cirrus.update;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

/** When to look for a version, which one waits, and what the user answered. */
final class UpdateStore {
    private static final String PREFS = "updates";
    private static final String PREF_AUTOMATIC = "automatic";
    private static final String PREF_NEXT_CHECK = "next_check";
    private static final String PREF_FOUND = "found";
    private static final String PREF_IGNORED = "ignored";
    private static final String PREF_LATER_VERSION = "later_version";
    private static final String PREF_LATER_UNTIL = "later_until";
    private static final long HOUR_MS = 60 * 60 * 1_000;
    private static final long DAY_MS = 24 * HOUR_MS;
    private final SharedPreferences mPrefs;

    UpdateStore(Context context) {
        mPrefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    boolean isAutomatic() {
        return mPrefs.getBoolean(PREF_AUTOMATIC, true);
    }

    void setAutomatic(boolean automatic) {
        mPrefs.edit().putBoolean(PREF_AUTOMATIC, automatic).apply();
    }

    boolean shouldCheck(long now) {
        return isAutomatic() && isPast(PREF_NEXT_CHECK, now);
    }

    /** @param info what is announced, or null for nothing */
    void onChecked(long now, @Nullable UpdateInfo info) {
        mPrefs.edit().putLong(PREF_NEXT_CHECK, now + DAY_MS).putString(PREF_FOUND, info != null ? info.json : null).apply();
    }

    void onFailed(long now) {
        mPrefs.edit().putLong(PREF_NEXT_CHECK, now + HOUR_MS).apply();
    }

    /** The version found last time, until it is installed. */
    @Nullable
    UpdateInfo getPending(String abi, String installed) {
        UpdateInfo info = UpdateInfo.parse(mPrefs.getString(PREF_FOUND, null), abi);
        return info != null && info.isNewerThan(installed) ? info : null;
    }

    /** Without being asked. */
    boolean shouldOffer(UpdateInfo info, long now) {
        boolean isLater = info.version.equals(mPrefs.getString(PREF_LATER_VERSION, null)) && !isPast(PREF_LATER_UNTIL, now);
        return isAutomatic() && !isIgnored(info) && !isLater;
    }

    void later(UpdateInfo info, long now) {
        mPrefs.edit().putString(PREF_LATER_VERSION, info.version).putLong(PREF_LATER_UNTIL, now + DAY_MS).apply();
    }

    void ignore(UpdateInfo info) {
        mPrefs.edit().putString(PREF_IGNORED, info.version).apply();
    }

    boolean isIgnored(UpdateInfo info) {
        return info.version.equals(mPrefs.getString(PREF_IGNORED, null));
    }

    /** Some TVs start with a wrong clock: a time further than one day from now doesn't count. */
    private boolean isPast(String pref, long now) {
        long time = mPrefs.getLong(pref, 0);
        return now >= time || time - now > DAY_MS;
    }
}
