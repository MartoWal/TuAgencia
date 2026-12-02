package com.davinci.tuagencia.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.davinci.tuagencia.model.Appointment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Data Access Object (DAO) para la gestión de Turnos y Visitas Programadas (Clase 09).
 * Centraliza las consultas, inserciones, modificaciones de estado y bajas en SQLite.
 * Incluye protección contra excepciones, joins con datos de concesionaria y gestión de motivos de cancelación.
 */
public class AppointmentDAO {

    private static final String TAG = "AppointmentDAO";
    private final DatabaseHelper dbHelper;

    public AppointmentDAO(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Inserta un nuevo turno en la base de datos de manera segura.
     * @return El ID generado o -1 en caso de error.
     */
    public long insert(Appointment appointment) {
        if (appointment == null) return -1;
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            dbHelper.createAppointmentsTable(db);
            dbHelper.ensureAppointmentsTableColumns(db);

            ContentValues values = new ContentValues();
            values.put(DatabaseHelper.COL_APP_AGENCY_ID, appointment.getAgencyId() > 0 ? appointment.getAgencyId() : 1);
            values.put(DatabaseHelper.COL_APP_AGENCY_NOMBRE,
                    (appointment.getAgencyNombre() != null && !appointment.getAgencyNombre().isEmpty())
                            ? appointment.getAgencyNombre() : "Concesionaria");
            values.put(DatabaseHelper.COL_APP_CLIENT_USER_ID,
                    appointment.getClientUserId() > 0 ? appointment.getClientUserId() : 1);
            values.put(DatabaseHelper.COL_APP_CLIENT_NOMBRE,
                    (appointment.getClientNombre() != null && !appointment.getClientNombre().isEmpty())
                            ? appointment.getClientNombre() : "Cliente");
            values.put(DatabaseHelper.COL_APP_CLIENT_TELEFONO,
                    appointment.getClientTelefono() != null ? appointment.getClientTelefono() : "");
            values.put(DatabaseHelper.COL_APP_CLIENT_EMAIL,
                    appointment.getClientEmail() != null ? appointment.getClientEmail() : "");
            values.put(DatabaseHelper.COL_APP_MOTIVO,
                    (appointment.getMotivo() != null && !appointment.getMotivo().isEmpty())
                            ? appointment.getMotivo() : "Visita comercial");
            values.put(DatabaseHelper.COL_APP_FECHA,
                    appointment.getFecha() != null ? appointment.getFecha() : "");
            values.put(DatabaseHelper.COL_APP_HORA,
                    appointment.getHora() != null ? appointment.getHora() : "");
            values.put(DatabaseHelper.COL_APP_COMENTARIOS,
                    appointment.getComentarios() != null ? appointment.getComentarios() : "");
            values.put(DatabaseHelper.COL_APP_ESTADO,
                    (appointment.getEstado() != null && !appointment.getEstado().isEmpty())
                            ? appointment.getEstado() : Appointment.STATUS_PENDIENTE);
            values.put(DatabaseHelper.COL_APP_MOTIVO_CANCELACION,
                    appointment.getMotivoCancelacion() != null ? appointment.getMotivoCancelacion() : "");
            values.put(DatabaseHelper.COL_APP_FECHA_CREACION,
                    appointment.getFechaCreacion() != null ? appointment.getFechaCreacion() : "");

            return db.insert(DatabaseHelper.TABLE_APPOINTMENTS, null, values);
        } catch (Exception e) {
            Log.e(TAG, "Error al insertar turno", e);
            return -1;
        }
    }

    /**
     * Obtiene un turno por su ID primario con datos completos de la concesionaria.
     */
    public Appointment getById(int id) {
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createAppointmentsTable(db);
            dbHelper.ensureAppointmentsTableColumns(db);

            String query = "SELECT t.*, "
                    + "c." + DatabaseHelper.COL_AGENCY_DIRECCION + " AS agency_direccion, "
                    + "c." + DatabaseHelper.COL_AGENCY_CIUDAD + " AS agency_ciudad, "
                    + "c." + DatabaseHelper.COL_AGENCY_PROVINCIA + " AS agency_provincia, "
                    + "c." + DatabaseHelper.COL_AGENCY_TELEFONO + " AS agency_telefono, "
                    + "c." + DatabaseHelper.COL_AGENCY_LATITUD + " AS agency_latitud, "
                    + "c." + DatabaseHelper.COL_AGENCY_LONGITUD + " AS agency_longitud "
                    + "FROM " + DatabaseHelper.TABLE_APPOINTMENTS + " t "
                    + "LEFT JOIN " + DatabaseHelper.TABLE_AGENCIES + " c ON t." + DatabaseHelper.COL_APP_AGENCY_ID + " = c." + DatabaseHelper.COL_AGENCY_ID + " "
                    + "WHERE t." + DatabaseHelper.COL_APP_ID + " = ? LIMIT 1";

            Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(id)});
            Appointment app = null;
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    app = cursorToAppointment(cursor);
                }
                cursor.close();
            }
            return app;
        } catch (Exception e) {
            Log.e(TAG, "Error getById: " + id, e);
            return null;
        }
    }

    /**
     * Lista todos los turnos registrados (Acceso Administrador).
     */
    public List<Appointment> getAll() {
        List<Appointment> list = new ArrayList<>();
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createAppointmentsTable(db);
            dbHelper.ensureAppointmentsTableColumns(db);

            String query = "SELECT t.*, "
                    + "c." + DatabaseHelper.COL_AGENCY_DIRECCION + " AS agency_direccion, "
                    + "c." + DatabaseHelper.COL_AGENCY_CIUDAD + " AS agency_ciudad, "
                    + "c." + DatabaseHelper.COL_AGENCY_PROVINCIA + " AS agency_provincia, "
                    + "c." + DatabaseHelper.COL_AGENCY_TELEFONO + " AS agency_telefono, "
                    + "c." + DatabaseHelper.COL_AGENCY_LATITUD + " AS agency_latitud, "
                    + "c." + DatabaseHelper.COL_AGENCY_LONGITUD + " AS agency_longitud "
                    + "FROM " + DatabaseHelper.TABLE_APPOINTMENTS + " t "
                    + "LEFT JOIN " + DatabaseHelper.TABLE_AGENCIES + " c ON t." + DatabaseHelper.COL_APP_AGENCY_ID + " = c." + DatabaseHelper.COL_AGENCY_ID + " "
                    + "ORDER BY t." + DatabaseHelper.COL_APP_FECHA + " DESC, t." + DatabaseHelper.COL_APP_HORA + " DESC";

            Cursor cursor = db.rawQuery(query, null);
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Appointment app = cursorToAppointment(cursor);
                    if (app != null) list.add(app);
                }
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getAll turnos", e);
        }
        return list;
    }

    /**
     * Obtiene los turnos correspondientes a una concesionaria por su ID de agencia.
     */
    public List<Appointment> getByAgencyId(int agencyId) {
        List<Appointment> list = new ArrayList<>();
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createAppointmentsTable(db);
            dbHelper.ensureAppointmentsTableColumns(db);

            String query = "SELECT t.*, "
                    + "c." + DatabaseHelper.COL_AGENCY_DIRECCION + " AS agency_direccion, "
                    + "c." + DatabaseHelper.COL_AGENCY_CIUDAD + " AS agency_ciudad, "
                    + "c." + DatabaseHelper.COL_AGENCY_PROVINCIA + " AS agency_provincia, "
                    + "c." + DatabaseHelper.COL_AGENCY_TELEFONO + " AS agency_telefono, "
                    + "c." + DatabaseHelper.COL_AGENCY_LATITUD + " AS agency_latitud, "
                    + "c." + DatabaseHelper.COL_AGENCY_LONGITUD + " AS agency_longitud "
                    + "FROM " + DatabaseHelper.TABLE_APPOINTMENTS + " t "
                    + "LEFT JOIN " + DatabaseHelper.TABLE_AGENCIES + " c ON t." + DatabaseHelper.COL_APP_AGENCY_ID + " = c." + DatabaseHelper.COL_AGENCY_ID + " "
                    + "WHERE t." + DatabaseHelper.COL_APP_AGENCY_ID + " = ? "
                    + "ORDER BY t." + DatabaseHelper.COL_APP_FECHA + " ASC, t." + DatabaseHelper.COL_APP_HORA + " ASC";

            Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(agencyId)});
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Appointment app = cursorToAppointment(cursor);
                    if (app != null) list.add(app);
                }
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getByAgencyId: " + agencyId, e);
        }
        return list;
    }

    /**
     * Obtiene los turnos para el usuario dueño de la agencia, cruzando con la tabla concesionarias.
     */
    public List<Appointment> getByAgencyUserId(int agencyUserId) {
        List<Appointment> list = new ArrayList<>();
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createAppointmentsTable(db);
            dbHelper.ensureAppointmentsTableColumns(db);

            String query = "SELECT t.*, "
                    + "c." + DatabaseHelper.COL_AGENCY_DIRECCION + " AS agency_direccion, "
                    + "c." + DatabaseHelper.COL_AGENCY_CIUDAD + " AS agency_ciudad, "
                    + "c." + DatabaseHelper.COL_AGENCY_PROVINCIA + " AS agency_provincia, "
                    + "c." + DatabaseHelper.COL_AGENCY_TELEFONO + " AS agency_telefono, "
                    + "c." + DatabaseHelper.COL_AGENCY_LATITUD + " AS agency_latitud, "
                    + "c." + DatabaseHelper.COL_AGENCY_LONGITUD + " AS agency_longitud "
                    + "FROM " + DatabaseHelper.TABLE_APPOINTMENTS + " t "
                    + "INNER JOIN " + DatabaseHelper.TABLE_AGENCIES + " c ON t." + DatabaseHelper.COL_APP_AGENCY_ID + " = c." + DatabaseHelper.COL_AGENCY_ID + " "
                    + "WHERE c." + DatabaseHelper.COL_AGENCY_USER_ID + " = ? "
                    + "ORDER BY t." + DatabaseHelper.COL_APP_FECHA + " ASC, t." + DatabaseHelper.COL_APP_HORA + " ASC";

            Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(agencyUserId)});
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Appointment app = cursorToAppointment(cursor);
                    if (app != null) list.add(app);
                }
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getByAgencyUserId: " + agencyUserId, e);
        }
        return list;
    }

    /**
     * Obtiene los turnos agendados por un cliente particular, con datos completos de la concesionaria.
     */
    public List<Appointment> getByClientUserId(int clientUserId) {
        List<Appointment> list = new ArrayList<>();
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createAppointmentsTable(db);
            dbHelper.ensureAppointmentsTableColumns(db);

            String query = "SELECT t.*, "
                    + "c." + DatabaseHelper.COL_AGENCY_DIRECCION + " AS agency_direccion, "
                    + "c." + DatabaseHelper.COL_AGENCY_CIUDAD + " AS agency_ciudad, "
                    + "c." + DatabaseHelper.COL_AGENCY_PROVINCIA + " AS agency_provincia, "
                    + "c." + DatabaseHelper.COL_AGENCY_TELEFONO + " AS agency_telefono, "
                    + "c." + DatabaseHelper.COL_AGENCY_LATITUD + " AS agency_latitud, "
                    + "c." + DatabaseHelper.COL_AGENCY_LONGITUD + " AS agency_longitud "
                    + "FROM " + DatabaseHelper.TABLE_APPOINTMENTS + " t "
                    + "LEFT JOIN " + DatabaseHelper.TABLE_AGENCIES + " c ON t." + DatabaseHelper.COL_APP_AGENCY_ID + " = c." + DatabaseHelper.COL_AGENCY_ID + " "
                    + "WHERE t." + DatabaseHelper.COL_APP_CLIENT_USER_ID + " = ? "
                    + "ORDER BY t." + DatabaseHelper.COL_APP_FECHA + " ASC, t." + DatabaseHelper.COL_APP_HORA + " ASC";

            Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(clientUserId)});
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Appointment app = cursorToAppointment(cursor);
                    if (app != null) list.add(app);
                }
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getByClientUserId: " + clientUserId, e);
        }
        return list;
    }

    /**
     * Cuenta la cantidad de turnos con estado 'PENDIENTE' para una agencia.
     */
    public int getPendingCountByAgencyUserId(int agencyUserId) {
        int count = 0;
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createAppointmentsTable(db);

            String query = "SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_APPOINTMENTS + " t "
                    + "INNER JOIN " + DatabaseHelper.TABLE_AGENCIES + " c ON t." + DatabaseHelper.COL_APP_AGENCY_ID
                    + " = c." + DatabaseHelper.COL_AGENCY_ID + " "
                    + "WHERE c." + DatabaseHelper.COL_AGENCY_USER_ID + " = ? AND t."
                    + DatabaseHelper.COL_APP_ESTADO + " = '" + Appointment.STATUS_PENDIENTE + "'";

            Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(agencyUserId)});
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    count = cursor.getInt(0);
                }
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getPendingCountByAgencyUserId: " + agencyUserId, e);
        }
        return count;
    }

    /**
     * Cuenta la cantidad total de turnos para una agencia por su ID de agencia.
     */
    public int getTotalCountByAgencyId(int agencyId) {
        int count = 0;
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createAppointmentsTable(db);

            Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_APPOINTMENTS
                    + " WHERE " + DatabaseHelper.COL_APP_AGENCY_ID + " = ?", new String[]{String.valueOf(agencyId)});
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    count = cursor.getInt(0);
                }
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getTotalCountByAgencyId: " + agencyId, e);
        }
        return count;
    }

    /**
     * Cuenta los turnos pendientes para una agencia por su ID de agencia.
     */
    public int getPendingCountByAgencyId(int agencyId) {
        int count = 0;
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createAppointmentsTable(db);

            Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_APPOINTMENTS
                    + " WHERE " + DatabaseHelper.COL_APP_AGENCY_ID + " = ? AND "
                    + DatabaseHelper.COL_APP_ESTADO + " = '" + Appointment.STATUS_PENDIENTE + "'",
                    new String[]{String.valueOf(agencyId)});
            if (cursor != null) {
                if (cursor.moveToFirst()) {
                    count = cursor.getInt(0);
                }
                cursor.close();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error getPendingCountByAgencyId: " + agencyId, e);
        }
        return count;
    }

    /**
     * Actualiza el estado de un turno (ej: CONFIRMADO).
     */
    public int updateEstado(int appointmentId, String nuevoEstado) {
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            dbHelper.createAppointmentsTable(db);

            ContentValues values = new ContentValues();
            values.put(DatabaseHelper.COL_APP_ESTADO, nuevoEstado);
            return db.update(
                    DatabaseHelper.TABLE_APPOINTMENTS,
                    values,
                    DatabaseHelper.COL_APP_ID + " = ?",
                    new String[]{String.valueOf(appointmentId)}
            );
        } catch (Exception e) {
            Log.e(TAG, "Error updateEstado: " + appointmentId, e);
            return 0;
        }
    }

    /**
     * Cancela un turno registrando el motivo de la cancelación.
     */
    public int updateCancelacion(int appointmentId, String motivoCancelacion) {
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            dbHelper.createAppointmentsTable(db);
            dbHelper.ensureAppointmentsTableColumns(db);

            ContentValues values = new ContentValues();
            values.put(DatabaseHelper.COL_APP_ESTADO, Appointment.STATUS_CANCELADO);
            values.put(DatabaseHelper.COL_APP_MOTIVO_CANCELACION,
                    (motivoCancelacion != null && !motivoCancelacion.trim().isEmpty())
                            ? motivoCancelacion.trim() : "Cancelado por el usuario");
            return db.update(
                    DatabaseHelper.TABLE_APPOINTMENTS,
                    values,
                    DatabaseHelper.COL_APP_ID + " = ?",
                    new String[]{String.valueOf(appointmentId)}
            );
        } catch (Exception e) {
            Log.e(TAG, "Error updateCancelacion: " + appointmentId, e);
            return 0;
        }
    }

    /**
     * Elimina un turno de la base de datos.
     */
    public int delete(int appointmentId) {
        try {
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            dbHelper.createAppointmentsTable(db);

            return db.delete(
                    DatabaseHelper.TABLE_APPOINTMENTS,
                    DatabaseHelper.COL_APP_ID + " = ?",
                    new String[]{String.valueOf(appointmentId)}
            );
        } catch (Exception e) {
            Log.e(TAG, "Error delete appointment: " + appointmentId, e);
            return 0;
        }
    }

    /**
     * Verifica si un turno tiene estado CONFIRMADO y su fecha y hora exactas ya pasaron.
     */
    public static boolean isPastConfirmedAppointment(Appointment app) {
        if (app == null) return false;
        if (!Appointment.STATUS_CONFIRMADO.equalsIgnoreCase(app.getEstado())) {
            return false;
        }
        String fecha = app.getFecha() != null ? app.getFecha().trim() : "";
        if (fecha.isEmpty()) return false;

        String hora = app.getHora() != null ? app.getHora().trim() : "";
        if (hora.isEmpty()) {
            hora = "00:00";
        }

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            sdf.setLenient(false);
            Date appointmentDateTime = sdf.parse(fecha + " " + hora);
            return appointmentDateTime != null && appointmentDateTime.before(new Date());
        } catch (Exception e) {
            Log.e(TAG, "Error parseando fecha/hora de turno: " + fecha + " " + hora, e);
            return false;
        }
    }

    /**
     * Verifica si el cliente tuvo al menos un turno CONFIRMADO con fecha y hora pasadas
     * en la concesionaria indicada.
     */
    public boolean hasPastConfirmedAppointment(int clientUserId, int agencyId) {
        if (clientUserId <= 0 || agencyId <= 0) return false;
        try {
            SQLiteDatabase db = dbHelper.getReadableDatabase();
            dbHelper.createAppointmentsTable(db);

            String query = "SELECT " + DatabaseHelper.COL_APP_FECHA + ", "
                    + DatabaseHelper.COL_APP_HORA + ", "
                    + DatabaseHelper.COL_APP_ESTADO
                    + " FROM " + DatabaseHelper.TABLE_APPOINTMENTS
                    + " WHERE " + DatabaseHelper.COL_APP_CLIENT_USER_ID + " = ? AND "
                    + DatabaseHelper.COL_APP_AGENCY_ID + " = ? AND "
                    + DatabaseHelper.COL_APP_ESTADO + " = ?";

            Cursor cursor = db.rawQuery(query, new String[]{
                    String.valueOf(clientUserId),
                    String.valueOf(agencyId),
                    Appointment.STATUS_CONFIRMADO
            });

            boolean eligible = false;
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    Appointment tmp = new Appointment();
                    tmp.setFecha(cursor.getString(0));
                    tmp.setHora(cursor.getString(1));
                    tmp.setEstado(cursor.getString(2));
                    if (isPastConfirmedAppointment(tmp)) {
                        eligible = true;
                        break;
                    }
                }
                cursor.close();
            }
            return eligible;
        } catch (Exception e) {
            Log.e(TAG, "Error en hasPastConfirmedAppointment", e);
            return false;
        }
    }

    private Appointment cursorToAppointment(Cursor cursor) {
        try {
            int idIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_ID);
            int agencyIdIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_AGENCY_ID);
            int agencyNameIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_AGENCY_NOMBRE);
            int clientUserIdIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_CLIENT_USER_ID);
            int clientNameIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_CLIENT_NOMBRE);
            int clientPhoneIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_CLIENT_TELEFONO);
            int clientEmailIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_CLIENT_EMAIL);
            int reasonIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_MOTIVO);
            int dateIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_FECHA);
            int timeIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_HORA);
            int notesIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_COMENTARIOS);
            int statusIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_ESTADO);
            int motivoCancIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_MOTIVO_CANCELACION);
            int createdIdx = cursor.getColumnIndex(DatabaseHelper.COL_APP_FECHA_CREACION);

            Appointment app = new Appointment(
                    idIdx != -1 ? cursor.getInt(idIdx) : 0,
                    agencyIdIdx != -1 ? cursor.getInt(agencyIdIdx) : 0,
                    agencyNameIdx != -1 ? cursor.getString(agencyNameIdx) : "Concesionaria",
                    clientUserIdIdx != -1 ? cursor.getInt(clientUserIdIdx) : 0,
                    clientNameIdx != -1 ? cursor.getString(clientNameIdx) : "Cliente",
                    clientPhoneIdx != -1 ? cursor.getString(clientPhoneIdx) : "",
                    clientEmailIdx != -1 ? cursor.getString(clientEmailIdx) : "",
                    reasonIdx != -1 ? cursor.getString(reasonIdx) : "Visita",
                    dateIdx != -1 ? cursor.getString(dateIdx) : "",
                    timeIdx != -1 ? cursor.getString(timeIdx) : "",
                    notesIdx != -1 ? cursor.getString(notesIdx) : "",
                    statusIdx != -1 ? cursor.getString(statusIdx) : Appointment.STATUS_PENDIENTE,
                    createdIdx != -1 ? cursor.getString(createdIdx) : ""
            );

            if (motivoCancIdx != -1) {
                app.setMotivoCancelacion(cursor.getString(motivoCancIdx));
            }

            // Datos adicionales de la agencia traídos mediante JOIN
            int dirIdx = cursor.getColumnIndex("agency_direccion");
            int cityIdx = cursor.getColumnIndex("agency_ciudad");
            int provIdx = cursor.getColumnIndex("agency_provincia");
            int telIdx = cursor.getColumnIndex("agency_telefono");
            int latIdx = cursor.getColumnIndex("agency_latitud");
            int lngIdx = cursor.getColumnIndex("agency_longitud");

            if (dirIdx != -1 && !cursor.isNull(dirIdx)) {
                String dir = cursor.getString(dirIdx);
                String city = (cityIdx != -1 && !cursor.isNull(cityIdx)) ? cursor.getString(cityIdx) : "";
                String prov = (provIdx != -1 && !cursor.isNull(provIdx)) ? cursor.getString(provIdx) : "";
                String fullAddress = dir;
                if (!city.isEmpty()) fullAddress += ", " + city;
                if (!prov.isEmpty()) fullAddress += " (" + prov + ")";
                app.setAgencyDireccion(fullAddress);
            }

            if (telIdx != -1 && !cursor.isNull(telIdx)) {
                app.setAgencyTelefono(cursor.getString(telIdx));
            }
            if (latIdx != -1 && !cursor.isNull(latIdx)) {
                app.setAgencyLatitud(cursor.getDouble(latIdx));
            }
            if (lngIdx != -1 && !cursor.isNull(lngIdx)) {
                app.setAgencyLongitud(cursor.getDouble(lngIdx));
            }

            return app;
        } catch (Exception e) {
            Log.e(TAG, "Error parseando cursor a Appointment", e);
            return null;
        }
    }
}
