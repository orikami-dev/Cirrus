package dev.orikami.cirrus.update;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A published version, as announced by check.json. Same file as Breeze, read with the same rules: links to GitHub only,
 * short plain text. An APK without its size or its fingerprint is refused.
 */
final class UpdateInfo {
    private static final Set<String> HOSTS = new HashSet<>(Arrays.asList("github.com", "raw.githubusercontent.com",
            "objects.githubusercontent.com", "release-assets.githubusercontent.com"));
    private static final long MAX_SIZE = 200L * 1024 * 1024;
    private static final int MAX_NOTES = 16;
    private static final int MAX_NOTE_LENGTH = 220;
    private static final Pattern VERSION = Pattern.compile("\\d{1,6}(\\.\\d{1,6}){0,3}");
    private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");
    private static final Pattern DATE = Pattern.compile("\\d{4}-(\\d{2})-(\\d{2})");
    /** Control characters, and those that hide or reverse the text. */
    private static final Pattern CONTROLS =
            Pattern.compile("[\\x00-\\x1F\\x7F-\\x9F\\u200B-\\u200F\\u202A-\\u202E\\u2066-\\u2069\\uFEFF]");
    private static final Pattern BULLET = Pattern.compile("^\\s*(?:[-*+•]|\\d{1,2}[.)])\\s+");
    private static final Pattern LINK = Pattern.compile("!?\\[([^\\]]*)\\]\\([^)]*\\)");
    private static final Pattern MARKS = Pattern.compile("<[^>]{0,200}>|\\*\\*|__|\\*|`|~~");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    final String version;
    final String url;
    final String sha256;
    final long size;
    /** yyyy-mm-dd */
    @Nullable
    final String date;
    final boolean isMajor;
    /** What it was read from, to save it. */
    final String json;
    private final JSONObject mNotes;

    private UpdateInfo(String json, JSONObject root, JSONObject apk) {
        this.json = json;
        version = root.optString("version");
        url = apk.optString("url");
        sha256 = apk.optString("sha256").toLowerCase(Locale.ROOT);
        size = apk.optLong("size");
        date = readDate(root.optString("date"));
        isMajor = root.optBoolean("major");
        mNotes = root.optJSONObject("notes");
    }

    /** @return null if the file can't be trusted, or has nothing for this processor */
    @Nullable
    static UpdateInfo parse(@Nullable String json, String abi) {
        if (json == null) {
            return null;
        }

        try {
            JSONObject root = new JSONObject(json);
            UpdateInfo info = new UpdateInfo(json, root, root.getJSONObject("apks").getJSONObject(abi));
            boolean isValid = VERSION.matcher(info.version).matches() && isGitHub(info.url)
                    && SHA256.matcher(info.sha256).matches() && info.size > 0 && info.size <= MAX_SIZE;
            return isValid ? info : null;
        } catch (JSONException e) {
            return null;
        }
    }

    /** The announcement, the APK and the redirections: nothing is read from elsewhere. */
    static boolean isGitHub(@Nullable String url) {
        if (url == null) {
            return false;
        }

        try {
            URI uri = new URI(url);
            return "https".equals(uri.getScheme()) && uri.getHost() != null && HOSTS.contains(uri.getHost().toLowerCase(Locale.ROOT))
                    && uri.getUserInfo() == null && (uri.getPort() == -1 || uri.getPort() == 443);
        } catch (URISyntaxException e) {
            return false;
        }
    }

    boolean isNewerThan(String installed) {
        String[] ours = version.split("\\.");
        String[] theirs = installed.split("\\.");

        for (int i = 0; i < Math.max(ours.length, theirs.length); i++) {
            int difference = getNumber(ours, i) - getNumber(theirs, i);
            if (difference != 0) {
                return difference > 0;
            }
        }

        return false;
    }

    private static int getNumber(String[] parts, int index) {
        try {
            return index < parts.length ? Integer.parseInt(parts[index]) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** What is new, in this language or else in English. */
    @NonNull
    List<String> getNotes(String language) {
        JSONArray lines = mNotes != null ? mNotes.optJSONArray(language) : null;
        if (lines == null) {
            lines = mNotes != null ? mNotes.optJSONArray("en") : null;
        }
        if (lines == null) {
            return Collections.emptyList();
        }

        List<String> notes = new ArrayList<>();
        for (int i = 0; i < lines.length() && notes.size() < MAX_NOTES; i++) {
            Object line = lines.opt(i);
            String note = line instanceof String ? clean((String) line) : "";
            if (!note.isEmpty()) {
                notes.add(note);
            }
        }
        return notes;
    }

    private static String clean(String line) {
        String text = CONTROLS.matcher(line).replaceAll(" ");
        text = BULLET.matcher(text).replaceFirst("");
        text = LINK.matcher(text).replaceAll("$1");
        text = MARKS.matcher(text).replaceAll("");
        text = SPACES.matcher(text).replaceAll(" ").trim();
        return text.length() > MAX_NOTE_LENGTH ? text.substring(0, MAX_NOTE_LENGTH - 1) + "…" : text;
    }

    private static String readDate(String text) {
        Matcher matcher = DATE.matcher(text);
        if (!matcher.matches()) {
            return null;
        }

        int month = Integer.parseInt(matcher.group(1));
        int day = Integer.parseInt(matcher.group(2));
        return month >= 1 && month <= 12 && day >= 1 && day <= 31 ? text : null;
    }
}
