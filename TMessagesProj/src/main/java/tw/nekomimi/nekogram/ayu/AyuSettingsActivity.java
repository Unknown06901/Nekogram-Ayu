package tw.nekomimi.nekogram.ayu;

import android.view.View;

import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;

import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;

/**
 * Native Telegram / Nekogram-styled settings screen for Ghost Mode, Anti-Recall,
 * View-Once/TTL Media Saving, Screenshot/FLAG_SECURE bypass, Restricted Content Copy/Forward,
 * Sponsored Ad hiding, and Local Premium.
 */
public class AyuSettingsActivity extends BaseNekoSettingsActivity {

    private final int ghostMasterRow = rowId++;
    private final int ghostReadRow = rowId++;
    private final int ghostStoriesRow = rowId++;
    private final int ghostOnlineRow = rowId++;
    private final int ghostTypingRow = rowId++;
    private final int ghostReadOnActionRow = rowId++;

    private final int saveDeletedRow = rowId++;
    private final int saveEditsRow = rowId++;
    private final int saveTtlRow = rowId++;
    private final int viewDeletedRow = rowId++;
    private final int viewEditsRow = rowId++;
    private final int viewTtlRow = rowId++;

    private final int disableFlagSecureRow = rowId++;
    private final int bypassNoForwardsRow = rowId++;
    private final int hideSponsoredRow = rowId++;
    private final int localPremiumRow = rowId++;

    @Override
    protected String getActionBarTitle() {
        return "Ghost Mode & Ayu";
    }

    @Override
    protected String getKey() {
        return "ayu";
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        AyuConfig.load();
        AyuDatabase db = AyuDatabase.getInstance();
        int delCount = db != null ? db.countTable("deleted_messages") : 0;
        int editCount = db != null ? db.countTable("message_edits") : 0;
        int ttlCount = db != null ? db.countTable("saved_ttl_media") : 0;

        items.add(UItem.asHeader("Ghost Mode"));
        items.add(UItem.asCheck(ghostMasterRow, "Enable Ghost Mode", "Hides reads, stories, online status, and typing").setChecked(AyuConfig.ghostModeEnabled));
        items.add(UItem.asCheck(ghostReadRow, "Send read receipts", "Turn off to stay invisible when opening chats").setChecked(AyuConfig.sendReadMessagePackets));
        items.add(UItem.asCheck(ghostStoriesRow, "Send story views", "Turn off to view stories secretly").setChecked(AyuConfig.sendReadStoriesPackets));
        items.add(UItem.asCheck(ghostOnlineRow, "Send online status", "Turn off to appear offline").setChecked(AyuConfig.sendOnlinePackets));
        items.add(UItem.asCheck(ghostTypingRow, "Send typing & recording status", "Turn off to hide typing/upload indicators").setChecked(AyuConfig.sendUploadProgress));
        items.add(UItem.asCheck(ghostReadOnActionRow, "Mark read after sending", "Marks chat read only when you reply").setChecked(AyuConfig.markReadAfterAction));
        items.add(UItem.asShadow("Ghost Mode blocks outgoing read, story view, online, and typing packets at the client layer."));

        items.add(UItem.asHeader("Anti-Recall & View-Once Vault"));
        items.add(UItem.asCheck(saveDeletedRow, "Save deleted messages", "Archives messages locally before deletion").setChecked(AyuConfig.saveDeletedMessages));
        items.add(UItem.asCheck(saveEditsRow, "Save edit history", "Stores previous text when messages are edited").setChecked(AyuConfig.saveEditHistory));
        items.add(UItem.asCheck(saveTtlRow, "Save view-once & TTL media", "Copies expiring photos/videos/voice to local vault").setChecked(AyuConfig.saveTtlMedia));
        items.add(TextDetailSettingsCellFactory.of(viewDeletedRow, "Saved Deleted Messages", delCount + " archived locally"));
        items.add(TextDetailSettingsCellFactory.of(viewEditsRow, "Saved Edit History", editCount + " edits captured"));
        items.add(TextDetailSettingsCellFactory.of(viewTtlRow, "Saved View-Once / TTL Media", ttlCount + " files saved locally"));
        items.add(UItem.asShadow("Saved records stay private inside the app SQLite vault and internal filesDir/ayu_ttl directory."));

        items.add(UItem.asHeader("Restrictions & Local Premium"));
        items.add(UItem.asCheck(disableFlagSecureRow, "Allow screenshots & screen recording", "Disables FLAG_SECURE across all screens and secret viewers").setChecked(AyuConfig.disableFlagSecure));
        items.add(UItem.asCheck(bypassNoForwardsRow, "Allow save & forward restricted content", "Bypasses client-side noforwards restrictions").setChecked(AyuConfig.allowForwardAndSaveRestricted));
        items.add(UItem.asCheck(hideSponsoredRow, "Hide sponsored messages", "Suppresses channel sponsored/ad banners locally").setChecked(AyuConfig.hideSponsoredMessages));
        items.add(UItem.asCheck(localPremiumRow, "Enable Local Telegram Premium", "Unlocks client-side Premium UI & flags locally only").setChecked(AyuConfig.localPremium));
        items.add(UItem.asShadow("Local Premium only toggles client-side features. Server-enforced perks (e.g. 4 GB uploads, server-side transcription, remote Premium emoji) still require an official subscription."));
    }

    @Override
    protected void onItemClick(UItem item, View view, int position, float x, float y) {
        int id = item.id;
        if (id == ghostMasterRow) {
            AyuConfig.toggleGhostMode();
        } else if (id == ghostReadRow) {
            AyuConfig.setSendReadMessagePackets(!AyuConfig.sendReadMessagePackets);
        } else if (id == ghostStoriesRow) {
            AyuConfig.setSendReadStoriesPackets(!AyuConfig.sendReadStoriesPackets);
        } else if (id == ghostOnlineRow) {
            AyuConfig.setSendOnlinePackets(!AyuConfig.sendOnlinePackets);
        } else if (id == ghostTypingRow) {
            AyuConfig.setSendUploadProgress(!AyuConfig.sendUploadProgress);
        } else if (id == ghostReadOnActionRow) {
            AyuConfig.setMarkReadAfterAction(!AyuConfig.markReadAfterAction);
        } else if (id == saveDeletedRow) {
            AyuConfig.setSaveDeletedMessages(!AyuConfig.saveDeletedMessages);
        } else if (id == saveEditsRow) {
            AyuConfig.setSaveEditHistory(!AyuConfig.saveEditHistory);
        } else if (id == saveTtlRow) {
            AyuConfig.setSaveTtlMedia(!AyuConfig.saveTtlMedia);
        } else if (id == disableFlagSecureRow) {
            AyuConfig.setDisableFlagSecure(!AyuConfig.disableFlagSecure);
        } else if (id == bypassNoForwardsRow) {
            AyuConfig.setAllowForwardAndSaveRestricted(!AyuConfig.allowForwardAndSaveRestricted);
        } else if (id == hideSponsoredRow) {
            AyuConfig.setHideSponsoredMessages(!AyuConfig.hideSponsoredMessages);
        } else if (id == localPremiumRow) {
            AyuConfig.setLocalPremium(!AyuConfig.localPremium);
            NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.currentUserPremiumStatusChanged);
        } else if (id == viewDeletedRow) {
            presentFragment(new AyuVaultActivity(AyuVaultActivity.MODE_DELETED));
            return;
        } else if (id == viewEditsRow) {
            presentFragment(new AyuVaultActivity(AyuVaultActivity.MODE_EDITS));
            return;
        } else if (id == viewTtlRow) {
            presentFragment(new AyuVaultActivity(AyuVaultActivity.MODE_TTL));
            return;
        } else {
            return;
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
