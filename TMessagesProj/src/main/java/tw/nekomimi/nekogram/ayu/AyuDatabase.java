package tw.nekomimi.nekogram.ayu;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import org.telegram.messenger.ApplicationLoader;

import java.util.ArrayList;
import java.util.List;

/**
 * Self-contained SQLite vault storing deleted messages, edit history diffs,
 * and saved view-once / self-destructing (TTL) media paths.
 * Uses Android's built-in SQLiteOpenHelper so no extra Gradle dependencies are needed.
 */
public class AyuDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "ayu_nekogram_vault.db";
    private static final int DB_VERSION = 1;

    private static volatile AyuDatabase instance;

    public static class DeletedRecord {
        public long id;
        public int account;
        public long dialogId;
        public int messageId;
        public long fromId;
        public int date;
        public long deletedAt;
        public String text;
        public String mediaType;
        public String localPath;
        public int ttlSeconds;
    }

    public static class EditRecord {
        public long id;
        public int account;
        public long dialogId;
        public int messageId;
        public long fromId;
        public String oldText;
        public String newText;
        public long editedAt;
    }

    public static class TtlMediaRecord {
        public long id;
        public int account;
        public long dialogId;
        public int messageId;
        public long fromId;
        public String mediaType;
        public String localPath;
        public String caption;
        public int ttlSeconds;
        public long savedAt;
    }

    public static AyuDatabase getInstance() {
        if (instance == null) {
            synchronized (AyuDatabase.class) {
                if (instance == null && ApplicationLoader.applicationContext != null) {
                    instance = new AyuDatabase(ApplicationLoader.applicationContext);
                }
            }
        }
        return instance;
    }

    private AyuDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS deleted_messages (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "account INTEGER," +
                "dialog_id INTEGER," +
                "message_id INTEGER," +
                "from_id INTEGER," +
                "date INTEGER," +
                "deleted_at INTEGER," +
                "text TEXT," +
                "media_type TEXT," +
                "local_path TEXT," +
                "ttl_seconds INTEGER," +
                "UNIQUE(account, dialog_id, message_id) ON CONFLICT REPLACE" +
                ")");
        db.execSQL("CREATE TABLE IF NOT EXISTS message_edits (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "account INTEGER," +
                "dialog_id INTEGER," +
                "message_id INTEGER," +
                "from_id INTEGER," +
                "old_text TEXT," +
                "new_text TEXT," +
                "edited_at INTEGER" +
                ")");
        db.execSQL("CREATE TABLE IF NOT EXISTS saved_ttl_media (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "account INTEGER," +
                "dialog_id INTEGER," +
                "message_id INTEGER," +
                "from_id INTEGER," +
                "media_type TEXT," +
                "local_path TEXT," +
                "caption TEXT," +
                "ttl_seconds INTEGER," +
                "saved_at INTEGER," +
                "UNIQUE(account, dialog_id, message_id) ON CONFLICT REPLACE" +
                ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        onCreate(db);
    }

    public void insertDeleted(int account, long dialogId, int messageId, long fromId, int date,
                              String text, String mediaType, String localPath, int ttlSeconds) {
        try {
            ContentValues cv = new ContentValues();
            cv.put("account", account);
            cv.put("dialog_id", dialogId);
            cv.put("message_id", messageId);
            cv.put("from_id", fromId);
            cv.put("date", date);
            cv.put("deleted_at", System.currentTimeMillis());
            cv.put("text", text != null ? text : "");
            cv.put("media_type", mediaType != null ? mediaType : "TEXT");
            cv.put("local_path", localPath != null ? localPath : "");
            cv.put("ttl_seconds", ttlSeconds);
            getWritableDatabase().insertWithOnConflict("deleted_messages", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        } catch (Throwable ignore) {
        }
    }

    public void insertEdit(int account, long dialogId, int messageId, long fromId, String oldText, String newText) {
        try {
            ContentValues cv = new ContentValues();
            cv.put("account", account);
            cv.put("dialog_id", dialogId);
            cv.put("message_id", messageId);
            cv.put("from_id", fromId);
            cv.put("old_text", oldText != null ? oldText : "");
            cv.put("new_text", newText != null ? newText : "");
            cv.put("edited_at", System.currentTimeMillis());
            getWritableDatabase().insert("message_edits", null, cv);
        } catch (Throwable ignore) {
        }
    }

    public void insertTtlMedia(int account, long dialogId, int messageId, long fromId,
                               String mediaType, String localPath, String caption, int ttlSeconds) {
        try {
            ContentValues cv = new ContentValues();
            cv.put("account", account);
            cv.put("dialog_id", dialogId);
            cv.put("message_id", messageId);
            cv.put("from_id", fromId);
            cv.put("media_type", mediaType != null ? mediaType : "MEDIA");
            cv.put("local_path", localPath != null ? localPath : "");
            cv.put("caption", caption != null ? caption : "");
            cv.put("ttl_seconds", ttlSeconds);
            cv.put("saved_at", System.currentTimeMillis());
            getWritableDatabase().insertWithOnConflict("saved_ttl_media", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        } catch (Throwable ignore) {
        }
    }

    public List<DeletedRecord> getDeletedMessages(int limit) {
        List<DeletedRecord> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, account, dialog_id, message_id, from_id, date, deleted_at, text, media_type, local_path, ttl_seconds " +
                        "FROM deleted_messages ORDER BY deleted_at DESC LIMIT ?",
                new String[]{String.valueOf(limit)})) {
            while (c.moveToNext()) {
                DeletedRecord r = new DeletedRecord();
                r.id = c.getLong(0);
                r.account = c.getInt(1);
                r.dialogId = c.getLong(2);
                r.messageId = c.getInt(3);
                r.fromId = c.getLong(4);
                r.date = c.getInt(5);
                r.deletedAt = c.getLong(6);
                r.text = c.getString(7);
                r.mediaType = c.getString(8);
                r.localPath = c.getString(9);
                r.ttlSeconds = c.getInt(10);
                out.add(r);
            }
        } catch (Throwable ignore) {
        }
        return out;
    }

    public List<EditRecord> getEditHistory(int limit) {
        List<EditRecord> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, account, dialog_id, message_id, from_id, old_text, new_text, edited_at " +
                        "FROM message_edits ORDER BY edited_at DESC LIMIT ?",
                new String[]{String.valueOf(limit)})) {
            while (c.moveToNext()) {
                EditRecord r = new EditRecord();
                r.id = c.getLong(0);
                r.account = c.getInt(1);
                r.dialogId = c.getLong(2);
                r.messageId = c.getInt(3);
                r.fromId = c.getLong(4);
                r.oldText = c.getString(5);
                r.newText = c.getString(6);
                r.editedAt = c.getLong(7);
                out.add(r);
            }
        } catch (Throwable ignore) {
        }
        return out;
    }

    public List<TtlMediaRecord> getSavedTtlMedia(int limit) {
        List<TtlMediaRecord> out = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery(
                "SELECT id, account, dialog_id, message_id, from_id, media_type, local_path, caption, ttl_seconds, saved_at " +
                        "FROM saved_ttl_media ORDER BY saved_at DESC LIMIT ?",
                new String[]{String.valueOf(limit)})) {
            while (c.moveToNext()) {
                TtlMediaRecord r = new TtlMediaRecord();
                r.id = c.getLong(0);
                r.account = c.getInt(1);
                r.dialogId = c.getLong(2);
                r.messageId = c.getInt(3);
                r.fromId = c.getLong(4);
                r.mediaType = c.getString(5);
                r.localPath = c.getString(6);
                r.caption = c.getString(7);
                r.ttlSeconds = c.getInt(8);
                r.savedAt = c.getLong(9);
                out.add(r);
            }
        } catch (Throwable ignore) {
        }
        return out;
    }

    public int countTable(String table) {
        try (Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + table, null)) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        } catch (Throwable ignore) {
        }
        return 0;
    }

    public void clearTable(String table) {
        try {
            getWritableDatabase().delete(table, null, null);
        } catch (Throwable ignore) {
        }
    }
}
