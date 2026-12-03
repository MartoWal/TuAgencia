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
    private static final int DATABASE_VERSION = 10;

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

    // Tabla Vehículos (Stock Comercial)
    public static final String TABLE_VEHICLES = "vehiculos";
    public static final String COL_VEH_ID = "id";
    public static final String COL_VEH_AGENCY_ID = "agency_id";
    public static final String COL_VEH_BRAND = "brand";
    public static final String COL_VEH_MODEL = "model";
    public static final String COL_VEH_VERSION = "version";
    public static final String COL_VEH_YEAR = "year";
    public static final String COL_VEH_PRICE = "price";
    public static final String COL_VEH_CURRENCY = "currency";
    public static final String COL_VEH_MILEAGE = "mileage";
    public static final String COL_VEH_CONDITION = "condition";
    public static final String COL_VEH_TRANSMISSION = "transmission";
    public static final String COL_VEH_FUEL_TYPE = "fuel_type";
    public static final String COL_VEH_COLOR = "color";
    public static final String COL_VEH_IMAGE_PATH = "image_path";
    public static final String COL_VEH_DESCRIPTION = "description";
    public static final String COL_VEH_STATUS = "status";
    public static final String COL_VEH_CREATED_AT = "created_at";
    public static final String COL_VEH_UPDATED_AT = "updated_at";

    // Tabla Calificaciones de Clientes hacia Concesionarias
    public static final String TABLE_RATINGS = "calificaciones";
    public static final String COL_RATING_ID = "id";
    public static final String COL_RATING_AGENCY_ID = "agency_id";
    public static final String COL_RATING_CLIENT_USER_ID = "client_user_id";
    public static final String COL_RATING_VALUE = "rating";
    public static final String COL_RATING_UPDATED_AT = "fecha_actualizacion";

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
                + COL_AGENCY_CALIFICACION + " REAL DEFAULT 0.0, "
                + COL_AGENCY_FECHA + " TEXT NOT NULL);";
        db.execSQL(createAgenciesTable);

        // Creación de tabla turnos y visitas programadas
        createAppointmentsTable(db);

        // Creación de tabla vehículos y stock comercial
        createVehiclesTable(db);

        // Creación de tabla calificaciones de clientes
        createRatingsTable(db);

        // Inserción de Datos Semilla Iniciales
        insertInitialSeedData(db);
    }

    @Override
    public void onOpen(SQLiteDatabase db) {
        super.onOpen(db);
        // Garantía absoluta: asegurarse de que las tablas y asociaciones existan siempre
        createAppointmentsTable(db);
        ensureAppointmentsTableColumns(db);
        createVehiclesTable(db);
        createRatingsTable(db);
        ensureAgencyDemoAccountLinked(db);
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

    public void createVehiclesTable(SQLiteDatabase db) {
        try {
            String sql = "CREATE TABLE IF NOT EXISTS " + TABLE_VEHICLES + " ("
                    + COL_VEH_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_VEH_AGENCY_ID + " INTEGER NOT NULL, "
                    + COL_VEH_BRAND + " TEXT NOT NULL, "
                    + COL_VEH_MODEL + " TEXT NOT NULL, "
                    + COL_VEH_VERSION + " TEXT, "
                    + COL_VEH_YEAR + " INTEGER NOT NULL, "
                    + COL_VEH_PRICE + " REAL NOT NULL, "
                    + COL_VEH_CURRENCY + " TEXT NOT NULL DEFAULT 'ARS', "
                    + COL_VEH_MILEAGE + " INTEGER NOT NULL DEFAULT 0, "
                    + COL_VEH_CONDITION + " TEXT NOT NULL DEFAULT 'USADO', "
                    + COL_VEH_TRANSMISSION + " TEXT NOT NULL DEFAULT 'AUTOMATICA', "
                    + COL_VEH_FUEL_TYPE + " TEXT NOT NULL DEFAULT 'NAFTA', "
                    + COL_VEH_COLOR + " TEXT, "
                    + COL_VEH_IMAGE_PATH + " TEXT, "
                    + COL_VEH_DESCRIPTION + " TEXT, "
                    + COL_VEH_STATUS + " TEXT NOT NULL DEFAULT 'DISPONIBLE', "
                    + COL_VEH_CREATED_AT + " TEXT NOT NULL, "
                    + COL_VEH_UPDATED_AT + " TEXT NOT NULL);";
            db.execSQL(sql);
        } catch (Exception e) {
            android.util.Log.e("DatabaseHelper", "Error en createVehiclesTable: " + e.getMessage());
        }
    }

    public void createRatingsTable(SQLiteDatabase db) {
        try {
            String sql = "CREATE TABLE IF NOT EXISTS " + TABLE_RATINGS + " ("
                    + COL_RATING_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_RATING_AGENCY_ID + " INTEGER NOT NULL, "
                    + COL_RATING_CLIENT_USER_ID + " INTEGER NOT NULL, "
                    + COL_RATING_VALUE + " REAL NOT NULL, "
                    + COL_RATING_UPDATED_AT + " TEXT NOT NULL, "
                    + "UNIQUE(" + COL_RATING_AGENCY_ID + ", " + COL_RATING_CLIENT_USER_ID + "));";
            db.execSQL(sql);
        } catch (Exception e) {
            android.util.Log.e("DatabaseHelper", "Error en createRatingsTable: " + e.getMessage());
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
        if (oldVersion < 7) {
            createVehiclesTable(db);
            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            seedDemoVehicles(db, currentDate);
        }
        if (oldVersion < 8) {
            createRatingsTable(db);
            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            seedDemoRatingsAndPastAppointments(db, currentDate);
        }
        if (oldVersion < 10) {
            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
            ensureStarVehiclesForAllAgencies(db, currentDate);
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

        // 5. Vehículos Demo Iniciales (Stock Comercial)
        seedDemoVehicles(db, currentDate);
        ensureStarVehiclesForAllAgencies(db, currentDate);

        // 6. Turnos Pasados Confirmados y Calificaciones Demo de Clientes
        seedDemoRatingsAndPastAppointments(db, currentDate);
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

    private void seedDemoVehicles(SQLiteDatabase db, String currentDate) {
        try {
            Cursor checkCursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_VEHICLES, null);
            if (checkCursor != null) {
                if (checkCursor.moveToFirst() && checkCursor.getInt(0) > 0) {
                    checkCursor.close();
                    return;
                }
                checkCursor.close();
            }

            int kansaiId = 1;
            Cursor agencyCursor = db.rawQuery("SELECT " + COL_AGENCY_ID + " FROM " + TABLE_AGENCIES
                    + " WHERE " + COL_AGENCY_NOMBRE + " LIKE '%Kansai%' LIMIT 1", null);
            if (agencyCursor != null) {
                if (agencyCursor.moveToFirst()) {
                    kansaiId = agencyCursor.getInt(0);
                }
                agencyCursor.close();
            }

            insertVehicleSeed(db, kansaiId, "Toyota", "Corolla Cross", "2.0 SEG CVT", 2024,
                    29800, "USD", 0, "0KM", "AUTOMATICA", "HIBRIDO", "Blanco Perlado",
                    "", "Unidad 0km entrega inmediata en salón oficial. Garantía de fábrica 5 años o 150.000 km. Tomamos usados al mejor valor.",
                    "DISPONIBLE", currentDate);

            insertVehicleSeed(db, kansaiId, "Toyota", "Hilux", "2.8 SRX 4x4 AT", 2023,
                    38500, "USD", 28000, "USADO", "AUTOMATICA", "DIESEL", "Gris Plata",
                    "", "Única mano, uso particular. Service oficial en Kansai. Tapizados de cuero, audio JBL, cámara 360 y paquete Toyota Safety Sense.",
                    "DISPONIBLE", currentDate);

            insertVehicleSeed(db, kansaiId, "Toyota", "Yaris", "1.5 XLS Pack CVT", 2022,
                    17900, "USD", 35000, "USADO", "AUTOMATICA", "NAFTA", "Rojo Metalizado",
                    "", "Excelente estado general, auxilio sin rodar. Climatizador digital, techo solar corredizo y conectividad Apple CarPlay / Android Auto.",
                    "DISPONIBLE", currentDate);

            int dietrichId = 2;
            Cursor dietrichCursor = db.rawQuery("SELECT " + COL_AGENCY_ID + " FROM " + TABLE_AGENCIES
                    + " WHERE " + COL_AGENCY_NOMBRE + " LIKE '%Dietrich%' LIMIT 1", null);
            if (dietrichCursor != null) {
                if (dietrichCursor.moveToFirst()) {
                    dietrichId = dietrichCursor.getInt(0);
                }
                dietrichCursor.close();
            }

            insertVehicleSeed(db, dietrichId, "Ford", "Ranger", "3.2 Limited 4x4 AT", 2021,
                    38500000, "ARS", 45000, "USADO", "AUTOMATICA", "DIESEL", "Azul Belice",
                    "", "Tope de gama con control de crucero adaptativo, mantenimiento de carril y barra San Antonio. Listo para transferir.",
                    "DISPONIBLE", currentDate);

            insertVehicleSeed(db, dietrichId, "Volkswagen", "Amarok", "V6 3.0 Extreme 4Motion", 2024,
                    46200, "USD", 0, "0KM", "AUTOMATICA", "DIESEL", "Negro Profundo",
                    "", "Potencia pura 258 CV con función Overboost. Llantas de 20 pulgadas, butacas ErgoComfort y tracción integral permanente.",
                    "DISPONIBLE", currentDate);

        } catch (Exception e) {
            android.util.Log.e("DatabaseHelper", "Error en seedDemoVehicles: " + e.getMessage());
        }
    }

    private void insertVehicleSeed(SQLiteDatabase db, int agencyId, String brand, String model,
                                   String version, int year, double price, String currency,
                                   int mileage, String condition, String transmission,
                                   String fuelType, String color, String imagePath,
                                   String description, String status, String currentDate) {
        ContentValues v = new ContentValues();
        v.put(COL_VEH_AGENCY_ID, agencyId);
        v.put(COL_VEH_BRAND, brand);
        v.put(COL_VEH_MODEL, model);
        v.put(COL_VEH_VERSION, version);
        v.put(COL_VEH_YEAR, year);
        v.put(COL_VEH_PRICE, price);
        v.put(COL_VEH_CURRENCY, currency);
        v.put(COL_VEH_MILEAGE, mileage);
        v.put(COL_VEH_CONDITION, condition);
        v.put(COL_VEH_TRANSMISSION, transmission);
        v.put(COL_VEH_FUEL_TYPE, fuelType);
        v.put(COL_VEH_COLOR, color);
        v.put(COL_VEH_IMAGE_PATH, imagePath);
        v.put(COL_VEH_DESCRIPTION, description);
        v.put(COL_VEH_STATUS, status);
        v.put(COL_VEH_CREATED_AT, currentDate);
        v.put(COL_VEH_UPDATED_AT, currentDate);
        db.insert(TABLE_VEHICLES, null, v);
    }

    public void ensureAgencyDemoAccountLinked(SQLiteDatabase db) {
        try {
            String currentDate = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());

            // 1. Asegurar cuenta agencia@tuagencia.com
            long agencyUserId = insertUserIfMissing(db, "Toyota Kansai (Cuenta Agencia)", "agencia@tuagencia.com",
                    "agencia123", "011 4674-0000", User.ROLE_AGENCIA, currentDate);

            // 2. Verificar si esa cuenta ya tiene una agencia asignada
            Cursor checkCursor = db.rawQuery("SELECT " + COL_AGENCY_ID + " FROM " + TABLE_AGENCIES
                    + " WHERE " + COL_AGENCY_USER_ID + " = ?", new String[]{String.valueOf(agencyUserId)});
            boolean hasAgency = false;
            int kansaiId = 1;
            if (checkCursor != null) {
                if (checkCursor.moveToFirst()) {
                    hasAgency = true;
                    kansaiId = checkCursor.getInt(0);
                }
                checkCursor.close();
            }

            // Si no tiene agencia asociada, vincularla a Toyota Kansai o a la primera agencia
            if (!hasAgency) {
                ContentValues agencyOwner = new ContentValues();
                agencyOwner.put(COL_AGENCY_USER_ID, (int) agencyUserId);
                int updated = db.update(TABLE_AGENCIES, agencyOwner, COL_AGENCY_NOMBRE + " LIKE ?", new String[]{"%Kansai%"});
                if (updated == 0) {
                    db.update(TABLE_AGENCIES, agencyOwner, COL_AGENCY_ID + " = 1", null);
                }

                Cursor cur = db.rawQuery("SELECT " + COL_AGENCY_ID + " FROM " + TABLE_AGENCIES
                        + " WHERE " + COL_AGENCY_USER_ID + " = ? LIMIT 1", new String[]{String.valueOf(agencyUserId)});
                if (cur != null) {
                    if (cur.moveToFirst()) {
                        kansaiId = cur.getInt(0);
                    }
                    cur.close();
                }
            }

            // 3. Garantizar que existan vehículos cargados en stock
            seedDemoVehicles(db, currentDate);
            ensureStarVehiclesForAllAgencies(db, currentDate);
        } catch (Exception e) {
            android.util.Log.e("DatabaseHelper", "Error en ensureAgencyDemoAccountLinked: " + e.getMessage());
        }
    }

    /**
     * Garantiza que las 5 concesionarias complementarias (Dietrich, Pesado Castro,
     * Mundo Maipú, Yacopini y Fadua) cuenten con 2 vehículos destacados con fotos
     * alojadas en Supabase Storage, sin alterar lo cargado en Toyota Kansai.
     */
    private void ensureStarVehiclesForAllAgencies(SQLiteDatabase db, String currentDate) {
        try {
            String baseUrl = SupabaseConfig.STORAGE_PUBLIC_BASE_URL;

            // 0. Toyota Kansai (3 unidades con fotos en Supabase Storage)
            int kansaiId = findAgencyIdByNameLike(db, "%Kansai%");
            if (kansaiId > 0) {
                upsertDemoVehiclePhotoOrInsert(db, kansaiId, "Toyota", "Yaris", "1.5 XLS Pack CVT", 2023,
                        19200, "USD", 29000, "USADO", "AUTOMATICA", "NAFTA", "Rojo Metalizado",
                        baseUrl + "toyota_yaris_xls.jpg",
                        "Excelente estado general, auxilio sin rodar. Climatizador digital, techo solar corredizo y conectividad Apple CarPlay / Android Auto.",
                        "DISPONIBLE", currentDate);
                upsertDemoVehiclePhotoOrInsert(db, kansaiId, "Toyota", "Hilux", "2.8 SRX 4x4 AT", 2024,
                        44500, "USD", 18000, "USADO", "AUTOMATICA", "DIESEL", "Gris Plata",
                        baseUrl + "toyota_hilux_srx.jpg",
                        "Única mano, uso particular. Service oficial en Kansai. Tapizados de cuero, audio JBL, cámara 360° y paquete Toyota Safety Sense.",
                        "DISPONIBLE", currentDate);
                upsertDemoVehiclePhotoOrInsert(db, kansaiId, "Toyota", "Corolla Cross", "2.0 SEG Hybrid CVT", 2025,
                        32900, "USD", 0, "0KM", "AUTOMATICA", "HIBRIDO", "Blanco Perlado",
                        baseUrl + "toyota_corolla_cross.jpg",
                        "Unidad 0km entrega inmediata en salón oficial Kansai. Garantía de fábrica 5 años o 150.000 km. Tomamos usados al mejor valor.",
                        "DISPONIBLE", currentDate);
            }

            // 1. Dietrich Ford & VW (Usado + Estrella 0km)
            int dietrichId = findAgencyIdByNameLike(db, "%Dietrich%");
            if (dietrichId > 0) {
                upsertDemoVehiclePhotoOrInsert(db, dietrichId, "Ford", "Ranger", "3.2 Limited 4x4 AT", 2022,
                        42500000, "ARS", 42000, "USADO", "AUTOMATICA", "DIESEL", "Azul Belice",
                        baseUrl + "ford_ranger_limited.jpg",
                        "Tope de gama con control de crucero adaptativo, mantenimiento de carril, tapizados de cuero y barra San Antonio. Listo para transferir.",
                        "DISPONIBLE", currentDate);
                upsertDemoVehiclePhotoOrInsert(db, dietrichId, "Volkswagen", "Amarok", "V6 3.0 Extreme 4Motion", 2025,
                        52900, "USD", 0, "0KM", "AUTOMATICA", "DIESEL", "Negro Profundo",
                        baseUrl + "vw_amarok_v6.jpg",
                        "Potencia pura 258 CV con función Overboost. Llantas de 20 pulgadas, butacas ErgoComfort y tracción integral permanente 4Motion.",
                        "DISPONIBLE", currentDate);
            }

            // 2. Pesado Castro Motors (Solo vehículos 0km: 2 unidades 0km Chevrolet)
            int pesadoId = findAgencyIdByNameLike(db, "%Pesado Castro%");
            if (pesadoId > 0) {
                upsertDemoVehiclePhotoOrInsert(db, pesadoId, "Chevrolet", "Onix", "RS 1.0 Turbo", 2025,
                        28900000, "ARS", 0, "0KM", "MANUAL", "NAFTA", "Rojo Carmín",
                        baseUrl + "chevrolet_onix_rs.jpg",
                        "Edición deportiva RS con motor turbo 116 CV, Wi-Fi nativo 4G, 6 airbags y paquete estético Black Bowtie. Entrega inmediata 0km.",
                        "DISPONIBLE", currentDate);
                upsertDemoVehiclePhotoOrInsert(db, pesadoId, "Chevrolet", "Tracker", "Premier 1.2 Turbo AT", 2025,
                        31500, "USD", 0, "0KM", "AUTOMATICA", "NAFTA", "Blanco Perla",
                        baseUrl + "chevrolet_tracker_premier.jpg",
                        "SUV 0km tope de gama con techo panorámico, alerta de punto ciego, estacionamiento semiautomático y pantalla MyLink con proyección inalámbrica.",
                        "DISPONIBLE", currentDate);
            }

            // 3. Mundo Maipú Automotores (Usado + Estrella 0km Audi)
            int maipuId = findAgencyIdByNameLike(db, "%Maipú%");
            if (maipuId > 0) {
                upsertDemoVehiclePhotoOrInsert(db, maipuId, "Ford", "Territory", "Titanium 1.5T AT", 2023,
                        33800, "USD", 24500, "USADO", "AUTOMATICA", "NAFTA", "Gris Plata",
                        baseUrl + "ford_territory_titanium.jpg",
                        "Usado seleccionado con garantía oficial Maipú. Techo panorámico corredizo, cámara 360°, butacas calefaccionadas y paquete Ford Co-Pilot360.",
                        "DISPONIBLE", currentDate);
                upsertDemoVehiclePhotoOrInsert(db, maipuId, "Audi", "Q5", "45 TFSI Quattro S-Line", 2025,
                        78500, "USD", 0, "0KM", "AUTOMATICA", "HIBRIDO", "Gris Daytona",
                        baseUrl + "audi_q5_sline.jpg",
                        "SUV premium Mild-Hybrid 249 CV con tracción integral Quattro, paquete deportivo S-Line, faros Matrix LED y Audi Virtual Cockpit Plus.",
                        "DISPONIBLE", currentDate);
            }

            // 4. Yacopini Motors (Usado + Estrella 0km Nissan)
            int yacopiniId = findAgencyIdByNameLike(db, "%Yacopini%");
            if (yacopiniId > 0) {
                upsertDemoVehiclePhotoOrInsert(db, yacopiniId, "Chevrolet", "Cruze", "Premier 1.4T AT", 2022,
                        24800000, "ARS", 36000, "USADO", "AUTOMATICA", "NAFTA", "Gris Satinado",
                        baseUrl + "chevrolet_cruze_premier.jpg",
                        "Sedán nacional impecable con servicios oficiales al día. Motor 1.4 Turbo 153 CV, frenado autónomo de emergencia y tapizados en cuero.",
                        "DISPONIBLE", currentDate);
                upsertDemoVehiclePhotoOrInsert(db, yacopiniId, "Nissan", "Frontier", "PRO-4X 4x4 AT", 2025,
                        49800, "USD", 0, "0KM", "AUTOMATICA", "DIESEL", "Gris Volcánico",
                        baseUrl + "nissan_frontier_pro4x.jpg",
                        "Pick-up 0km preparada para todo terreno: motor Bi-Turbo 190 CV, bloqueo de diferencial trasero, suspensión multilink y visión periférica 360°.",
                        "DISPONIBLE", currentDate);
            }

            // 5. Fadua Concesionario Oficial (Usado + Estrella 0km Jeep)
            int faduaId = findAgencyIdByNameLike(db, "%Fadua%");
            if (faduaId > 0) {
                upsertDemoVehiclePhotoOrInsert(db, faduaId, "Fiat", "Cronos", "Precision 1.3 CVT", 2023,
                        21500000, "ARS", 29000, "USADO", "AUTOMATICA", "NAFTA", "Blanco Alaska",
                        baseUrl + "fiat_cronos_precision.jpg",
                        "El sedán más elegido del país en versión tope de gama CVT. Tapizado de cuero, climatizador automático y cámara de retroceso.",
                        "DISPONIBLE", currentDate);
                upsertDemoVehiclePhotoOrInsert(db, faduaId, "Jeep", "Compass", "Limited 1.3T AT", 2025,
                        44200, "USD", 0, "0KM", "AUTOMATICA", "NAFTA", "Negro Carbono",
                        baseUrl + "jeep_compass_limited.jpg",
                        "SUV 0km con motor T270 Turbo 175 CV, tablero digital de 10.25\", sistema multimedia Uconnect, asistencias ADAS y sonido premium Beats.",
                        "DISPONIBLE", currentDate);
            }
        } catch (Exception e) {
            android.util.Log.e("DatabaseHelper", "Error en ensureStarVehiclesForAllAgencies: " + e.getMessage());
        }
    }

    private void upsertDemoVehiclePhotoOrInsert(SQLiteDatabase db, int agencyId, String brand, String model,
                                                String version, int year, double price, String currency,
                                                int mileage, String condition, String transmission,
                                                String fuelType, String color, String imagePath,
                                                String description, String status, String currentDate) {
        Cursor c = db.rawQuery("SELECT " + COL_VEH_ID + ", " + COL_VEH_IMAGE_PATH + " FROM " + TABLE_VEHICLES
                        + " WHERE " + COL_VEH_AGENCY_ID + " = ? AND " + COL_VEH_BRAND + " = ? AND " + COL_VEH_MODEL + " = ? LIMIT 1",
                new String[]{String.valueOf(agencyId), brand, model});
        boolean exists = false;
        int existingId = -1;
        String existingImg = "";
        if (c != null) {
            if (c.moveToFirst()) {
                exists = true;
                existingId = c.getInt(0);
                existingImg = c.getString(1);
            }
            c.close();
        }
        if (exists) {
            if (existingImg == null || existingImg.trim().isEmpty()) {
                ContentValues cv = new ContentValues();
                cv.put(COL_VEH_IMAGE_PATH, imagePath);
                cv.put(COL_VEH_UPDATED_AT, currentDate);
                db.update(TABLE_VEHICLES, cv, COL_VEH_ID + " = ?", new String[]{String.valueOf(existingId)});
            }
            return;
        }
        insertVehicleSeed(db, agencyId, brand, model, version, year, price, currency,
                mileage, condition, transmission, fuelType, color, imagePath, description, status, currentDate);
    }

    /**
     * Inserta turnos pasados confirmados y calificaciones de clientes demo
     * para las concesionarias precargadas y sincroniza sus promedios.
     */
    private void seedDemoRatingsAndPastAppointments(SQLiteDatabase db, String currentDate) {
        try {
            createRatingsTable(db);
            createAppointmentsTable(db);

            Cursor checkCursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_RATINGS, null);
            boolean alreadySeeded = false;
            if (checkCursor != null) {
                if (checkCursor.moveToFirst() && checkCursor.getInt(0) > 0) {
                    alreadySeeded = true;
                }
                checkCursor.close();
            }
            if (alreadySeeded) {
                return;
            }

            long particularId = insertUserIfMissing(db, "Cliente Particular", "particular@tuagencia.com",
                    "particular123", "11-5555-1234", User.ROLE_PARTICULAR, currentDate);
            long mariaId = insertUserIfMissing(db, "María Gómez", "maria.cliente@tuagencia.com",
                    "cliente123", "11-4444-2201", User.ROLE_PARTICULAR, currentDate);
            long lucasId = insertUserIfMissing(db, "Lucas Fernández", "lucas.cliente@tuagencia.com",
                    "cliente123", "11-4444-2202", User.ROLE_PARTICULAR, currentDate);

            // Turno pasado confirmado para el usuario particular demo en Toyota Kansai
            // (sin calificar aún para que pueda probar la funcionalidad inmediatamente)
            int kansaiId = findAgencyIdByNameLike(db, "%Kansai%");
            if (kansaiId > 0 && particularId > 0) {
                insertPastConfirmedAppointmentIfMissing(db, kansaiId, "Toyota Kansai", (int) particularId,
                        "Cliente Particular", "11-5555-1234", "particular@tuagencia.com",
                        "Test drive y asesoramiento 0km", "2026-11-15", "10:30",
                        "Visita realizada en salón oficial.", currentDate);
            }

            // Calificaciones demo emitidas por clientes con turnos pasados confirmados
            seedAgencyDemoRatings(db, "%Kansai%", "Toyota Kansai", (int) mariaId, "María Gómez", "maria.cliente@tuagencia.com",
                    (int) lucasId, "Lucas Fernández", "lucas.cliente@tuagencia.com", 5.0f, 5.0f, currentDate);
            seedAgencyDemoRatings(db, "%Dietrich%", "Dietrich Ford & VW", (int) mariaId, "María Gómez", "maria.cliente@tuagencia.com",
                    (int) lucasId, "Lucas Fernández", "lucas.cliente@tuagencia.com", 5.0f, 4.0f, currentDate);
            seedAgencyDemoRatings(db, "%Pesado Castro%", "Pesado Castro Motors", (int) mariaId, "María Gómez", "maria.cliente@tuagencia.com",
                    (int) lucasId, "Lucas Fernández", "lucas.cliente@tuagencia.com", 5.0f, 4.0f, currentDate);
            seedAgencyDemoRatings(db, "%Maipú%", "Mundo Maipú Automotores", (int) mariaId, "María Gómez", "maria.cliente@tuagencia.com",
                    (int) lucasId, "Lucas Fernández", "lucas.cliente@tuagencia.com", 5.0f, 5.0f, currentDate);
            seedAgencyDemoRatings(db, "%Yacopini%", "Yacopini Motors", (int) mariaId, "María Gómez", "maria.cliente@tuagencia.com",
                    (int) lucasId, "Lucas Fernández", "lucas.cliente@tuagencia.com", 4.0f, 5.0f, currentDate);
            seedAgencyDemoRatings(db, "%Fadua%", "Fadua Concesionario Oficial", (int) mariaId, "María Gómez", "maria.cliente@tuagencia.com",
                    (int) lucasId, "Lucas Fernández", "lucas.cliente@tuagencia.com", 4.0f, 4.0f, currentDate);
        } catch (Exception e) {
            android.util.Log.e("DatabaseHelper", "Error en seedDemoRatingsAndPastAppointments: " + e.getMessage());
        }
    }

    private int findAgencyIdByNameLike(SQLiteDatabase db, String pattern) {
        int id = -1;
        Cursor cursor = db.rawQuery("SELECT " + COL_AGENCY_ID + " FROM " + TABLE_AGENCIES
                + " WHERE " + COL_AGENCY_NOMBRE + " LIKE ? LIMIT 1", new String[]{pattern});
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                id = cursor.getInt(0);
            }
            cursor.close();
        }
        return id;
    }

    private void insertPastConfirmedAppointmentIfMissing(SQLiteDatabase db, int agencyId, String agencyName,
                                                         int clientUserId, String clientName, String clientPhone,
                                                         String clientEmail, String motivo, String fecha,
                                                         String hora, String comentarios, String currentDate) {
        Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_APPOINTMENTS
                + " WHERE " + COL_APP_AGENCY_ID + " = ? AND " + COL_APP_CLIENT_USER_ID + " = ? AND "
                + COL_APP_FECHA + " = ? AND " + COL_APP_ESTADO + " = 'CONFIRMADO'",
                new String[]{String.valueOf(agencyId), String.valueOf(clientUserId), fecha});
        boolean exists = false;
        if (c != null) {
            if (c.moveToFirst() && c.getInt(0) > 0) {
                exists = true;
            }
            c.close();
        }
        if (exists) return;

        ContentValues app = new ContentValues();
        app.put(COL_APP_AGENCY_ID, agencyId);
        app.put(COL_APP_AGENCY_NOMBRE, agencyName);
        app.put(COL_APP_CLIENT_USER_ID, clientUserId);
        app.put(COL_APP_CLIENT_NOMBRE, clientName);
        app.put(COL_APP_CLIENT_TELEFONO, clientPhone);
        app.put(COL_APP_CLIENT_EMAIL, clientEmail);
        app.put(COL_APP_MOTIVO, motivo);
        app.put(COL_APP_FECHA, fecha);
        app.put(COL_APP_HORA, hora);
        app.put(COL_APP_COMENTARIOS, comentarios);
        app.put(COL_APP_ESTADO, "CONFIRMADO");
        app.put(COL_APP_FECHA_CREACION, currentDate);
        db.insert(TABLE_APPOINTMENTS, null, app);
    }

    private void seedAgencyDemoRatings(SQLiteDatabase db, String namePattern, String agencyName,
                                       int client1Id, String client1Name, String client1Email,
                                       int client2Id, String client2Name, String client2Email,
                                       float rating1, float rating2, String currentDate) {
        int agencyId = findAgencyIdByNameLike(db, namePattern);
        if (agencyId <= 0) return;

        if (client1Id > 0) {
            insertPastConfirmedAppointmentIfMissing(db, agencyId, agencyName, client1Id, client1Name,
                    "11-4444-2201", client1Email, "Visita comercial", "2026-10-12", "11:00",
                    "Atención en concesionaria.", currentDate);
            insertRatingSeed(db, agencyId, client1Id, rating1, currentDate);
        }
        if (client2Id > 0) {
            insertPastConfirmedAppointmentIfMissing(db, agencyId, agencyName, client2Id, client2Name,
                    "11-4444-2202", client2Email, "Consulta de financiación", "2026-10-20", "16:00",
                    "Asesoramiento recibido.", currentDate);
            insertRatingSeed(db, agencyId, client2Id, rating2, currentDate);
        }

        // Recalcular promedio en tabla concesionarias
        Cursor avgCursor = db.rawQuery("SELECT AVG(" + COL_RATING_VALUE + ") FROM " + TABLE_RATINGS
                + " WHERE " + COL_RATING_AGENCY_ID + " = ?", new String[]{String.valueOf(agencyId)});
        if (avgCursor != null) {
            if (avgCursor.moveToFirst() && !avgCursor.isNull(0)) {
                float rounded = Math.round(avgCursor.getFloat(0) * 10.0f) / 10.0f;
                ContentValues cv = new ContentValues();
                cv.put(COL_AGENCY_CALIFICACION, rounded);
                db.update(TABLE_AGENCIES, cv, COL_AGENCY_ID + " = ?", new String[]{String.valueOf(agencyId)});
            }
            avgCursor.close();
        }
    }

    private void insertRatingSeed(SQLiteDatabase db, int agencyId, int clientUserId, float rating, String currentDate) {
        ContentValues rv = new ContentValues();
        rv.put(COL_RATING_AGENCY_ID, agencyId);
        rv.put(COL_RATING_CLIENT_USER_ID, clientUserId);
        rv.put(COL_RATING_VALUE, rating);
        rv.put(COL_RATING_UPDATED_AT, currentDate);
        db.insertWithOnConflict(TABLE_RATINGS, null, rv, SQLiteDatabase.CONFLICT_IGNORE);
    }
}
