package com.sentidodigital.stepstreak;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Almacenamiento local de pasos. Cada fila es un bloque de pasos
 * detectado en un momento concreto, con el día ya calculado en
 * hora local para poder agrupar sin conversiones raras.
 */
public class Store extends SQLiteOpenHelper {

    private static final String DB_NAME = "stepstreak.db";
    private static final int DB_VERSION = 1;

    public Store(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE entries ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "ts INTEGER NOT NULL,"
                + "steps INTEGER NOT NULL,"
                + "day TEXT NOT NULL)");
        db.execSQL("CREATE INDEX idx_entries_day ON entries(day)");
        db.execSQL("CREATE INDEX idx_entries_ts ON entries(ts)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS entries");
        onCreate(db);
    }

    public void addSteps(int steps, long ts) {
        if (steps <= 0) {
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("ts", ts);
        cv.put("steps", steps);
        cv.put("day", Dates.dayKey(ts));
        getWritableDatabase().insert("entries", null, cv);
    }

    public int dayTotal(String day) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(steps), 0) FROM entries WHERE day = ?",
                new String[]{day});
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }

    /** Totales por día entre dos claves inclusive. */
    public Map<String, Integer> totalsBetween(String fromDay, String toDay) {
        Map<String, Integer> out = new LinkedHashMap<>();
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT day, SUM(steps) FROM entries WHERE day >= ? AND day <= ? "
                        + "GROUP BY day ORDER BY day",
                new String[]{fromDay, toDay});
        try {
            while (c.moveToNext()) {
                out.put(c.getString(0), c.getInt(1));
            }
        } finally {
            c.close();
        }
        return out;
    }

    /** 24 posiciones con los pasos de cada hora del día indicado. */
    public int[] hourly(String day) {
        int[] hours = new int[24];
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT CAST(strftime('%H', ts / 1000, 'unixepoch', 'localtime') AS INTEGER) AS h,"
                        + " SUM(steps) FROM entries WHERE day = ? GROUP BY h",
                new String[]{day});
        try {
            while (c.moveToNext()) {
                int h = c.getInt(0);
                if (h >= 0 && h < 24) {
                    hours[h] = c.getInt(1);
                }
            }
        } finally {
            c.close();
        }
        return hours;
    }

    public void deleteOlderThan(long ts) {
        getWritableDatabase().delete("entries", "ts < ?", new String[]{String.valueOf(ts)});
    }

    public void clearAll() {
        getWritableDatabase().delete("entries", null, null);
    }

    public int rowCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM entries", null);
        try {
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            c.close();
        }
    }
}
