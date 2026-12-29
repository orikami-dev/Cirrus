package com.liskovsoft.smartyoutubetv2.common.misc;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Environment;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.utils.AppDialogUtil;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.ConscryptMode;
import org.robolectric.shadows.ShadowEnvironment;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** SmartTube asks to read all the files of the TV since 33.02. Cirrus does without it, and what used the storage before still works. */
@RunWith(RobolectricTestRunner.class)
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = 30)
public class StorageAccessTest {
    @Before
    public void setUp() {
        ShadowEnvironment.setExternalStorageState(Environment.MEDIA_MOUNTED);
    }

    @Test
    public void appAsksForNoMoreThanItNeeds() throws Exception {
        Context context = RuntimeEnvironment.getApplication();
        List<String> asked = Arrays.asList(context.getPackageManager()
                .getPackageInfo(context.getPackageName(), PackageManager.GET_PERMISSIONS).requestedPermissions);

        assertTrue("the manifest is read: " + asked, asked.contains(Manifest.permission.INTERNET));
        assertFalse("all the files", asked.contains(Manifest.permission.MANAGE_EXTERNAL_STORAGE));
        assertFalse("devices nearby", asked.contains(Manifest.permission.BLUETOOTH_CONNECT));
        assertFalse("microphone", asked.contains(Manifest.permission.RECORD_AUDIO));
    }

    @Test
    public void backupsStayInTheFolderOfTheApp() {
        MotherActivity activity = Robolectric.buildActivity(MotherActivity.class).get();
        BackupAndRestoreManager manager = new BackupAndRestoreManager(activity);
        List<String> found = new ArrayList<>();
        boolean[] answered = {false};

        manager.getBackupNames(names -> {
            answered[0] = true;
            found.addAll(names);
        });

        assertTrue("the list of the backups comes without a permission", answered[0]);
        assertNull("no screen of Android's settings", shadowOf(activity).getNextStartedActivity());
        assertTrue(manager.getRestoreRootPath(), manager.getRestoreRootPath().contains(activity.getPackageName()));
    }

    @Test
    public void importOfSubscriptionsAsksForTheStorageOnly() {
        MotherActivity activity = Robolectric.buildActivity(MotherActivity.class).get();
        OptionItem button = AppDialogUtil.createSubscriptionsBackupButton(activity);

        button.onSelect(true);

        Intent question = shadowOf(activity).getNextStartedActivity();
        assertNotNull("Android's question", question);
        assertEquals("not a screen of the settings", "android.content.pm.action.REQUEST_PERMISSIONS", question.getAction());
        assertArrayEquals(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE},
                question.getStringArrayExtra("android.content.pm.extra.REQUEST_PERMISSIONS_NAMES"));
    }
}
