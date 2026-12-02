package com.davinci.tuagencia.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.davinci.tuagencia.model.AgencyRating;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * DAO para gestionar las calificaciones (1 a 5 estrellas) otorgadas por clientes
 * particulares a las concesionarias tras completar un turno confirmado.
 * Mantiene sincronizado el promedio en la tabla concesionarias.
 */
public class AgencyRatingDAO {

    private static final String TAG = "AgencyRatingDAO";
    private final DatabaseHelper dbHelper;

    public AgencyRatingDAO(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Guarda o actualiza la calificación de un cliente para una agencia (1 a 5 estrellas)
     * y recalcula inmediatamente el promedio almacenado en la tabla concesionarias.
     */
    public boolean saveOrUpdateRating(int agencyId, int clientUserId, float rating) {
        if (agencyId <= 0 || clientUserId <= 0 || rating < 1.0f || rating > 5.0f) {
            return false;
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        dbHelper.createRatingsTable(db);

        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());

        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put(DatabaseHelper.COL_RATING_AGENCY_ID, agencyId);
            values.put(DatabaseHelper.COL_RATING_CLIENT_USER_ID, clientUserId);
            values.put(DatabaseHelper.COL_RATING_VALUE, rating);
            values.put(DatabaseHelper.COL_RATING_UPDATED_AT, now);

            long rowId = db.insertWithOnConflict(
                    DatabaseHelper.TABLE_RATINGS,
                    null,
                    values,
                    SQLiteDatabase.CONFLICT_REPLACE
            );

            if (rowId == -1) {
                return false;
            }

            recalculateAgencyAverage(db, agencyId);
            db.setTransactionSuccessful();
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error en saveOrUpdateRating", e);
            return false;
        } finally {
            db.endTransaction();
        }
    }

    /**
     * Recalcula el promedio de calificaciones de una agencia y actualiza concesionarias.calificacion.
     */
    public void recalculateAgencyAverage(SQLiteDatabase db, int agencyId) {
        float avg = 0.0f;
        Cursor cursor = db.rawQuery(
                "SELECT AVG(" + DatabaseHelper.COL_RATING_VALUE + ") FROM " + DatabaseHelper.TABLE_RATINGS
                        + " WHERE " + DatabaseHelper.COL_RATING_AGENCY_ID + " = ?",
                new String[]{String.valueOf(agencyId)}
        );
        if (cursor != null) {
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                avg = cursor.getFloat(0);
            }
            cursor.close();
        }

        // Redondear a 1 decimal
        float rounded = Math.round(avg * 10.0f) / 10.0f;

        ContentValues agencyValues = new ContentValues();
        agencyValues.put(DatabaseHelper.COL_AGENCY_CALIFICACION, rounded);
        db.update(
                DatabaseHelper.TABLE_AGENCIES,
                agencyValues,
                DatabaseHelper.COL_AGENCY_ID + " = ?",
                new String[]{String.valueOf(agencyId)}
        );
    }

    /**
     * Obtiene la calificación previa de un cliente para una agencia específica, o null si aún no calificó.
     */
    public AgencyRating getByAgencyAndClient(int agencyId, int clientUserId) {
        if (agencyId <= 0 || clientUserId <= 0) return null;
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createRatingsTable(db);

            Cursor cursor = db.rawQuery(
                    "SELECT * FROM " + DatabaseHelper.TABLE_RATINGS
                            + " WHERE " + DatabaseHelper.COL_RATING_AGENCY_ID + " = ? AND "
                            + DatabaseHelper.COL_RATING_CLIENT_USER_ID + " = ? LIMIT 1",
                    new String[]{String.valueOf(agencyId), String.valueOf(clientUserId)}
            );
            AgencyRating result = null;
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    result = new AgencyRating(
                            cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_RATING_ID)),
                            cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_RATING_AGENCY_ID)),
                            cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_RATING_CLIENT_USER_ID)),
                            cursor.getFloat(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_RATING_VALUE)),
                            cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_RATING_UPDATED_AT))
                    );
                }
                cursor.close();
            }
            return result;
        } catch (Exception e) {
            Log.e(TAG, "Error en getByAgencyAndClient", e);
            return null;
        }
    }

    /**
     * Devuelve un mapa agencyId -> rating con todas las calificaciones emitidas por un cliente.
     */
    public Map<Integer, Float> getUserRatingsMap(int clientUserId) {
        Map<Integer, Float> map = new HashMap<>();
        if (clientUserId <= 0) return map;
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createRatingsTable(db);

            Cursor cursor = db.rawQuery(
                    "SELECT " + DatabaseHelper.COL_RATING_AGENCY_ID + ", " + DatabaseHelper.COL_RATING_VALUE
                            + " FROM " + DatabaseHelper.TABLE_RATINGS
                            + " WHERE " + DatabaseHelper.COL_RATING_CLIENT_USER_ID + " = ?",
                    new String[]{String.valueOf(clientUserId)}
            );
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    map.put(cursor.getInt(0), cursor.getFloat(1));
                }
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error en getUserRatingsMap", e);
        }
        return map;
    }

    /**
     * Cantidad de calificaciones recibidas por una agencia.
     */
    public int getRatingCountByAgencyId(int agencyId) {
        int count = 0;
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createRatingsTable(db);

            Cursor cursor = db.rawQuery(
                    "SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_RATINGS
                            + " WHERE " + DatabaseHelper.COL_RATING_AGENCY_ID + " = ?",
                    new String[]{String.valueOf(agencyId)}
            );
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    count = cursor.getInt(0);
                }
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error en getRatingCountByAgencyId", e);
        }
        return count;
    }

    /**
     * Elimina todas las calificaciones asociadas a una concesionaria.
     */
    public int deleteByAgencyId(int agencyId) {
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            dbHelper.createRatingsTable(db);
            return db.delete(
                    DatabaseHelper.TABLE_RATINGS,
                    DatabaseHelper.COL_RATING_AGENCY_ID + " = ?",
                    new String[]{String.valueOf(agencyId)}
            );
        } catch (Exception e) {
            Log.e(TAG, "Error en deleteByAgencyId", e);
            return 0;
        }
    }
}
