package com.liskovsoft.smartyoutubetv2.common.misc;

import com.liskovsoft.sharedutils.helpers.FileHelpers;
import com.liskovsoft.sharedutils.helpers.FileHelpers.CopyFiler;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;

import java.io.File;

/**
 * MOD: Cirrus: the backups hold the settings, never the keys of the accounts (YouTube, Google Drive). They lie in the shared
 * storage of the TV, where other apps can read them. Restoring one keeps the accounts of the TV; a backup that holds accounts,
 * from SmartTube or from Cirrus 1.4, still brings them back.
 */
final class BackupAccounts {
    /** Written by {@link GlobalPreferences}, in the folder global_prefs. Android's own backup leaves them out too: cirrus_backup_rules.xml */
    private static final String[] ACCOUNTS = {"media_service_account_data", "oauth2_account_data"};
    /** Settings, and among them the last key given by YouTube, good for an hour (KeptTokens). */
    private static final String SERVICE_DATA = "media_service_data";
    private static final String KEPT_KEY = "\\{[^{}]*\"Bearer [^{}]*\\}";
    /** Where the accounts were in older versions of SmartTube: restoring an old backup puts them there again. */
    private static final String OLD_PREFS = GlobalPreferences.class.getName() + ".xml";
    private static final String OLD_ACCOUNT = "<string name=\"(" + ACCOUNTS[0] + "|" + ACCOUNTS[1] + ")\">[^<]*</string>";

    private BackupAccounts() {
    }

    /** Same as {@link FileHelpers#copy(File, File, CopyFiler, CopyFiler)}. The keys are never written, not even for a moment. */
    static void copyWithoutAccounts(File source, File target, CopyFiler fileFilter, CopyFiler dirFilter) {
        FileHelpers.copy(source, target, file -> {
            if (Helpers.equalsAny(file.getName(), ACCOUNTS)) {
                return false;
            }
            if (Helpers.equalsAny(file.getName(), SERVICE_DATA, OLD_PREFS)) {
                copyWithoutKeys(file, new File(target, source.toURI().relativize(file.toURI()).getPath()));
                return false;
            }
            return fileFilter == null || fileFilter.filter(file);
        }, dirFilter);
    }

    private static void copyWithoutKeys(File source, File target) {
        String content = FileHelpers.getFileContents(source);
        if (content != null) {
            FileHelpers.stringToFile(content.replaceAll(KEPT_KEY, "null").replaceAll(OLD_ACCOUNT, ""), target);
        }
    }

    /** Before the files of a backup take the place of those of the app. */
    static void deleteAllButAccounts(File dir) {
        for (File file : FileHelpers.listFileTree(dir)) {
            if (!Helpers.equalsAny(file.getName(), ACCOUNTS)) {
                FileHelpers.delete(file);
            }
        }
    }
}
