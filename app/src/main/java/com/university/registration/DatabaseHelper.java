package com.university.registration;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

/**
 * Local SQLite database. Every record is written here FIRST (works offline),
 * with synced = 0. syncPending() then pushes unsynced rows to Firebase and
 * flips synced to 1 once Firebase confirms the write.
 *
 * File on the phone: /data/data/com.university.registration/databases/registration.db
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "registration.db";
    private static final int DB_VERSION = 1;

    public static final String T_STUDENTS = "students";
    public static final String T_HOSTELS = "hostels";
    public static final String T_LIBRARY = "library";
    public static final String T_PAYMENTS = "payments";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper get(Context c) {
        if (instance == null) instance = new DatabaseHelper(c.getApplicationContext());
        return instance;
    }

    private DatabaseHelper(Context c) {
        super(c, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_STUDENTS + " ("
                + "idNo TEXT PRIMARY KEY, name TEXT, regNo TEXT, gender TEXT, "
                + "course TEXT, department TEXT, status TEXT, "
                + "registeredAt INTEGER, synced INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE " + T_HOSTELS + " ("
                + "studentId TEXT PRIMARY KEY, location TEXT, roomType TEXT, "
                + "sharable TEXT, savedAt INTEGER, synced INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE " + T_LIBRARY + " ("
                + "firebaseKey TEXT PRIMARY KEY, isbn TEXT, author TEXT, title TEXT, "
                + "dateBorrowed TEXT, dateReturn TEXT, studentId TEXT, "
                + "savedAt INTEGER, synced INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE " + T_PAYMENTS + " ("
                + "studentId TEXT PRIMARY KEY, phone TEXT, amount INTEGER, "
                + "checkoutRequestId TEXT, status TEXT, "
                + "savedAt INTEGER, synced INTEGER DEFAULT 0)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        db.execSQL("DROP TABLE IF EXISTS " + T_STUDENTS);
        db.execSQL("DROP TABLE IF EXISTS " + T_HOSTELS);
        db.execSQL("DROP TABLE IF EXISTS " + T_LIBRARY);
        db.execSQL("DROP TABLE IF EXISTS " + T_PAYMENTS);
        onCreate(db);
    }

    // ------------------------------------------------------------------
    // INSERT / UPDATE
    // ------------------------------------------------------------------

    public void saveStudent(String idNo, String name, String regNo, String gender,
                            String course, String department, String status) {
        ContentValues v = new ContentValues();
        v.put("idNo", idNo);
        v.put("name", name);
        v.put("regNo", regNo);
        v.put("gender", gender);
        v.put("course", course);
        v.put("department", department);
        v.put("status", status);
        v.put("registeredAt", System.currentTimeMillis());
        v.put("synced", 0);
        getWritableDatabase().insertWithOnConflict(T_STUDENTS, null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void updateStudentStatus(String idNo, String status) {
        ContentValues v = new ContentValues();
        v.put("status", status);
        v.put("synced", 0);
        getWritableDatabase().update(T_STUDENTS, v, "idNo = ?", new String[]{idNo});
    }

    public void saveHostel(String studentId, String location, String roomType, String sharable) {
        ContentValues v = new ContentValues();
        v.put("studentId", studentId);
        v.put("location", location);
        v.put("roomType", roomType);
        v.put("sharable", sharable);
        v.put("savedAt", System.currentTimeMillis());
        v.put("synced", 0);
        getWritableDatabase().insertWithOnConflict(T_HOSTELS, null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void saveLibrary(String firebaseKey, String isbn, String author, String title,
                            String dateBorrowed, String dateReturn, String studentId) {
        ContentValues v = new ContentValues();
        v.put("firebaseKey", firebaseKey);
        v.put("isbn", isbn);
        v.put("author", author);
        v.put("title", title);
        v.put("dateBorrowed", dateBorrowed);
        v.put("dateReturn", dateReturn);
        v.put("studentId", studentId);
        v.put("savedAt", System.currentTimeMillis());
        v.put("synced", 0);
        getWritableDatabase().insertWithOnConflict(T_LIBRARY, null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void savePayment(String studentId, String phone, int amount,
                            String checkoutRequestId, String status) {
        ContentValues v = new ContentValues();
        v.put("studentId", studentId);
        v.put("phone", phone);
        v.put("amount", amount);
        v.put("checkoutRequestId", checkoutRequestId);
        v.put("status", status);
        v.put("savedAt", System.currentTimeMillis());
        v.put("synced", 0);
        getWritableDatabase().insertWithOnConflict(T_PAYMENTS, null, v,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ------------------------------------------------------------------
    // READ
    // ------------------------------------------------------------------

    public Cursor getStudent(String idNo) {
        return getReadableDatabase().query(T_STUDENTS, null, "idNo = ?",
                new String[]{idNo}, null, null, null);
    }

    public Cursor getAllStudents() {
        return getReadableDatabase().query(T_STUDENTS, null, null, null,
                null, null, "registeredAt DESC");
    }

    /** Number of records (across all tables) not yet confirmed by Firebase. */
    public int countUnsynced() {
        int n = 0;
        for (String t : new String[]{T_STUDENTS, T_HOSTELS, T_LIBRARY, T_PAYMENTS}) {
            try (Cursor c = getReadableDatabase().rawQuery(
                    "SELECT COUNT(*) FROM " + t + " WHERE synced = 0", null)) {
                if (c.moveToFirst()) n += c.getInt(0);
            }
        }
        return n;
    }

    // ------------------------------------------------------------------
    // SYNC TO FIREBASE
    // ------------------------------------------------------------------

    private void markSynced(String table, String keyCol, String keyVal) {
        ContentValues v = new ContentValues();
        v.put("synced", 1);
        getWritableDatabase().update(table, v, keyCol + " = ?", new String[]{keyVal});
    }

    private static String s(Cursor c, String col) {
        return c.getString(c.getColumnIndexOrThrow(col));
    }

    /**
     * Pushes every unsynced row to Firebase. With persistence enabled (App.java)
     * the success callback fires only when the SERVER confirms the write, so
     * synced = 1 truly means "safely on the server". Safe to call repeatedly.
     */
    public void syncPending() {
        FirebaseDatabase fb = FirebaseDatabase.getInstance();
        SQLiteDatabase db = getReadableDatabase();

        try (Cursor c = db.query(T_STUDENTS, null, "synced = 0", null, null, null, null)) {
            while (c.moveToNext()) {
                final String id = s(c, "idNo");
                Map<String, Object> m = new HashMap<>();
                m.put("idNo", id);
                m.put("name", s(c, "name"));
                m.put("regNo", s(c, "regNo"));
                m.put("gender", s(c, "gender"));
                m.put("course", s(c, "course"));
                m.put("department", s(c, "department"));
                m.put("status", s(c, "status"));
                m.put("registeredAt", c.getLong(c.getColumnIndexOrThrow("registeredAt")));
                fb.getReference("students").child(id).setValue(m)
                        .addOnSuccessListener(x -> markSynced(T_STUDENTS, "idNo", id));
            }
        }

        try (Cursor c = db.query(T_HOSTELS, null, "synced = 0", null, null, null, null)) {
            while (c.moveToNext()) {
                final String id = s(c, "studentId");
                Map<String, Object> m = new HashMap<>();
                m.put("studentId", id);
                m.put("location", s(c, "location"));
                m.put("roomType", s(c, "roomType"));
                m.put("sharable", s(c, "sharable"));
                fb.getReference("hostels").child(id).setValue(m)
                        .addOnSuccessListener(x -> markSynced(T_HOSTELS, "studentId", id));
            }
        }

        try (Cursor c = db.query(T_LIBRARY, null, "synced = 0", null, null, null, null)) {
            while (c.moveToNext()) {
                final String key = s(c, "firebaseKey");
                Map<String, Object> m = new HashMap<>();
                m.put("isbn", s(c, "isbn"));
                m.put("author", s(c, "author"));
                m.put("title", s(c, "title"));
                m.put("dateBorrowed", s(c, "dateBorrowed"));
                m.put("dateReturn", s(c, "dateReturn"));
                m.put("studentId", s(c, "studentId"));
                fb.getReference("library").child(key).setValue(m)
                        .addOnSuccessListener(x -> markSynced(T_LIBRARY, "firebaseKey", key));
            }
        }

        try (Cursor c = db.query(T_PAYMENTS, null, "synced = 0", null, null, null, null)) {
            while (c.moveToNext()) {
                final String id = s(c, "studentId");
                Map<String, Object> m = new HashMap<>();
                m.put("phone", s(c, "phone"));
                m.put("amount", c.getInt(c.getColumnIndexOrThrow("amount")));
                m.put("checkoutRequestId", s(c, "checkoutRequestId"));
                m.put("status", s(c, "status"));
                fb.getReference("payments").child(id).setValue(m)
                        .addOnSuccessListener(x -> markSynced(T_PAYMENTS, "studentId", id));
            }
        }
    }
}