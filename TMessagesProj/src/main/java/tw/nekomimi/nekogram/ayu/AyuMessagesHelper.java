package tw.nekomimi.nekogram.ayu;

import android.text.TextUtils;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Central hook helper invoked from Telegram core classes (MessagesController, MessagesStorage,
 * StoriesController, SecretMediaViewer, FlagSecureReason, UserConfig).
 */
public class AyuMessagesHelper {

    public static boolean isGhostBlockingRead() {
        AyuConfig.load();
        return AyuConfig.ghostModeEnabled && !AyuConfig.sendReadMessagePackets;
    }

    public static boolean isGhostBlockingStories() {
        AyuConfig.load();
        return AyuConfig.ghostModeEnabled && !AyuConfig.sendReadStoriesPackets;
    }

    public static boolean isGhostBlockingOnline() {
        AyuConfig.load();
        return AyuConfig.ghostModeEnabled && !AyuConfig.sendOnlinePackets;
    }

    public static boolean isGhostBlockingTyping() {
        AyuConfig.load();
        return AyuConfig.ghostModeEnabled && !AyuConfig.sendUploadProgress;
    }

    public static boolean isFlagSecureDisabled() {
        AyuConfig.load();
        return AyuConfig.disableFlagSecure;
    }

    public static boolean isRestrictedBypassEnabled() {
        AyuConfig.load();
        return AyuConfig.allowForwardAndSaveRestricted;
    }

    public static boolean isLocalPremiumEnabled() {
        AyuConfig.load();
        return AyuConfig.localPremium;
    }

    public static boolean isSponsoredHidden() {
        AyuConfig.load();
        return AyuConfig.hideSponsoredMessages;
    }

    public static void saveDeletedMessage(int account, TLRPC.Message message) {
        AyuConfig.load();
        if (!AyuConfig.saveDeletedMessages || message == null) {
            return;
        }
        String text = message.message != null ? message.message : "";
        String mediaType = describeMedia(message.media);
        int ttl = message.ttl > 0 ? message.ttl : 0;
        if (TextUtils.isEmpty(text) && "TEXT".equals(mediaType)) {
            return;
        }
        long dialogId = MessageObject.getDialogId(message);
        long fromId = message.from_id != null ? DialogObject.getPeerDialogId(message.from_id) : 0L;
        String localPath = "";
        try {
            File f = FileLoader.getInstance(account).getPathToMessage(message);
            if (f != null && f.exists()) {
                localPath = persistVaultCopy(dialogId, message.id, f);
            }
        } catch (Throwable ignore) {
        }
        AyuDatabase db = AyuDatabase.getInstance();
        if (db != null) {
            db.insertDeleted(account, dialogId, message.id, fromId, message.date, text, mediaType, localPath, ttl);
        }
    }

    public static void saveEditedMessage(int account, TLRPC.Message newMessage) {
        AyuConfig.load();
        if (!AyuConfig.saveEditHistory || newMessage == null) {
            return;
        }
        try {
            long dialogId = MessageObject.getDialogId(newMessage);
            MessageObject existingObj = MessagesController.getInstance(account).dialogMessagesByIds.get(newMessage.id);
            if (existingObj == null || existingObj.messageOwner == null) {
                return;
            }
            if (MessageObject.getDialogId(existingObj.messageOwner) != dialogId) {
                return;
            }
            String oldText = existingObj.messageOwner.message != null ? existingObj.messageOwner.message : "";
            String newText = newMessage.message != null ? newMessage.message : "";
            if (TextUtils.equals(oldText, newText) || TextUtils.isEmpty(oldText)) {
                return;
            }
            long fromId = newMessage.from_id != null ? DialogObject.getPeerDialogId(newMessage.from_id) : 0L;
            AyuDatabase db = AyuDatabase.getInstance();
            if (db != null) {
                db.insertEdit(account, dialogId, newMessage.id, fromId, oldText, newText);
            }
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    public static void saveTtlMediaIfNeeded(int account, MessageObject messageObject) {
        AyuConfig.load();
        if (!AyuConfig.saveTtlMedia || messageObject == null || messageObject.messageOwner == null) {
            return;
        }
        final TLRPC.Message message = messageObject.messageOwner;
        final int ttl = message.ttl;
        final boolean isSecretOrOnce = ttl > 0 || messageObject.isSecretMedia() || messageObject.isRoundOnce() || messageObject.isVoiceOnce();
        if (!isSecretOrOnce) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            try {
                File source = FileLoader.getInstance(account).getPathToMessage(message);
                if (source == null || !source.exists() || source.length() == 0) {
                    if (!TextUtils.isEmpty(message.attachPath)) {
                        File alt = new File(message.attachPath);
                        if (alt.exists()) {
                            source = alt;
                        }
                    }
                }
                if (source == null || !source.exists()) {
                    return;
                }
                long dialogId = MessageObject.getDialogId(message);
                long fromId = message.from_id != null ? DialogObject.getPeerDialogId(message.from_id) : 0L;
                String copied = persistVaultCopy(dialogId, message.id, source);
                if (!TextUtils.isEmpty(copied)) {
                    AyuDatabase db = AyuDatabase.getInstance();
                    if (db != null) {
                        db.insertTtlMedia(
                                account,
                                dialogId,
                                message.id,
                                fromId,
                                describeMedia(message.media),
                                copied,
                                message.message != null ? message.message : "",
                                ttl
                        );
                    }
                }
            } catch (Throwable e) {
                FileLog.e(e);
            }
        });
    }

    private static String persistVaultCopy(long dialogId, int messageId, File source) {
        if (ApplicationLoader.applicationContext == null || source == null || !source.exists()) {
            return "";
        }
        try {
            File dir = new File(ApplicationLoader.applicationContext.getFilesDir(), "ayu_ttl");
            if (!dir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            String safeName = dialogId + "_" + messageId + "_" + source.getName().replaceAll("[^A-Za-z0-9._-]", "_");
            File dest = new File(dir, safeName);
            try (InputStream in = new FileInputStream(source); OutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }
            return dest.getAbsolutePath();
        } catch (Throwable ignore) {
            return "";
        }
    }

    private static String describeMedia(TLRPC.MessageMedia media) {
        if (media == null || media instanceof TLRPC.TL_messageMediaEmpty) {
            return "TEXT";
        }
        if (media instanceof TLRPC.TL_messageMediaPhoto) {
            return "PHOTO";
        }
        if (media instanceof TLRPC.TL_messageMediaDocument) {
            return "DOCUMENT";
        }
        if (media instanceof TLRPC.TL_messageMediaGeo || media instanceof TLRPC.TL_messageMediaVenue) {
            return "LOCATION";
        }
        if (media instanceof TLRPC.TL_messageMediaContact) {
            return "CONTACT";
        }
        if (media instanceof TLRPC.TL_messageMediaPoll) {
            return "POLL";
        }
        return media.getClass().getSimpleName();
    }
}
