package com.davinci.tuagencia.data;

import android.util.Log;

import com.davinci.tuagencia.model.Vehicle;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Servicio HTTP nativo (sin dependencias externas) para sincronizar el stock
 * de vehículos con Supabase PostgreSQL y subir/eliminar fotos en Supabase Storage.
 * Todos los métodos manejan fallos de red de forma segura para mantener soporte offline.
 */
public class SupabaseVehicleService {

    private static final String TAG = "SupabaseVehicleService";
    private static final int CONNECT_TIMEOUT_MS = 8000;
    private static final int READ_TIMEOUT_MS = 15000;

    /**
     * Sube una imagen JPEG local al bucket público de Supabase Storage
     * y retorna su URL pública permanente, o null si falló.
     */
    public static String uploadVehiclePhoto(File localFile) {
        if (!SupabaseConfig.isConfigured() || localFile == null || !localFile.exists()) {
            return null;
        }
        HttpURLConnection conn = null;
        try {
            String filename = "veh_" + System.currentTimeMillis() + "_" + (int) (Math.random() * 1000) + ".jpg";
            URL url = new URL(SupabaseConfig.STORAGE_OBJECT_ENDPOINT + "/" + filename);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY);
            conn.setRequestProperty("Content-Type", "image/jpeg");
            conn.setRequestProperty("x-upsert", "true");

            byte[] fileBytes = readFileBytes(localFile);
            conn.setFixedLengthStreamingMode(fileBytes.length);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(fileBytes);
                os.flush();
            }

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                return SupabaseConfig.STORAGE_PUBLIC_BASE_URL + filename;
            } else {
                String err = readResponseBody(conn.getErrorStream());
                Log.e(TAG, "Error subiendo foto (" + code + "): " + err);
                return null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Excepción subiendo foto a Supabase Storage", e);
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * Elimina una imagen pública del bucket de Supabase Storage a partir de su URL pública.
     */
    public static void deleteVehiclePhotoByUrl(String publicUrl) {
        if (!SupabaseConfig.isConfigured() || publicUrl == null) return;
        if (!publicUrl.startsWith(SupabaseConfig.STORAGE_PUBLIC_BASE_URL)) return;

        String objectName = publicUrl.substring(SupabaseConfig.STORAGE_PUBLIC_BASE_URL.length());
        if (objectName.trim().isEmpty()) return;

        HttpURLConnection conn = null;
        try {
            URL url = new URL(SupabaseConfig.STORAGE_OBJECT_ENDPOINT + "/" + objectName);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("DELETE");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY);

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                Log.w(TAG, "No se pudo borrar foto remota (" + code + "): " + objectName);
            }
        } catch (Exception e) {
            Log.w(TAG, "Excepción borrando foto remota: " + e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * Descarga todos los vehículos de todas las concesionarias desde Supabase en una sola llamada.
     * Ideal para hidratar portadas y contadores de stock en el Scrollytelling del catálogo.
     */
    public static List<Vehicle> fetchAllVehicles() {
        if (!SupabaseConfig.isConfigured()) return null;
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SupabaseConfig.REST_VEHICLES_ENDPOINT + "?order=id.desc");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY);
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                String body = readResponseBody(conn.getInputStream());
                JSONArray array = new JSONArray(body);
                List<Vehicle> list = new ArrayList<>();
                for (int i = 0; i < array.length(); i++) {
                    list.add(jsonToVehicle(array.getJSONObject(i)));
                }
                return list;
            }
        } catch (Exception e) {
            Log.e(TAG, "Excepción en fetchAllVehicles", e);
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    /**
     * Descarga todos los vehículos de una concesionaria desde Supabase.
     * Retorna null si ocurrió un error de red (para distinguir de una lista vacía válida).
     */
    public static List<Vehicle> fetchVehiclesByAgencyId(int agencyId) {
        if (!SupabaseConfig.isConfigured() || agencyId <= 0) return null;
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SupabaseConfig.REST_VEHICLES_ENDPOINT
                    + "?agency_id=eq." + agencyId + "&order=id.desc");
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY);
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                String body = readResponseBody(conn.getInputStream());
                JSONArray array = new JSONArray(body);
                List<Vehicle> list = new ArrayList<>();
                for (int i = 0; i < array.length(); i++) {
                    list.add(jsonToVehicle(array.getJSONObject(i)));
                }
                return list;
            } else {
                String err = readResponseBody(conn.getErrorStream());
                Log.e(TAG, "Error fetchVehiclesByAgencyId (" + code + "): " + err);
                return null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Excepción en fetchVehiclesByAgencyId", e);
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * Inserta un vehículo en Supabase y retorna el ID asignado por la nube, o -1 si falló.
     */
    public static long insertVehicle(Vehicle v) {
        if (!SupabaseConfig.isConfigured() || v == null) return -1;
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SupabaseConfig.REST_VEHICLES_ENDPOINT);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Prefer", "return=representation");

            JSONObject payload = vehicleToJson(v);
            byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
                os.flush();
            }

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                String body = readResponseBody(conn.getInputStream());
                JSONArray array = new JSONArray(body);
                if (array.length() > 0) {
                    return array.getJSONObject(0).optLong("id", -1);
                }
            } else {
                String err = readResponseBody(conn.getErrorStream());
                Log.e(TAG, "Error insertVehicle (" + code + "): " + err);
            }
        } catch (Exception e) {
            Log.e(TAG, "Excepción en insertVehicle", e);
        } finally {
            if (conn != null) conn.disconnect();
        }
        return -1;
    }

    /**
     * Actualiza un vehículo existente en Supabase.
     * Si no existe aún en la nube, lo inserta automáticamente y retorna el ID en la nube.
     */
    public static long upsertVehicle(Vehicle v) {
        if (!SupabaseConfig.isConfigured() || v == null) return -1;
        if (v.getId() <= 0) {
            return insertVehicle(v);
        }

        HttpURLConnection conn = null;
        try {
            URL url = new URL(SupabaseConfig.REST_VEHICLES_ENDPOINT + "?id=eq." + v.getId());
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("PATCH");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Prefer", "return=representation");

            JSONObject payload = vehicleToJson(v);
            byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
                os.flush();
            }

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                String body = readResponseBody(conn.getInputStream());
                JSONArray array = new JSONArray(body);
                if (array.length() > 0) {
                    return array.getJSONObject(0).optLong("id", v.getId());
                }
                // Si no existía en la nube, lo creamos ahora
                return insertVehicle(v);
            } else {
                String err = readResponseBody(conn.getErrorStream());
                Log.e(TAG, "Error upsertVehicle (" + code + "): " + err);
            }
        } catch (Exception e) {
            Log.e(TAG, "Excepción en upsertVehicle", e);
        } finally {
            if (conn != null) conn.disconnect();
        }
        return -1;
    }

    /**
     * Actualiza únicamente el estado comercial de un vehículo en Supabase.
     */
    public static boolean updateVehicleStatus(int vehicleId, String newStatus, String updatedAt) {
        if (!SupabaseConfig.isConfigured() || vehicleId <= 0) return false;
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SupabaseConfig.REST_VEHICLES_ENDPOINT + "?id=eq." + vehicleId);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("PATCH");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");

            JSONObject payload = new JSONObject();
            payload.put("status", newStatus);
            payload.put("updated_at", updatedAt);

            byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
                os.flush();
            }

            int code = conn.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception e) {
            Log.e(TAG, "Excepción en updateVehicleStatus", e);
            return false;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /**
     * Elimina un vehículo de Supabase por ID.
     */
    public static boolean deleteVehicle(int vehicleId) {
        if (!SupabaseConfig.isConfigured() || vehicleId <= 0) return false;
        HttpURLConnection conn = null;
        try {
            URL url = new URL(SupabaseConfig.REST_VEHICLES_ENDPOINT + "?id=eq." + vehicleId);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("DELETE");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY);

            int code = conn.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception e) {
            Log.e(TAG, "Excepción en deleteVehicle", e);
            return false;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static JSONObject vehicleToJson(Vehicle v) throws Exception {
        JSONObject obj = new JSONObject();
        obj.put("agency_id", v.getAgencyId());
        obj.put("brand", v.getBrand() != null ? v.getBrand() : "");
        obj.put("model", v.getModel() != null ? v.getModel() : "");
        obj.put("version", v.getVersion() != null ? v.getVersion() : "");
        obj.put("year", v.getYear());
        obj.put("price", v.getPrice());
        obj.put("currency", v.getCurrency() != null ? v.getCurrency() : Vehicle.CURRENCY_ARS);
        obj.put("mileage", v.getMileage());
        obj.put("condition", v.getCondition() != null ? v.getCondition() : Vehicle.CONDITION_USADO);
        obj.put("transmission", v.getTransmission() != null ? v.getTransmission() : Vehicle.TRANSMISSION_AUTOMATICA);
        obj.put("fuel_type", v.getFuelType() != null ? v.getFuelType() : "NAFTA");
        obj.put("color", v.getColor() != null ? v.getColor() : "");
        obj.put("image_path", v.getImagePath() != null ? v.getImagePath() : "");
        obj.put("description", v.getDescription() != null ? v.getDescription() : "");
        obj.put("status", v.getStatus() != null ? v.getStatus() : Vehicle.STATUS_DISPONIBLE);
        obj.put("created_at", v.getCreatedAt() != null ? v.getCreatedAt() : "");
        obj.put("updated_at", v.getUpdatedAt() != null ? v.getUpdatedAt() : "");
        return obj;
    }

    private static Vehicle jsonToVehicle(JSONObject obj) {
        Vehicle v = new Vehicle();
        v.setId(obj.optInt("id", 0));
        v.setAgencyId(obj.optInt("agency_id", 0));
        v.setBrand(obj.optString("brand", ""));
        v.setModel(obj.optString("model", ""));
        v.setVersion(obj.optString("version", ""));
        v.setYear(obj.optInt("year", 0));
        v.setPrice(obj.optDouble("price", 0.0));
        v.setCurrency(obj.optString("currency", Vehicle.CURRENCY_ARS));
        v.setMileage(obj.optInt("mileage", 0));
        v.setCondition(obj.optString("condition", Vehicle.CONDITION_USADO));
        v.setTransmission(obj.optString("transmission", Vehicle.TRANSMISSION_AUTOMATICA));
        v.setFuelType(obj.optString("fuel_type", "NAFTA"));
        v.setColor(obj.optString("color", ""));
        v.setImagePath(obj.optString("image_path", ""));
        v.setDescription(obj.optString("description", ""));
        v.setStatus(obj.optString("status", Vehicle.STATUS_DISPONIBLE));
        v.setCreatedAt(obj.optString("created_at", ""));
        v.setUpdatedAt(obj.optString("updated_at", ""));
        return v;
    }

    private static byte[] readFileBytes(File file) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buf = new byte[8192];
            int read;
            while ((read = fis.read(buf)) != -1) {
                bos.write(buf, 0, read);
            }
        }
        return bos.toByteArray();
    }

    private static String readResponseBody(InputStream is) {
        if (is == null) return "";
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
