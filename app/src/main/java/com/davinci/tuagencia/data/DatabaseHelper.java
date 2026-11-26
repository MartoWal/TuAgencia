package com.davinci.tuagencia.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.davinci.tuagencia.model.User;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Base de Datos SQLite nativa mediante SQLiteOpenHelper (Clase 09).
 * Maneja la creación, versionado y datos semilla (seeding) iniciales.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "tu_agencia.db";
    private static final int DATABASE_VERSION = 6;

    // Tabla Usuarios
    public static final String TABLE_USERS = "usuarios";
    public static final String COL_USER_ID = "id";
    public static final String COL_USER_NOMBRE = "nombre";
    public static final String COL_USER_EMAIL = "email";
    public static final String COL_USER_PASSWORD = "password";
    public static final String COL_USER_TELEFONO = "telefono";
    public static final String COL_USER_ROL = "rol";
    public static final String COL_USER_FECHA = "fecha_registro";

    // Tabla Concesionarias
    public static final String TABLE_AGENCIES = "concesionarias";
    public static final String COL_AGENCY_ID = "id";
    public static final String COL_AGENCY_USER_ID = "user_id";
    public static final String COL_AGENCY_NOMBRE = "nombre";
    public static final String COL_AGENCY_RAZON_SOCIAL = "razon_social";
    public static final String COL_AGENCY_CUIT = "cuit";
    public static final String COL_AGENCY_DIRECCION = "direccion";
    public static final String COL_AGENCY_CIUDAD = "ciudad";
    public static final String COL_AGENCY_PROVINCIA = "provincia";
    public static final String COL_AGENCY_TELEFONO = "telefono";
    public static final String COL_AGENCY_EMAIL = "email";
    public static final String COL_AGENCY_WEB = "web";
    public static final String COL_AGENCY_LATITUD = "latitud";
    public static final String COL_AGENCY_LONGITUD = "longitud";
    public static final String COL_AGENCY_MARCAS = "marcas";
    public static final String COL_AGENCY_TIPO = "tipo_vehiculos";
    public static final String COL_AGENCY_CALIFICACION = "calificacion";
    public static final String COL_AGENCY_FECHA = "fecha_creacion";

    // Tabla Turnos / Visitas Programadas
    public static final String TABLE_APPOINTMENTS = "turnos";
    public static final String COL_APP_ID = "id";
    public static final String COL_APP_AGENCY_ID = "agency_id";
    public static final String COL_APP_AGENCY_NOMBRE = "agency_nombre";
    public static final String COL_APP_CLIENT_USER_ID = "client_user_id";
    public static final String COL_APP_CLIENT_NOMBRE = "client_nombre";
    public static final String COL_APP_CLIENT_TELEFONO = "client_telefono";
    public static final String COL_APP_CLIENT_EMAIL = "client_email";
    public static final String COL_APP_MOTIVO = "motivo";
    public static final String COL_APP_FECHA = "fecha";
    public static final String COL_APP_HORA = "hora";
    public static final String COL_APP_COMENTARIOS = "comentarios";
    public static final String COL_APP_ESTADO = "estado";
    public static final String COL_APP_MOTIVO_CANCELACION = "motivo_cancelacion";
    public static final String COL_APP_FECHA_CREACION = "fecha_creacion";

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Creación de tabla usuarios
        String createUsersTable = "CREATE TABLE " + TABLE_USERS + " ("
                + COL_USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_USER_NOMBRE + " TEXT NOT NULL, "
                + COL_USER_EMAIL + " TEXT UNIQUE NOT NULL, "
                + COL_USER_PASSWORD + " TEXT NOT NULL, "
                + COL_USER_TELEFONO + " TEXT, "
                + COL_USER_ROL + " TEXT NOT NULL DEFAULT '" + User.ROLE_PARTICULAR + "', "
                + COL_USER_FECHA + " TEXT NOT NULL);";
        db.execSQL(createUsersTable);

        // Creación de tabla concesionarias
        String createAgenciesTable = "CREATE TABLE " + TABLE_AGENCIES + " ("
                + COL_AGENCY_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COL_AGENCY_USER_ID + " INTEGER DEFAULT 0, "
                + COL_AGENCY_NOMBRE + " TEXT NOT NULL, "
                + COL_AGENCY_RAZON_SOCIAL + " TEXT, "
                + COL_AGENCY_CUIT + " TEXT, "
                + COL_AGENCY_DIRECCION + " TEXT NOT NULL, "
                + COL_AGENCY_CIUDAD + " TEXT NOT NULL, "
                + COL_AGENCY_PROVINCIA + " TEXT NOT NULL, "
                + COL_AGENCY_TELEFONO + " TEXT, "
                + COL_AGENCY_EMAIL + " TEXT, "
                + COL_AGENCY_WEB + " TEXT, "
                + COL_AGENCY_LATITUD + " REAL NOT NULL, "
                + COL_AGENCY_LONGITUD + " REAL NOT NULL, "
                + COL_AGENCY_MARCAS + " TEXT NOT NULL, "
                + COL_AGENCY_TIPO + " TEXT NOT NULL, "
                + COL_AGENCY_CALIFICACION + " REAL DEFAULT 5.0, "
                + COL_AGENCY_FECHA + " TEXT NOT NULL);";
        db.execSQL(createAgenciesTable);

        // Creación de tabla turnos y visitas programadas
        createAppointmentsTable(db);

        // Inserción de Datos Semilla Iniciales
        insertInitialSeedData(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        // Garantía absoluta: asegurarse de que la tabla 'turnos' y sus columnas existan siempre
        createAppointmentsTable(db);
        ensureAppointmentsTableColumns(db);
    }

    public void createAppointmentsTable(SQLiteDatabase db) {
        try {
            String createAppointmentsTable = "CREATE TABLE IF NOT EXISTS " + TABLE_APPOINTMENTS + " ("
                    + COL_APP_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_APP_AGENCY_ID + " INTEGER NOT NULL, "
                    + COL_APP_AGENCY_NOMBRE + " TEXT NOT NULL, "
                    + COL_APP_CLIENT_USER_ID + " INTEGER NOT NULL, "
                    + COL_APP_CLIENT_NOMBRE + " TEXT NOT NULL, "
                    + COL_APP_CLIENT_TELEFONO + " TEXT, "
                    + COL_APP_CLIENT_EMAIL + " TEXT, "
                    + COL_APP_MOTIVO + " TEXT NOT NULL, "
                    + COL_APP_FECHA + " TEXT NOT NULL, "
                    + COL_APP_HORA + " TEXT NOT NULL, "
                    + COL_APP_COMENTARIOS + " TEXT, "
                    + COL_APP_ESTADO + " TEXT NOT NULL DEFAULT 'PENDIENTE', "
                    + COL_APP_MOTIVO_CANCELACION + " TEXT, "
                    + COL_APP_FECHA_CREACION + " TEXT NOT NULL);";
            db.execSQL(createAppointmentsTable);
        } catch (Exception e) {
            android.util.Log.e("DatabaseHelper", "Error en createAppointmentsTable: " + e.getMessage());
        }
    }

    public void ensureAppointmentsTableColumns(SQLiteDatabase db) {
        try {
            Cursor cursor = db.rawQuery("PRAGMA table_info(" + TABLE_APPOINTMENTS + ")", null);
            boolean hasMotivoCancelacion = false;
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String colName = cursor.getString(1);
                    if (COL_APP_MOTIVO_CANCELACION.equalsIgnoreCase(colName)) {
                        hasMotivoCancelacion = true;
                        break;
                    }
                }
                cursor.close();
            }
            if (!hasMotivoCancelacion) {
                db.execSQL("ALTER TABLE " + TABLE_APPOINTMENTS + " ADD COLUMN " + COL_APP_MOTIVO_CANCELACION + " TEXT");
            }
        } catch (Exception e) {
            android.util.Log.e("DatabaseHelper", "Error en ensureAppointmentsTableColumns: " + e.getMessage());
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN " + COL_USER_ROL
                    + " TEXT NOT NULL DEFAULT '" + User.ROLE_PARTICULAR + "'");
            db.execSQL("UPDATE " + TABLE_USERS + " SET " + COL_USER_ROL + " = '" + User.ROLE_ADMIN
                    + "' WHERE " + COL_USER_EMAIL + " = 'admin@tuagencia.com'");
            db.execSQL("ALTER TABLE " + TABLE_AGENCIES + " ADD COLUMN " + COL_AGENCY_USER_ID
                    + " INTEGER DEFAULT 0");
        }
        if (oldVersion < 3) {
            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            seedDemoRoleAccounts(db, currentDate);
        }
        if (oldVersion < 5) {
            createAppointmentsTable(db);
            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            seedDemoAppointments(db, currentDate);
        }
        if (oldVersion < 6) {
            ensureAppointmentsTableColumns(db);
        }
    }

    private void insertInitialSeedData(SQLiteDatabase db) {
        String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());

        // 1. Usuarios Demo por Rol (Admin, Particular y Agencia)
        long adminId = insertUserIfMissing(db, "Administrador TuAgencia", "admin@tuagencia.com",
                "admin123", "11-4567-8900", User.ROLE_ADMIN, currentDate);
        int ownerAdminId = adminId > 0 ? (int) adminId : 1;

        // 2. Concesionarias Reales de Argentina distribuidas en distintas provincias
        insertAgencySeed(db, ownerAdminId, "Toyota Kansai", "Kansai S.A.", "30-68954123-8",
                "Av. Rivadavia 8981", "Flores", "Ciudad Autónoma de Buenos Aires (CABA)",
                "011 4674-0000", "ventas@kansai.com.ar", "https://www.kansai.com.ar",
                -34.6366, -58.4845, "Toyota", "0km y Usados (Ambos)", 4.8f, currentDate);

        insertAgencySeed(db, ownerAdminId, "Dietrich Ford & VW", "Dietrich S.A.", "30-54128963-4",
                "Av. Corrientes 4242", "Almagro", "Ciudad Autónoma de Buenos Aires (CABA)",
                "011 5354-9000", "info@dietrich.com.ar", "https://www.dietrich.com.ar",
                -34.6037, -58.4258, "Ford, Volkswagen", "0km y Usados (Ambos)", 4.6f, currentDate);

        insertAgencySeed(db, ownerAdminId, "Pesado Castro Motors", "Pesado Castro S.A.", "30-61245897-2",
                "Av. Pellegrini 3700", "Rosario", "Santa Fe",
                "0341 437-8000", "contacto@pesadocastro.com.ar", "https://www.pesadocastro.com.ar",
                -32.9602, -60.6725, "Chevrolet", "Solo vehículos 0km", 4.7f, currentDate);

        insertAgencySeed(db, ownerAdminId, "Mundo Maipú Automotores", "Maipú Automotores S.A.", "30-58963214-7",
                "Av. Colón 4000", "Córdoba Capital", "Córdoba",
                "0351 485-9500", "info@mundomaipu.com.ar", "https://www.mundomaipu.com.ar",
                -31.3991, -64.2255, "Volkswagen, Ford, Audi", "0km y Usados (Ambos)", 4.9f, currentDate);

        insertAgencySeed(db, ownerAdminId, "Yacopini Motors", "Arturo Yacopini e Hijos S.A.", "30-52369874-1",
                "Av. San Martín 600", "Godoy Cruz", "Mendoza",
                "0261 422-2848", "ventas@yacopinimotors.com.ar", "https://www.yacopinimotors.com.ar",
                -32.9150, -68.8475, "Nissan, Chevrolet", "0km y Usados (Ambos)", 4.5f, currentDate);

        insertAgencySeed(db, ownerAdminId, "Fadua Concesionario Oficial", "Fadua S.A.", "30-67451239-0",
                "Av. Ex Combatientes de Malvinas 3800", "Salta Capital", "Salta",
                "0387 429-0000", "contacto@fadua.com.ar", "https://www.fadua.com.ar",
                -24.8194, -65.4385, "Fiat, Jeep", "0km y Usados (Ambos)", 4.4f, currentDate);

        // 3. Usuarios Demo Particular y Agencia (asocia Toyota Kansai al usuario Agencia)
        seedDemoRoleAccounts(db, currentDate);

        // 4. Turnos Demo Iniciales
        seedDemoAppointments(db, currentDate);
    }

    private void seedDemoAppointments(SQLiteDatabase db, String currentDate) {
        try {
            // Verificar si ya existen turnos
            Cursor checkCursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_APPOINTMENTS, null);
            if (checkCursor != null) {
                if (checkCursor.moveToFirst() && checkCursor.getInt(0) > 0) {
                    checkCursor.close();
                    return;
                }
                checkCursor.close();
            }

            // Obtener ID de Toyota Kansai
            int kansaiId = 1;
            Cursor agencyCursor = db.rawQuery("SELECT " + COL_AGENCY_ID + " FROM " + TABLE_AGENCIES
                    + " WHERE " + COL_AGENCY_NOMBRE + " LIKE '%Kansai%' LIMIT 1", null);
            if (agencyCursor != null) {
                if (agencyCursor.moveToFirst()) {
                    kansaiId = agencyCursor.getInt(0);
                }
                agencyCursor.close();
            }

            // Obtener ID del usuario particular
            int particularId = 2;
            Cursor userCursor = db.rawQuery("SELECT " + COL_USER_ID + " FROM " + TABLE_USERS
                    + " WHERE " + COL_USER_EMAIL + " = 'particular@tuagencia.com' LIMIT 1", null);
            if (userCursor != null) {
                if (userCursor.moveToFirst()) {
                    particularId = userCursor.getInt(0);
                }
                userCursor.close();
            }

            // Insertar turno demo para Toyota Kansai
            ContentValues t1 = new ContentValues();
            t1.put(COL_APP_AGENCY_ID, kansaiId);
            t1.put(COL_APP_AGENCY_NOMBRE, "Toyota Kansai");
            t1.put(COL_APP_CLIENT_USER_ID, particularId);
            t1.put(COL_APP_CLIENT_NOMBRE, "Cliente Particular");
            t1.put(COL_APP_CLIENT_TELEFONO, "11-5555-1234");
            t1.put(COL_APP_CLIENT_EMAIL, "particular@tuagencia.com");
            t1.put(COL_APP_MOTIVO, "Posible compra de vehículo");
            t1.put(COL_APP_FECHA, "2026-11-25");
            t1.put(COL_APP_HORA, "15:30");
            t1.put(COL_APP_COMENTARIOS, "Interesado en conocer el Toyota Corolla Cross y opciones de financiación.");
            t1.put(COL_APP_ESTADO, "PENDIENTE");
            t1.put(COL_APP_FECHA_CREACION, currentDate);
            db.insert(TABLE_APPOINTMENTS, null, t1);

            // Turno demo para otra agencia
            int dietrichId = 2;
            Cursor dietrichCursor = db.rawQuery("SELECT " + COL_AGENCY_ID + " FROM " + TABLE_AGENCIES
                    + " WHERE " + COL_AGENCY_NOMBRE + " LIKE '%Dietrich%' LIMIT 1", null);
            if (dietrichCursor != null) {
                if (dietrichCursor.moveToFirst()) {
                    dietrichId = dietrichCursor.getInt(0);
                }
                dietrichCursor.close();
            }

            ContentValues t2 = new ContentValues();
            t2.put(COL_APP_AGENCY_ID, dietrichId);
            t2.put(COL_APP_AGENCY_NOMBRE, "Dietrich Ford & VW");
            t2.put(COL_APP_CLIENT_USER_ID, particularId);
            t2.put(COL_APP_CLIENT_NOMBRE, "Cliente Particular");
            t2.put(COL_APP_CLIENT_TELEFONO, "11-5555-1234");
            t2.put(COL_APP_CLIENT_EMAIL, "particular@tuagencia.com");
            t2.put(COL_APP_MOTIVO, "Permuta / Cotización de usado");
            t2.put(COL_APP_FECHA, "2026-11-28");
            t2.put(COL_APP_HORA, "11:00");
            t2.put(COL_APP_COMENTARIOS, "Quiero tasar mi vehículo usado para entrega en parte de pago.");
            t2.put(COL_APP_ESTADO, "CONFIRMADO");
            t2.put(COL_APP_FECHA_CREACION, currentDate);
            db.insert(TABLE_APPOINTMENTS, null, t2);
        } catch (Exception e) {
            android.util.Log.e("DatabaseHelper", "Error en seedDemoAppointments: " + e.getMessage());
        }
    }

    private void seedDemoRoleAccounts(SQLiteDatabase db, String currentDate) {
        insertUserIfMissing(db, "Cliente Particular", "particular@tuagencia.com",
                "particular123", "11-5555-1234", User.ROLE_PARTICULAR, currentDate);

        long agencyUserId = insertUserIfMissing(db, "Toyota Kansai (Cuenta Agencia)", "agencia@tuagencia.com",
                "agencia123", "011 4674-0000", User.ROLE_AGENCIA, currentDate);
        if (agencyUserId > 0) {
            ContentValues agencyOwner = new ContentValues();
            agencyOwner.put(COL_AGENCY_USER_ID, (int) agencyUserId);
            db.update(TABLE_AGENCIES, agencyOwner, COL_AGENCY_NOMBRE + " = ?", new String[]{"Toyota Kansai"});
        }
    }

    private long insertUserIfMissing(SQLiteDatabase db, String nombre, String email,
                                     String password, String telefono, String rol, String fecha) {
        Cursor cursor = db.rawQuery("SELECT " + COL_USER_ID + " FROM " + TABLE_USERS
                + " WHERE " + COL_USER_EMAIL + " = ? LIMIT 1", new String[]{email});
        long existingId = -1;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                existingId = cursor.getLong(0);
            }
            cursor.close();
        }
        if (existingId > 0) {
            return existingId;
        }

        ContentValues userValues = new ContentValues();
        userValues.put(COL_USER_NOMBRE, nombre);
        userValues.put(COL_USER_EMAIL, email);
        userValues.put(COL_USER_PASSWORD, password);
        userValues.put(COL_USER_TELEFONO, telefono);
        userValues.put(COL_USER_ROL, rol);
        userValues.put(COL_USER_FECHA, fecha);
        return db.insert(TABLE_USERS, null, userValues);
    }

    private void insertAgencySeed(SQLiteDatabase db, int userId, String nombre, String razonSocial, String cuit,
                                  String direccion, String ciudad, String provincia,
                                  String telefono, String email, String web,
                                  double lat, double lng, String marcas, String tipo,
                                  float calificacion, String fecha) {
        ContentValues values = new ContentValues();
        values.put(COL_AGENCY_USER_ID, userId);
        values.put(COL_AGENCY_NOMBRE, nombre);
        values.put(COL_AGENCY_RAZON_SOCIAL, razonSocial);
        values.put(COL_AGENCY_CUIT, cuit);
        values.put(COL_AGENCY_DIRECCION, direccion);
        values.put(COL_AGENCY_CIUDAD, ciudad);
        values.put(COL_AGENCY_PROVINCIA, provincia);
        values.put(COL_AGENCY_TELEFONO, telefono);
        values.put(COL_AGENCY_EMAIL, email);
        values.put(COL_AGENCY_WEB, web);
        values.put(COL_AGENCY_LATITUD, lat);
        values.put(COL_AGENCY_LONGITUD, lng);
        values.put(COL_AGENCY_MARCAS, marcas);
        values.put(COL_AGENCY_TIPO, tipo);
        values.put(COL_AGENCY_CALIFICACION, calificacion);
        values.put(COL_AGENCY_FECHA, fecha);
        db.insert(TABLE_AGENCIES, null, values);
    }
}
