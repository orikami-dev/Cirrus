package com.liskovsoft.smartyoutubetv2.common.misc;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;

import androidx.core.app.ActivityCompat;

import com.liskovsoft.sharedutils.helpers.PermissionHelpers;

/**
 * MOD: Cirrus: the permission of the storage, as SmartTube asked for it up to 32.99. Since 33.02 it wants, on Android 11 and later,
 * to read and write all the files of the TV (MANAGE_EXTERNAL_STORAGE), a permission that Cirrus does not ask for.
 */
public final class StorageAccess {
    private static final String[] STORAGE = {Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE};

    private StorageAccess() {
    }

    public static boolean isGranted(Context context) {
        for (String permission : STORAGE) {
            if (ActivityCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    /** The answer comes to {@link MotherActivity#addOnPermissions}, under {@link PermissionHelpers#REQUEST_EXTERNAL_STORAGE}. */
    public static void ask(MotherActivity activity) {
        ActivityCompat.requestPermissions(activity, STORAGE, PermissionHelpers.REQUEST_EXTERNAL_STORAGE);
    }
}
