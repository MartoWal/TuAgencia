package com.davinci.tuagencia.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.davinci.tuagencia.model.Agency;

import java.util.ArrayList;
import java.util.List;

/**
 * Objeto de Acceso a Datos (DAO) para la entidad Concesionaria (Clase 09 y 12).
 * Gestiona el CRUD temático principal y las consultas con filtros avanzados.
 */
public class AgencyDAO {

    private final Context context;
    private final DatabaseHelper dbHelper;

    public AgencyDAO(Context context) {
        this.context = context.getApplicationContext();
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Inserta una nueva concesionaria en la base de datos (CREATE).
     */
    public long insert(Agency agency) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_AGENCY_USER_ID, agency.getUserId());
        values.put(DatabaseHelper.COL_AGENCY_NOMBRE, agency.getNombre());
        values.put(DatabaseHelper.COL_AGENCY_RAZON_SOCIAL, agency.getRazonSocial());
        values.put(DatabaseHelper.COL_AGENCY_CUIT, agency.getCuit());
        values.put(DatabaseHelper.COL_AGENCY_DIRECCION, agency.getDireccion());
        values.put(DatabaseHelper.COL_AGENCY_CIUDAD, agency.getCiudad());
        values.put(DatabaseHelper.COL_AGENCY_PROVINCIA, agency.getProvincia());
        values.put(DatabaseHelper.COL_AGENCY_TELEFONO, agency.getTelefono());
        values.put(DatabaseHelper.COL_AGENCY_EMAIL, agency.getEmail());
        values.put(DatabaseHelper.COL_AGENCY_WEB, agency.getWeb());
        values.put(DatabaseHelper.COL_AGENCY_LATITUD, agency.getLatitud());
        values.put(DatabaseHelper.COL_AGENCY_LONGITUD, agency.getLongitud());
        values.put(DatabaseHelper.COL_AGENCY_MARCAS, agency.getMarcas());
        values.put(DatabaseHelper.COL_AGENCY_TIPO, agency.getTipoVehiculos());
        values.put(DatabaseHelper.COL_AGENCY_CALIFICACION, agency.getCalificacion());
        values.put(DatabaseHelper.COL_AGENCY_FECHA, agency.getFechaCreacion());

        return db.insert(DatabaseHelper.TABLE_AGENCIES, null, values);
    }

    /**
     * Actualiza los datos de una concesionaria existente (UPDATE).
     */
    public int update(Agency agency) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(DatabaseHelper.COL_AGENCY_USER_ID, agency.getUserId());
        values.put(DatabaseHelper.COL_AGENCY_NOMBRE, agency.getNombre());
        values.put(DatabaseHelper.COL_AGENCY_RAZON_SOCIAL, agency.getRazonSocial());
        values.put(DatabaseHelper.COL_AGENCY_CUIT, agency.getCuit());
        values.put(DatabaseHelper.COL_AGENCY_DIRECCION, agency.getDireccion());
        values.put(DatabaseHelper.COL_AGENCY_CIUDAD, agency.getCiudad());
        values.put(DatabaseHelper.COL_AGENCY_PROVINCIA, agency.getProvincia());
        values.put(DatabaseHelper.COL_AGENCY_TELEFONO, agency.getTelefono());
        values.put(DatabaseHelper.COL_AGENCY_EMAIL, agency.getEmail());
        values.put(DatabaseHelper.COL_AGENCY_WEB, agency.getWeb());
        values.put(DatabaseHelper.COL_AGENCY_LATITUD, agency.getLatitud());
        values.put(DatabaseHelper.COL_AGENCY_LONGITUD, agency.getLongitud());
        values.put(DatabaseHelper.COL_AGENCY_MARCAS, agency.getMarcas());
        values.put(DatabaseHelper.COL_AGENCY_TIPO, agency.getTipoVehiculos());
        values.put(DatabaseHelper.COL_AGENCY_CALIFICACION, agency.getCalificacion());

        return db.update(DatabaseHelper.TABLE_AGENCIES, values,
                DatabaseHelper.COL_AGENCY_ID + " = ?",
                new String[]{String.valueOf(agency.getId())});
    }

    /**
     * Elimina una concesionaria por su ID (DELETE) y todos sus vehículos y calificaciones asociados.
     */
    public int delete(int agencyId) {
        new VehicleDAO(context).deleteByAgencyId(agencyId);
        new AgencyRatingDAO(context).deleteByAgencyId(agencyId);
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(DatabaseHelper.TABLE_AGENCIES,
                DatabaseHelper.COL_AGENCY_ID + " = ?",
                new String[]{String.valueOf(agencyId)});
    }

    /**
     * Elimina la concesionaria asociada a una cuenta de usuario (DELETE), sus vehículos y calificaciones.
     */
    public int deleteByUserId(int userId) {
        Agency a = getByUserId(userId);
        if (a != null) {
            new VehicleDAO(context).deleteByAgencyId(a.getId());
            new AgencyRatingDAO(context).deleteByAgencyId(a.getId());
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(DatabaseHelper.TABLE_AGENCIES,
                DatabaseHelper.COL_AGENCY_USER_ID + " = ?",
                new String[]{String.valueOf(userId)});
    }

    private String getAgencySelectProjection() {
        return "SELECT a.*, "
                + "(SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_RATINGS
                + " r WHERE r." + DatabaseHelper.COL_RATING_AGENCY_ID + " = a." + DatabaseHelper.COL_AGENCY_ID
                + ") AS rating_count, "
                + "(SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_VEHICLES
                + " v WHERE v." + DatabaseHelper.COL_VEH_AGENCY_ID + " = a." + DatabaseHelper.COL_AGENCY_ID
                + ") AS stock_count, "
                + "(SELECT v." + DatabaseHelper.COL_VEH_IMAGE_PATH + " FROM " + DatabaseHelper.TABLE_VEHICLES
                + " v WHERE v." + DatabaseHelper.COL_VEH_AGENCY_ID + " = a." + DatabaseHelper.COL_AGENCY_ID
                + " AND v." + DatabaseHelper.COL_VEH_IMAGE_PATH + " IS NOT NULL AND v." + DatabaseHelper.COL_VEH_IMAGE_PATH + " != ''"
                + " ORDER BY v." + DatabaseHelper.COL_VEH_ID + " DESC LIMIT 1) AS cover_image "
                + "FROM " + DatabaseHelper.TABLE_AGENCIES + " a ";
    }

    /**
     * Obtiene una concesionaria por su ID (READ).
     */
    public Agency getById(int id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        dbHelper.createRatingsTable(db);
        Agency agency = null;
        String query = getAgencySelectProjection() + "WHERE a."
                + DatabaseHelper.COL_AGENCY_ID + " = ? LIMIT 1";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(id)});
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                agency = mapCursorToAgency(cursor);
            }
            cursor.close();
        }
        return agency;
    }

    /**
     * Obtiene la concesionaria asociada a un usuario con rol AGENCIA (READ).
     */
    public Agency getByUserId(int userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        dbHelper.createRatingsTable(db);
        Agency agency = null;
        String query = getAgencySelectProjection() + "WHERE a."
                + DatabaseHelper.COL_AGENCY_USER_ID + " = ? LIMIT 1";

        Cursor cursor = db.rawQuery(query, new String[]{String.valueOf(userId)});
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                agency = mapCursorToAgency(cursor);
            }
            cursor.close();
        }
        return agency;
    }

    /**
     * Auto-reparación y vinculación garantizada para usuarios con rol AGENCIA.
     * Si no tiene concesionaria asignada en una base de datos preexistente,
     * le asigna Toyota Kansai o la primera concesionaria disponible.
     */
    public Agency repairOrLinkAgencyForUser(int userId, String email) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        try {
            ContentValues cv = new ContentValues();
            cv.put(DatabaseHelper.COL_AGENCY_USER_ID, userId);

            int updated = 0;
            if (email != null && email.contains("agencia")) {
                updated = db.update(DatabaseHelper.TABLE_AGENCIES, cv,
                        DatabaseHelper.COL_AGENCY_NOMBRE + " LIKE ?", new String[]{"%Kansai%"});
            }
            if (updated == 0) {
                updated = db.update(DatabaseHelper.TABLE_AGENCIES, cv,
                        DatabaseHelper.COL_AGENCY_USER_ID + " = 0 OR " + DatabaseHelper.COL_AGENCY_USER_ID + " IS NULL", null);
            }
            if (updated == 0) {
                db.update(DatabaseHelper.TABLE_AGENCIES, cv,
                        DatabaseHelper.COL_AGENCY_ID + " = 1", null);
            }
        } catch (Exception e) {
            android.util.Log.e("AgencyDAO", "Error en repairOrLinkAgencyForUser: " + e.getMessage());
        }
        return getByUserId(userId);
    }

    /**
     * Obtiene todas las concesionarias registradas (READ).
     */
    public List<Agency> getAll() {
        List<Agency> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        dbHelper.createRatingsTable(db);
        String query = getAgencySelectProjection() + "ORDER BY a."
                + DatabaseHelper.COL_AGENCY_NOMBRE + " ASC";

        Cursor cursor = db.rawQuery(query, null);
        if (cursor != null) {
            while (cursor.moveToNext()) {
                list.add(mapCursorToAgency(cursor));
            }
            cursor.close();
        }
        return list;
    }

    /**
     * Filtra concesionarias dinámicamente por término de búsqueda, provincia y marca.
     */
    public List<Agency> filter(String searchTerm, String provincia, String marca) {
        return filter(searchTerm, provincia, marca, -1);
    }

    /**
     * Filtra concesionarias dinámicamente excluyendo opcionalmente la agencia propia de un usuario.
     */
    public List<Agency> filter(String searchTerm, String provincia, String marca, int excludeUserId) {
        List<Agency> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        dbHelper.createRatingsTable(db);

        StringBuilder sql = new StringBuilder(getAgencySelectProjection() + "WHERE 1=1");
        List<String> args = new ArrayList<>();

        if (excludeUserId > 0) {
            sql.append(" AND a.").append(DatabaseHelper.COL_AGENCY_USER_ID).append(" != ?");
            args.add(String.valueOf(excludeUserId));
        }

        if (searchTerm != null && !searchTerm.trim().isEmpty()) {
            sql.append(" AND (a.").append(DatabaseHelper.COL_AGENCY_NOMBRE).append(" LIKE ? OR a.")
                    .append(DatabaseHelper.COL_AGENCY_CIUDAD).append(" LIKE ?)");
            String pattern = "%" + searchTerm.trim() + "%";
            args.add(pattern);
            args.add(pattern);
        }

        if (provincia != null && !provincia.isEmpty() && !provincia.startsWith("Todas")) {
            sql.append(" AND a.").append(DatabaseHelper.COL_AGENCY_PROVINCIA).append(" = ?");
            args.add(provincia.trim());
        }

        if (marca != null && !marca.isEmpty() && !marca.startsWith("Todas")) {
            sql.append(" AND a.").append(DatabaseHelper.COL_AGENCY_MARCAS).append(" LIKE ?");
            args.add("%" + marca.trim() + "%");
        }

        sql.append(" ORDER BY a.").append(DatabaseHelper.COL_AGENCY_NOMBRE).append(" ASC");

        Cursor cursor = db.rawQuery(sql.toString(), args.toArray(new String[0]));
        if (cursor != null) {
            while (cursor.moveToNext()) {
                list.add(mapCursorToAgency(cursor));
            }
            cursor.close();
        }
        return list;
    }

    private Agency mapCursorToAgency(Cursor cursor) {
        int id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_ID));
        int userIdIdx = cursor.getColumnIndex(DatabaseHelper.COL_AGENCY_USER_ID);
        int userId = userIdIdx >= 0 ? cursor.getInt(userIdIdx) : 0;
        String nombre = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_NOMBRE));
        String razonSocial = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_RAZON_SOCIAL));
        String cuit = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_CUIT));
        String direccion = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_DIRECCION));
        String ciudad = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_CIUDAD));
        String provincia = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_PROVINCIA));
        String telefono = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_TELEFONO));
        String email = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_EMAIL));
        String web = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_WEB));
        double latitud = cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_LATITUD));
        double longitud = cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_LONGITUD));
        String marcas = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_MARCAS));
        String tipo = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_TIPO));
        float calificacion = cursor.getFloat(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_CALIFICACION));
        String fecha = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_AGENCY_FECHA));

        Agency agency = new Agency(id, nombre, razonSocial, cuit, direccion, ciudad, provincia,
                telefono, email, web, latitud, longitud, marcas, tipo, calificacion, fecha, userId);

        int ratingCountIdx = cursor.getColumnIndex("rating_count");
        if (ratingCountIdx >= 0 && !cursor.isNull(ratingCountIdx)) {
            agency.setCantidadCalificaciones(cursor.getInt(ratingCountIdx));
        }

        int stockCountIdx = cursor.getColumnIndex("stock_count");
        if (stockCountIdx >= 0 && !cursor.isNull(stockCountIdx)) {
            agency.setCantidadVehiculos(cursor.getInt(stockCountIdx));
        }

        int coverImgIdx = cursor.getColumnIndex("cover_image");
        if (coverImgIdx >= 0 && !cursor.isNull(coverImgIdx)) {
            agency.setCoverImageUrl(cursor.getString(coverImgIdx));
        }

        return agency;
    }
}
