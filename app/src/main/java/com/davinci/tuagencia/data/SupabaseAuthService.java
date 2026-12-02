package com.davinci.tuagencia.data;

import android.net.Uri;
import android.util.Log;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Servicio de autenticación con Google OAuth mediante Supabase Auth.
 * Extrae el access_token del Deep Link de retorno y consulta el perfil verificado
 * de Google (nombre y correo electrónico) en /auth/v1/user.
 */
public class SupabaseAuthService {

    private static final String TAG = "SupabaseAuthService";
    private static final int CONNECT_TIMEOUT_MS = 8000;
    private static final int READ_TIMEOUT_MS = 15000;

    public static class GoogleUserProfile {
        public final String email;
        public final String fullName;

        public GoogleUserProfile(String email, String fullName) {
            this.email = email;
            this.fullName = fullName;
        }
    }

    /**
     * Parsea los parámetros del fragmento (#access_token=...) o query (?error=...)
     * recibidos en el Deep Link com.davinci.tuagencia://login-callback.
     */
    public static Map<String, String> parseCallbackParams(Uri uri) {
        Map<String, String> params = new HashMap<>();
        if (uri == null) return params;

        String fragment = uri.getFragment();
        if (fragment != null && !fragment.isEmpty()) {
            parseParamString(fragment, params);
        }

        String query = uri.getEncodedQuery();
        if (query != null && !query.isEmpty()) {
            parseParamString(query, params);
        }
        return params;
    }

    private static void parseParamString(String raw, Map<String, String> target) {
        String[] pairs = raw.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                try {
                    String key = URLDecoder.decode(pair.substring(0, idx), "UTF-8");
                    String value = URLDecoder.decode(pair.substring(idx + 1), "UTF-8");
                    target.put(key, value);
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * Consulta a Supabase Auth (/auth/v1/user) usando el access_token OAuth
     * para obtener el correo y nombre real de la cuenta de Google autenticada.
     */
    public static GoogleUserProfile fetchGoogleUserProfile(String accessToken) {
        if (accessToken == null || accessToken.trim().isEmpty()) return null;

        HttpURLConnection conn = null;
        try {
            URL url = new URL(SupabaseConfig.AUTH_USER_ENDPOINT);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setRequestProperty("apikey", SupabaseConfig.SUPABASE_PUBLISHABLE_KEY);
            conn.setRequestProperty("Authorization", "Bearer " + accessToken);
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            if (code >= 200 && code < 300) {
                String body = readStream(conn.getInputStream());
                JSONObject json = new JSONObject(body);
                String email = json.optString("email", "").trim().toLowerCase();
                if (email.isEmpty()) return null;

                String fullName = "";
                JSONObject meta = json.optJSONObject("user_metadata");
                if (meta != null) {
                    fullName = meta.optString("full_name", "").trim();
                    if (fullName.isEmpty()) {
                        fullName = meta.optString("name", "").trim();
                    }
                }
                if (fullName.isEmpty()) {
                    int atIdx = email.indexOf('@');
                    fullName = atIdx > 0 ? email.substring(0, atIdx) : "Usuario Google";
                }
                return new GoogleUserProfile(email, fullName);
            } else {
                String err = readStream(conn.getErrorStream());
                Log.e(TAG, "Error consultando perfil Google (" + code + "): " + err);
            }
        } catch (Exception e) {
            Log.e(TAG, "Excepción en fetchGoogleUserProfile", e);
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    private static String readStream(InputStream is) {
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
