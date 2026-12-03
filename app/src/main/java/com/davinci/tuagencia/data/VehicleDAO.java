package com.davinci.tuagencia.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.davinci.tuagencia.model.Vehicle;
import com.davinci.tuagencia.util.ImageStorageHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Data Access Object (DAO) para la gestión CRUD, filtrado y ordenamiento
 * del catálogo de vehículos y stock comercial de cada concesionaria.
 */
public class VehicleDAO {

    private final DatabaseHelper dbHelper;

    public VehicleDAO(Context context) {
        this.dbHelper = DatabaseHelper.getInstance(context);
    }

    /**
     * Sincroniza en una sola petición todos los vehículos presentes en Supabase
     * hacia la caché local SQLite (agrupados por agencia), para mostrar portadas
     * y contadores actualizados en el catálogo Scrollytelling.
     */
    public boolean syncAllVehiclesFromCloud() {
        if (!SupabaseConfig.isConfigured()) return false;
        List<Vehicle> allRemote = SupabaseVehicleService.fetchAllVehicles();
        if (allRemote == null || allRemote.isEmpty()) return false;

        java.util.Map<Integer, List<Vehicle>> byAgency = new java.util.HashMap<>();
        for (Vehicle v : allRemote) {
            if (v.getAgencyId() <= 0) continue;
            List<Vehicle> bucket = byAgency.get(v.getAgencyId());
            if (bucket == null) {
                bucket = new ArrayList<>();
                byAgency.put(v.getAgencyId(), bucket);
            }
            bucket.add(v);
        }

        for (java.util.Map.Entry<Integer, List<Vehicle>> entry : byAgency.entrySet()) {
            replaceLocalAgencyVehicles(entry.getKey(), entry.getValue());
        }
        return true;
    }

    /**
     * Sincroniza el stock de una concesionaria con Supabase.
     * - Si la nube tiene vehículos para la agencia, actualiza la caché local SQLite.
     * - Si la nube está vacía para la agencia pero hay vehículos demo locales, los sube una vez.
     * - Si no hay conexión, mantiene intactos los datos locales SQLite.
     */
    public boolean syncAgencyVehiclesFromCloud(int agencyId) {
        if (agencyId <= 0 || !SupabaseConfig.isConfigured()) return false;

        List<Vehicle> remoteList = SupabaseVehicleService.fetchVehiclesByAgencyId(agencyId);
        if (remoteList == null) {
            return false; // Sin conexión o error de red
        }

        if (remoteList.isEmpty()) {
            List<Vehicle> localList = getByAgencyId(agencyId);
            if (localList.isEmpty()) {
                return true;
            }
            // Subir vehículos demo locales iniciales a Supabase para inicializar la nube
            List<Vehicle> uploadedList = new ArrayList<>();
            for (Vehicle local : localList) {
                long cloudId = SupabaseVehicleService.insertVehicle(local);
                if (cloudId > 0) {
                    local.setId((int) cloudId);
                    uploadedList.add(local);
                }
            }
            if (!uploadedList.isEmpty()) {
                replaceLocalAgencyVehicles(agencyId, uploadedList);
            }
            return true;
        }

        replaceLocalAgencyVehicles(agencyId, remoteList);
        return true;
    }

    private void replaceLocalAgencyVehicles(int agencyId, List<Vehicle> vehicles) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(DatabaseHelper.TABLE_VEHICLES,
                    DatabaseHelper.COL_VEH_AGENCY_ID + " = ?",
                    new String[]{String.valueOf(agencyId)});

            for (Vehicle v : vehicles) {
                ContentValues values = buildContentValues(v, true);
                db.insertWithOnConflict(DatabaseHelper.TABLE_VEHICLES, null, values,
                        SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private ContentValues buildContentValues(Vehicle vehicle, boolean includeId) {
        ContentValues values = new ContentValues();
        if (includeId && vehicle.getId() > 0) {
            values.put(DatabaseHelper.COL_VEH_ID, vehicle.getId());
        }
        values.put(DatabaseHelper.COL_VEH_AGENCY_ID, vehicle.getAgencyId());
        values.put(DatabaseHelper.COL_VEH_BRAND, vehicle.getBrand());
        values.put(DatabaseHelper.COL_VEH_MODEL, vehicle.getModel());
        values.put(DatabaseHelper.COL_VEH_VERSION, vehicle.getVersion());
        values.put(DatabaseHelper.COL_VEH_YEAR, vehicle.getYear());
        values.put(DatabaseHelper.COL_VEH_PRICE, vehicle.getPrice());
        values.put(DatabaseHelper.COL_VEH_CURRENCY, vehicle.getCurrency());
        values.put(DatabaseHelper.COL_VEH_MILEAGE, vehicle.getMileage());
        values.put(DatabaseHelper.COL_VEH_CONDITION, vehicle.getCondition());
        values.put(DatabaseHelper.COL_VEH_TRANSMISSION, vehicle.getTransmission());
        values.put(DatabaseHelper.COL_VEH_FUEL_TYPE, vehicle.getFuelType());
        values.put(DatabaseHelper.COL_VEH_COLOR, vehicle.getColor());
        values.put(DatabaseHelper.COL_VEH_IMAGE_PATH, vehicle.getImagePath());
        values.put(DatabaseHelper.COL_VEH_DESCRIPTION, vehicle.getDescription());
        values.put(DatabaseHelper.COL_VEH_STATUS, vehicle.getStatus());
        values.put(DatabaseHelper.COL_VEH_CREATED_AT, vehicle.getCreatedAt());
        values.put(DatabaseHelper.COL_VEH_UPDATED_AT, vehicle.getUpdatedAt());
        return values;
    }

    /**
     * Da de alta un nuevo vehículo en Supabase y en la caché local SQLite (CREATE).
     */
    public long insert(Vehicle vehicle) {
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        if (vehicle.getCreatedAt() == null || vehicle.getCreatedAt().isEmpty()) {
            vehicle.setCreatedAt(now);
        }
        vehicle.setUpdatedAt(now);

        long cloudId = SupabaseVehicleService.insertVehicle(vehicle);
        SQLiteDatabase db = dbHelper.getWritableDatabase();

        if (cloudId > 0) {
            vehicle.setId((int) cloudId);
            ContentValues values = buildContentValues(vehicle, true);
            db.insertWithOnConflict(DatabaseHelper.TABLE_VEHICLES, null, values, SQLiteDatabase.CONFLICT_REPLACE);
            return cloudId;
        }

        ContentValues values = buildContentValues(vehicle, false);
        long id = db.insert(DatabaseHelper.TABLE_VEHICLES, null, values);
        if (id > 0) {
            vehicle.setId((int) id);
        }
        return id;
    }

    /**
     * Actualiza un vehículo existente en Supabase y en SQLite (UPDATE).
     */
    public int update(Vehicle vehicle) {
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        if (vehicle.getCreatedAt() == null || vehicle.getCreatedAt().isEmpty()) {
            vehicle.setCreatedAt(now);
        }
        vehicle.setUpdatedAt(now);

        int oldId = vehicle.getId();
        long cloudId = SupabaseVehicleService.upsertVehicle(vehicle);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        if (cloudId > 0 && cloudId != oldId) {
            db.delete(DatabaseHelper.TABLE_VEHICLES,
                    DatabaseHelper.COL_VEH_ID + " = ?",
                    new String[]{String.valueOf(oldId)});
            vehicle.setId((int) cloudId);
            ContentValues values = buildContentValues(vehicle, true);
            long inserted = db.insertWithOnConflict(DatabaseHelper.TABLE_VEHICLES, null, values,
                    SQLiteDatabase.CONFLICT_REPLACE);
            return inserted > 0 ? 1 : 0;
        }

        ContentValues values = buildContentValues(vehicle, false);
        return db.update(DatabaseHelper.TABLE_VEHICLES, values,
                DatabaseHelper.COL_VEH_ID + " = ?",
                new String[]{String.valueOf(vehicle.getId())});
    }

    /**
     * Actualiza el estado comercial de un vehículo (Disponible, Reservado, Vendido, Pausado).
     */
    public int updateStatus(int vehicleId, String newStatus) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        String now = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        values.put(DatabaseHelper.COL_VEH_STATUS, newStatus);
        values.put(DatabaseHelper.COL_VEH_UPDATED_AT, now);

        SupabaseVehicleService.updateVehicleStatus(vehicleId, newStatus, now);

        return db.update(DatabaseHelper.TABLE_VEHICLES, values,
                DatabaseHelper.COL_VEH_ID + " = ?",
                new String[]{String.valueOf(vehicleId)});
    }

    /**
     * Elimina un vehículo por su ID (DELETE) en Supabase y SQLite, borrando su foto asociada.
     */
    public int delete(int vehicleId) {
        Vehicle v = getById(vehicleId);
        if (v != null && v.getImagePath() != null) {
            if (SupabaseConfig.isCloudUrl(v.getImagePath())) {
                SupabaseVehicleService.deleteVehiclePhotoByUrl(v.getImagePath());
            } else {
                ImageStorageHelper.deleteImage(v.getImagePath());
            }
        }

        SupabaseVehicleService.deleteVehicle(vehicleId);

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(DatabaseHelper.TABLE_VEHICLES,
                DatabaseHelper.COL_VEH_ID + " = ?",
                new String[]{String.valueOf(vehicleId)});
    }

    /**
     * Elimina todos los vehículos asociados a una concesionaria y borra sus fotos.
     */
    public int deleteByAgencyId(int agencyId) {
        List<Vehicle> list = getByAgencyId(agencyId);
        for (Vehicle v : list) {
            if (v.getImagePath() != null) {
                if (SupabaseConfig.isCloudUrl(v.getImagePath())) {
                    SupabaseVehicleService.deleteVehiclePhotoByUrl(v.getImagePath());
                } else {
                    ImageStorageHelper.deleteImage(v.getImagePath());
                }
            }
            SupabaseVehicleService.deleteVehicle(v.getId());
        }
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(DatabaseHelper.TABLE_VEHICLES,
                DatabaseHelper.COL_VEH_AGENCY_ID + " = ?",
                new String[]{String.valueOf(agencyId)});
    }

    /**
     * Obtiene un vehículo por su ID (READ).
     */
    public Vehicle getById(int vehicleId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(DatabaseHelper.TABLE_VEHICLES, null,
                DatabaseHelper.COL_VEH_ID + " = ?",
                new String[]{String.valueOf(vehicleId)},
                null, null, null);

        Vehicle vehicle = null;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                vehicle = mapCursorToVehicle(cursor);
            }
            cursor.close();
        }
        return vehicle;
    }

    /**
     * Obtiene todos los vehículos de una concesionaria específica.
     */
    public List<Vehicle> getByAgencyId(int agencyId) {
        return filterStock(agencyId, null, "TODOS", "TODOS", "NEWEST_FIRST");
    }

    /**
     * Consulta avanzada con búsqueda multivariable, filtros por condición/estado y ordenamiento.
     */
    public List<Vehicle> filterStock(int agencyId, String query, String conditionFilter,
                                    String statusFilter, String sortBy) {
        List<Vehicle> list = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        StringBuilder selection = new StringBuilder(DatabaseHelper.COL_VEH_AGENCY_ID + " = ?");
        List<String> selectionArgs = new ArrayList<>();
        selectionArgs.add(String.valueOf(agencyId));

        // Filtro de búsqueda por modelo, marca o versión
        if (query != null && !query.trim().isEmpty()) {
            selection.append(" AND (")
                    .append(DatabaseHelper.COL_VEH_BRAND).append(" LIKE ? OR ")
                    .append(DatabaseHelper.COL_VEH_MODEL).append(" LIKE ? OR ")
                    .append(DatabaseHelper.COL_VEH_VERSION).append(" LIKE ?)");
            String wildcard = "%" + query.trim() + "%";
            selectionArgs.add(wildcard);
            selectionArgs.add(wildcard);
            selectionArgs.add(wildcard);
        }

        // Filtro por Condición (0KM o USADO)
        if (conditionFilter != null && !conditionFilter.equalsIgnoreCase("TODOS")) {
            selection.append(" AND ").append(DatabaseHelper.COL_VEH_CONDITION).append(" = ?");
            selectionArgs.add(conditionFilter.toUpperCase(Locale.ROOT));
        }

        // Filtro por Estado (DISPONIBLE, RESERVADO, VENDIDO, PAUSADO)
        if (statusFilter != null && !statusFilter.equalsIgnoreCase("TODOS")) {
            selection.append(" AND ").append(DatabaseHelper.COL_VEH_STATUS).append(" = ?");
            selectionArgs.add(statusFilter.toUpperCase(Locale.ROOT));
        }

        // Ordenamiento
        String orderBy;
        if ("PRICE_ASC".equalsIgnoreCase(sortBy)) {
            orderBy = DatabaseHelper.COL_VEH_PRICE + " ASC";
        } else if ("PRICE_DESC".equalsIgnoreCase(sortBy)) {
            orderBy = DatabaseHelper.COL_VEH_PRICE + " DESC";
        } else if ("YEAR_DESC".equalsIgnoreCase(sortBy)) {
            orderBy = DatabaseHelper.COL_VEH_YEAR + " DESC";
        } else if ("MILEAGE_ASC".equalsIgnoreCase(sortBy)) {
            orderBy = DatabaseHelper.COL_VEH_MILEAGE + " ASC";
        } else {
            // Predeterminado: Más recientes primero por ID
            orderBy = DatabaseHelper.COL_VEH_ID + " DESC";
        }

        Cursor cursor = db.query(DatabaseHelper.TABLE_VEHICLES, null,
                selection.toString(),
                selectionArgs.toArray(new String[0]),
                null, null, orderBy);

        if (cursor != null) {
            while (cursor.moveToNext()) {
                list.add(mapCursorToVehicle(cursor));
            }
            cursor.close();
        }
        return list;
    }

    /**
     * Retorna la cantidad total de vehículos en el stock de una agencia.
     */
    public int getStockCount(int agencyId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_VEHICLES
                + " WHERE " + DatabaseHelper.COL_VEH_AGENCY_ID + " = ?", new String[]{String.valueOf(agencyId)});
        int count = 0;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
            cursor.close();
        }
        return count;
    }

    /**
     * Retorna la cantidad de vehículos disponibles para la venta.
     */
    public int getAvailableCount(int agencyId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + DatabaseHelper.TABLE_VEHICLES
                + " WHERE " + DatabaseHelper.COL_VEH_AGENCY_ID + " = ? AND "
                + DatabaseHelper.COL_VEH_STATUS + " = 'DISPONIBLE'", new String[]{String.valueOf(agencyId)});
        int count = 0;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
            cursor.close();
        }
        return count;
    }

    private Vehicle mapCursorToVehicle(Cursor cursor) {
        Vehicle v = new Vehicle();
        v.setId(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_ID)));
        v.setAgencyId(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_AGENCY_ID)));
        v.setBrand(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_BRAND)));
        v.setModel(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_MODEL)));
        v.setVersion(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_VERSION)));
        v.setYear(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_YEAR)));
        v.setPrice(cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_PRICE)));
        v.setCurrency(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_CURRENCY)));
        v.setMileage(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_MILEAGE)));
        v.setCondition(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_CONDITION)));
        v.setTransmission(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_TRANSMISSION)));
        v.setFuelType(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_FUEL_TYPE)));
        v.setColor(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_COLOR)));
        v.setImagePath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_IMAGE_PATH)));
        v.setDescription(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_DESCRIPTION)));
        v.setStatus(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_STATUS)));
        v.setCreatedAt(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_CREATED_AT)));
        v.setUpdatedAt(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_VEH_UPDATED_AT)));
        return v;
    }
}
