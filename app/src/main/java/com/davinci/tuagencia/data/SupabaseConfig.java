package com.davinci.tuagencia.data;

/**
 * Configuración centralizada para la conexión con Supabase
 * (Base de Datos PostgreSQL REST + Storage público de imágenes de vehículos).
 */
public final class SupabaseConfig {

    public static final String SUPABASE_URL = "https://rilsxmvhvzyekkqxxngu.supabase.co";
    public static final String SUPABASE_PUBLISHABLE_KEY = "sb_publishable_aIrjBZ_0kd8QhUu5w9sLIA_MWq2O_DP";
    public static final String STORAGE_BUCKET = "vehicle-photos";

    public static final String REST_VEHICLES_ENDPOINT = SUPABASE_URL + "/rest/v1/vehiculos";
    public static final String STORAGE_OBJECT_ENDPOINT = SUPABASE_URL + "/storage/v1/object/" + STORAGE_BUCKET;
    public static final String STORAGE_PUBLIC_BASE_URL = SUPABASE_URL + "/storage/v1/object/public/" + STORAGE_BUCKET + "/";

    public static final String OAUTH_REDIRECT_URI = "com.davinci.tuagencia://login-callback";
    public static final String AUTH_AUTHORIZE_ENDPOINT = SUPABASE_URL + "/auth/v1/authorize";
    public static final String AUTH_USER_ENDPOINT = SUPABASE_URL + "/auth/v1/user";

    private SupabaseConfig() {
    }

    public static String getGoogleOAuthUrl() {
        return AUTH_AUTHORIZE_ENDPOINT
                + "?provider=google"
                + "&redirect_to=" + android.net.Uri.encode(OAUTH_REDIRECT_URI)
                + "&prompt=select_account";
    }

    public static boolean isConfigured() {
        return SUPABASE_URL != null && !SUPABASE_URL.trim().isEmpty()
                && SUPABASE_PUBLISHABLE_KEY != null && !SUPABASE_PUBLISHABLE_KEY.trim().isEmpty();
    }

    public static boolean isCloudUrl(String path) {
        if (path == null) return false;
        String trimmed = path.trim().toLowerCase();
        return trimmed.startsWith("http://") || trimmed.startsWith("https://");
    }
}
