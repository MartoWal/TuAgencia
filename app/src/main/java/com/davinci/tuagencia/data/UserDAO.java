package com.davinci.tuagencia.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.davinci.tuagencia.model.User;

/**
 * Objeto de Acceso a Datos (DAO) para la entidad Usuario (Clase 09 y 12).
 * Gestiona el CRUD completo de usuarios en la base de datos SQLite.
 */
public class UserDAO {

    private final DatabaseHelper dbHelper;

    public UserDAO(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Registra un nuevo usuario en la base de datos (CREATE).
     */
    public long insert(User user) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_USER_NOMBRE, user.getNombre());
        values.put(DatabaseHelper.COL_USER_EMAIL, user.getEmail().trim().toLowerCase());
        values.put(DatabaseHelper.COL_USER_PASSWORD, user.getPassword());
        values.put(DatabaseHelper.COL_USER_TELEFONO, user.getTelefono());
        values.put(DatabaseHelper.COL_USER_ROL, user.getRol());
        values.put(DatabaseHelper.COL_USER_FECHA, user.getFechaRegistro());
        return db.insert(DatabaseHelper.TABLE_USERS, null, values);
    }

    /**
     * Autentica un usuario verificando credenciales (READ).
     */
    public User authenticate(String email, String password) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        User user = null;
        String query = "SELECT * FROM " + DatabaseHelper.TABLE_USERS + " WHERE "
                + DatabaseHelper.COL_USER_EMAIL + " = ? AND "
                + DatabaseHelper.COL_USER_PASSWORD + " = ? LIMIT 1";

        Cursor cursor = db.rawQuery(query, new String[]{email.trim().toLowerCase(), password});
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                user = mapCursorToUser(cursor);
            }
            cursor.close();
        }
        return user;
    }

    /**
     * Obtiene un usuario por su ID de clave primaria (READ).
     */
    public User getById(int id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        User user = null;
        String query = "SELECT * FROM " + DatabaseHelper.TABLE_USERS + " WHERE "
                + DatabaseHelper.COL_USER_ID + " = ? LIMIT 1";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(id)});
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                user = mapCursorToUser(cursor);
            }
            cursor.close();
        }
        return user;
    }

    /**
     * Obtiene un usuario por su correo electrónico (READ), útil para vincular cuentas de Google OAuth.
     */
    public User getByEmail(String email) {
        if (email == null || email.trim().isEmpty()) return null;
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        User user = null;
        String query = "SELECT * FROM " + DatabaseHelper.TABLE_USERS + " WHERE "
                + DatabaseHelper.COL_USER_EMAIL + " = ? LIMIT 1";

        Cursor cursor = db.rawQuery(query, new String[]{email.trim().toLowerCase()});
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                user = mapCursorToUser(cursor);
            }
            cursor.close();
        }
        return user;
    }

    /**
     * Valida si un email ya existe en la base de datos para evitar ingresos repetidos (Consigna TP).
     */
    public boolean isEmailTaken(String email) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        boolean exists = false;
        String query = "SELECT " + DatabaseHelper.COL_USER_ID + " FROM " + DatabaseHelper.TABLE_USERS
                + " WHERE " + DatabaseHelper.COL_USER_EMAIL + " = ? LIMIT 1";

        Cursor cursor = db.rawQuery(query, new String[]{email.trim().toLowerCase()});
        if (cursor != null) {
            exists = (cursor.getCount() > 0);
            cursor.close();
        }
        return exists;
    }

    /**
     * Actualiza nombre y teléfono de un usuario (UPDATE).
     */
    public int update(User user) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_USER_NOMBRE, user.getNombre());
        values.put(DatabaseHelper.COL_USER_TELEFONO, user.getTelefono());

        return db.update(DatabaseHelper.TABLE_USERS, values,
                DatabaseHelper.COL_USER_ID + " = ?",
                new String[]{String.valueOf(user.getId())});
    }

    /**
     * Actualiza la contraseña del usuario (UPDATE).
     */
    public int updatePassword(int userId, String newPassword) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_USER_PASSWORD, newPassword);

        return db.update(DatabaseHelper.TABLE_USERS, values,
                DatabaseHelper.COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
    }

    /**
     * Elimina una cuenta de usuario por su ID (DELETE).
     */
    public int delete(int userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(DatabaseHelper.TABLE_USERS,
                DatabaseHelper.COL_USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
    }

    private User mapCursorToUser(Cursor cursor) {
        int id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_ID));
        String nombre = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_NOMBRE));
        String email = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_EMAIL));
        String password = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_PASSWORD));
        String telefono = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_TELEFONO));
        int rolIdx = cursor.getColumnIndex(DatabaseHelper.COL_USER_ROL);
        String rol = rolIdx >= 0 ? cursor.getString(rolIdx) : User.ROLE_PARTICULAR;
        String fecha = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_FECHA));

        return new User(id, nombre, email, password, telefono, rol, fecha);
    }
}
