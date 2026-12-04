package com.university.registration;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

public class OfflineStore {

    private static final String PREFS = "offline_records";
    private static final String KEY = "records";

    /** Saves one record locally on the device. */
    public static void save(Context ctx, String type, Map<String, String> fields) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        try {
            JSONArray all = new JSONArray(sp.getString(KEY, "[]"));

            JSONObject rec = new JSONObject();
            rec.put("type", type);
            rec.put("savedAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss",
                    Locale.getDefault()).format(new Date()));
            for (Map.Entry<String, String> e : fields.entrySet()) {
                rec.put(e.getKey(), e.getValue());
            }

            all.put(rec);
            sp.edit().putString(KEY, all.toString()).apply();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    /** How many records are stored locally. */
    public static int count(Context ctx) {
        try {
            return new JSONArray(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(KEY, "[]")).length();
        } catch (JSONException e) {
            return 0;
        }
    }

    /** Deletes all local records. */
    public static void clear(Context ctx) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply();
    }
}