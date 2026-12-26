package tw.nekomimi.nekogram.ayu;

import android.text.TextUtils;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;

/**
 * Native Telegram/Nekogram list viewer for saved deleted messages, edit history diffs,
 * and saved view-once / self-destructing (TTL) media paths.
 */
public class AyuVaultActivity extends BaseNekoSettingsActivity {

    public static final int MODE_DELETED = 0;
    public static final int MODE_EDITS = 1;
    public static final int MODE_TTL = 2;

    private final int mode;
    private final int clearRow = rowId++;
    private final int baseItemId = 1000;

    private final List<String> copyPayload = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

    public AyuVaultActivity(int mode) {
        this.mode = mode;
    }

    @Override
    protected String getActionBarTitle() {
        return switch (mode) {
            case MODE_EDITS -> "Saved Edit History";
            case MODE_TTL -> "Saved View-Once / TTL Media";
            default -> "Saved Deleted Messages";
        };
    }

    @Override
    protected String getKey() {
        return null;
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        copyPayload.clear();
        AyuDatabase db = AyuDatabase.getInstance();
        if (db == null) {
            items.add(UItem.asShadow("Vault database is not initialized yet."));
            return;
        }

        if (mode == MODE_DELETED) {
            List<AyuDatabase.DeletedRecord> list = db.getDeletedMessages(250);
            if (list.isEmpty()) {
                items.add(UItem.asShadow("No deleted messages saved yet."));
                return;
            }
            items.add(UItem.asHeader("Deleted Messages (" + list.size() + ")"));
            for (int i = 0; i < list.size(); i++) {
                AyuDatabase.DeletedRecord r = list.get(i);
                String body = !TextUtils.isEmpty(r.text) ? r.text : "[" + r.mediaType + "]";
                String meta = "Chat " + r.dialogId + " • #" + r.messageId + " • " + fmt.format(new Date(r.deletedAt));
                if (!TextUtils.isEmpty(r.localPath)) {
                    meta += " • saved file";
                }
                items.add(TextDetailSettingsCellFactory.of(baseItemId + i, body, meta));
                copyPayload.add(!TextUtils.isEmpty(r.text) ? r.text : r.localPath);
            }
            items.add(UItem.asShadow("Tap any entry to copy text or file path."));
            items.add(TextSettingsCellFactory.of(clearRow, "Clear Saved Deleted Messages", "").red());
        } else if (mode == MODE_EDITS) {
            List<AyuDatabase.EditRecord> list = db.getEditHistory(250);
            if (list.isEmpty()) {
                items.add(UItem.asShadow("No message edits recorded yet."));
                return;
            }
            items.add(UItem.asHeader("Edit History (" + list.size() + ")"));
            for (int i = 0; i < list.size(); i++) {
                AyuDatabase.EditRecord r = list.get(i);
                String title = "Before: " + r.oldText;
                String sub = "After: " + r.newText + "\nChat " + r.dialogId + " • #" + r.messageId + " • " + fmt.format(new Date(r.editedAt));
                items.add(TextDetailSettingsCellFactory.of(baseItemId + i, title, sub));
                copyPayload.add(r.oldText);
            }
            items.add(UItem.asShadow("Tap any entry to copy the original (before-edit) text."));
            items.add(TextSettingsCellFactory.of(clearRow, "Clear Edit History", "").red());
        } else {
            List<AyuDatabase.TtlMediaRecord> list = db.getSavedTtlMedia(250);
            if (list.isEmpty()) {
                items.add(UItem.asShadow("No view-once / TTL media saved yet."));
                return;
            }
            items.add(UItem.asHeader("Saved TTL Media (" + list.size() + ")"));
            for (int i = 0; i < list.size(); i++) {
                AyuDatabase.TtlMediaRecord r = list.get(i);
                String title = r.mediaType + (TextUtils.isEmpty(r.caption) ? "" : " — " + r.caption);
                String sub = "Chat " + r.dialogId + " • #" + r.messageId + " • " + fmt.format(new Date(r.savedAt)) + "\n" + r.localPath;
                items.add(TextDetailSettingsCellFactory.of(baseItemId + i, title, sub));
                copyPayload.add(r.localPath);
            }
            items.add(UItem.asShadow("Tap any entry to copy its local file path."));
            items.add(TextSettingsCellFactory.of(clearRow, "Clear TTL Media Index", "").red());
        }
    }

    @Override
    protected void onItemClick(UItem item, View view, int position, float x, float y) {
        if (item.id == clearRow) {
            AyuDatabase db = AyuDatabase.getInstance();
            if (db != null) {
                if (mode == MODE_DELETED) {
                    db.clearTable("deleted_messages");
                } else if (mode == MODE_EDITS) {
                    db.clearTable("message_edits");
                } else {
                    db.clearTable("saved_ttl_media");
                }
            }
            if (listView != null && listView.adapter != null) {
                listView.adapter.update(true);
            }
            return;
        }
        int idx = item.id - baseItemId;
        if (idx >= 0 && idx < copyPayload.size()) {
            String value = copyPayload.get(idx);
            if (!TextUtils.isEmpty(value)) {
                AndroidUtilities.addToClipboard(value);
                BulletinFactory.of(this).createCopyBulletin("Copied to clipboard").show();
            }
        }
    }
}
