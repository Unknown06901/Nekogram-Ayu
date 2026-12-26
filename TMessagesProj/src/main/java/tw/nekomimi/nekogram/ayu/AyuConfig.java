package tw.nekomimi.nekogram.ayu;

import android.app.Activity;
import android.content.SharedPreferences;

import org.telegram.messenger.ApplicationLoader;

/**
 * SharedPreferences-backed configuration for Ghost Mode, Anti-Recall, View-Once/TTL saving,
 * FLAG_SECURE bypass, restricted-content saving/forwarding, and Local Premium.
 */
public class AyuConfig {

    private static final String PREFS_NAME = "ayu_nekogram_config";
    private static final Object SYNC = new Object();
    private static volatile boolean loaded = false;

    public static boolean ghostModeEnabled = false;
    public static boolean sendReadMessagePackets = true;
    public static boolean sendReadStoriesPackets = true;
    public static boolean sendOnlinePackets = true;
    public static boolean sendUploadProgress = true;
    public static boolean markReadAfterAction = true;

    public static boolean saveDeletedMessages = true;
    public static boolean saveEditHistory = true;
    public static boolean saveTtlMedia = true;
    public static boolean keepDeletedInChat = false;

    public static boolean disableFlagSecure = true;
    public static boolean allowForwardAndSaveRestricted = true;
    public static boolean localPremium = false;
    public static boolean hideSponsoredMessages = true;

    static {
        load();
    }

    public static void load() {
        synchronized (SYNC) {
            if (loaded) {
                return;
            }
            SharedPreferences prefs = prefs();
            if (prefs == null) {
                return;
            }
            ghostModeEnabled = prefs.getBoolean("ghostModeEnabled", false);
            sendReadMessagePackets = prefs.getBoolean("sendReadMessagePackets", true);
            sendReadStoriesPackets = prefs.getBoolean("sendReadStoriesPackets", true);
            sendOnlinePackets = prefs.getBoolean("sendOnlinePackets", true);
            sendUploadProgress = prefs.getBoolean("sendUploadProgress", true);
            markReadAfterAction = prefs.getBoolean("markReadAfterAction", true);

            saveDeletedMessages = prefs.getBoolean("saveDeletedMessages", true);
            saveEditHistory = prefs.getBoolean("saveEditHistory", true);
            saveTtlMedia = prefs.getBoolean("saveTtlMedia", true);
            keepDeletedInChat = prefs.getBoolean("keepDeletedInChat", false);

            disableFlagSecure = prefs.getBoolean("disableFlagSecure", true);
            allowForwardAndSaveRestricted = prefs.getBoolean("allowForwardAndSaveRestricted", true);
            localPremium = prefs.getBoolean("localPremium", false);
            hideSponsoredMessages = prefs.getBoolean("hideSponsoredMessages", true);
            loaded = true;
        }
    }

    private static SharedPreferences prefs() {
        if (ApplicationLoader.applicationContext == null) {
            return null;
        }
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS_NAME, Activity.MODE_PRIVATE);
    }

    public static void putBoolean(String key, boolean value) {
        SharedPreferences prefs = prefs();
        if (prefs != null) {
            prefs.edit().putBoolean(key, value).apply();
        }
    }

    public static void toggleGhostMode() {
        ghostModeEnabled = !ghostModeEnabled;
        if (ghostModeEnabled) {
            sendReadMessagePackets = false;
            sendReadStoriesPackets = false;
            sendOnlinePackets = false;
            sendUploadProgress = false;
        } else {
            sendReadMessagePackets = true;
            sendReadStoriesPackets = true;
            sendOnlinePackets = true;
            sendUploadProgress = true;
        }
        SharedPreferences prefs = prefs();
        if (prefs != null) {
            prefs.edit()
                    .putBoolean("ghostModeEnabled", ghostModeEnabled)
                    .putBoolean("sendReadMessagePackets", sendReadMessagePackets)
                    .putBoolean("sendReadStoriesPackets", sendReadStoriesPackets)
                    .putBoolean("sendOnlinePackets", sendOnlinePackets)
                    .putBoolean("sendUploadProgress", sendUploadProgress)
                    .apply();
        }
    }

    public static void setSendReadMessagePackets(boolean v) {
        sendReadMessagePackets = v;
        putBoolean("sendReadMessagePackets", v);
    }

    public static void setSendReadStoriesPackets(boolean v) {
        sendReadStoriesPackets = v;
        putBoolean("sendReadStoriesPackets", v);
    }

    public static void setSendOnlinePackets(boolean v) {
        sendOnlinePackets = v;
        putBoolean("sendOnlinePackets", v);
    }

    public static void setSendUploadProgress(boolean v) {
        sendUploadProgress = v;
        putBoolean("sendUploadProgress", v);
    }

    public static void setMarkReadAfterAction(boolean v) {
        markReadAfterAction = v;
        putBoolean("markReadAfterAction", v);
    }

    public static void setSaveDeletedMessages(boolean v) {
        saveDeletedMessages = v;
        putBoolean("saveDeletedMessages", v);
    }

    public static void setSaveEditHistory(boolean v) {
        saveEditHistory = v;
        putBoolean("saveEditHistory", v);
    }

    public static void setSaveTtlMedia(boolean v) {
        saveTtlMedia = v;
        putBoolean("saveTtlMedia", v);
    }

    public static void setDisableFlagSecure(boolean v) {
        disableFlagSecure = v;
        putBoolean("disableFlagSecure", v);
    }

    public static void setAllowForwardAndSaveRestricted(boolean v) {
        allowForwardAndSaveRestricted = v;
        putBoolean("allowForwardAndSaveRestricted", v);
    }

    public static void setLocalPremium(boolean v) {
        localPremium = v;
        putBoolean("localPremium", v);
    }

    public static void setHideSponsoredMessages(boolean v) {
        hideSponsoredMessages = v;
        putBoolean("hideSponsoredMessages", v);
    }
}
