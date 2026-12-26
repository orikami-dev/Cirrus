package dev.orikami.cirrus.update;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;

/** Last check before the installer: a newer Cirrus, signed with the key of this one. */
final class ApkCheck {
    private ApkCheck() {
    }

    @SuppressWarnings("deprecation") // the newer calls don't read the signature of a file on every Android
    static boolean isUpdate(Context context, File apk) {
        PackageManager manager = context.getPackageManager();
        PackageInfo update = manager.getPackageArchiveInfo(apk.getPath(), PackageManager.GET_SIGNATURES);
        if (update == null || !context.getPackageName().equals(update.packageName)) {
            return false;
        }

        try {
            PackageInfo installed = manager.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES);
            return update.versionCode > installed.versionCode && isSameKey(update.signatures, installed.signatures);
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private static boolean isSameKey(Signature[] first, Signature[] second) {
        return first != null && second != null && first.length > 0
                && new HashSet<>(Arrays.asList(first)).equals(new HashSet<>(Arrays.asList(second)));
    }
}
