package com.davinci.tuagencia.util;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.widget.Toast;

import com.davinci.tuagencia.R;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Asistente de Geocodificación y Conexión con Google Maps (Clase 06 y Requerimiento TP).
 * Resuelve automáticamente las coordenadas a partir de la dirección, localidad y provincia,
 * evitando que el usuario deba ingresarlas a mano. Cuenta con diccionario de contingencia offline.
 */
public class GeoLocationHelper {

    // Diccionario de contingencia con coordenadas de las capitales y regiones de Argentina
    private static final Map<String, double[]> PROVINCE_COORDINATES = new HashMap<>();

    static {
        PROVINCE_COORDINATES.put("Ciudad Autónoma de Buenos Aires (CABA)", new double[]{-34.6037, -58.3816});
        PROVINCE_COORDINATES.put("Buenos Aires", new double[]{-34.9214, -57.9545});
        PROVINCE_COORDINATES.put("Catamarca", new double[]{-28.4696, -65.7852});
        PROVINCE_COORDINATES.put("Chaco", new double[]{-27.4514, -58.9866});
        PROVINCE_COORDINATES.put("Chubut", new double[]{-43.3002, -65.1023});
        PROVINCE_COORDINATES.put("Córdoba", new double[]{-31.4201, -64.1888});
        PROVINCE_COORDINATES.put("Corrientes", new double[]{-27.4692, -58.8306});
        PROVINCE_COORDINATES.put("Entre Ríos", new double[]{-31.7319, -60.5238});
        PROVINCE_COORDINATES.put("Formosa", new double[]{-26.1775, -58.1781});
        PROVINCE_COORDINATES.put("Jujuy", new double[]{-24.1858, -65.2995});
        PROVINCE_COORDINATES.put("La Pampa", new double[]{-36.6167, -64.2833});
        PROVINCE_COORDINATES.put("La Rioja", new double[]{-29.4131, -66.8558});
        PROVINCE_COORDINATES.put("Mendoza", new double[]{-32.8895, -68.8458});
        PROVINCE_COORDINATES.put("Misiones", new double[]{-27.3621, -55.8969});
        PROVINCE_COORDINATES.put("Neuquén", new double[]{-38.9516, -68.0591});
        PROVINCE_COORDINATES.put("Río Negro", new double[]{-40.8135, -62.9967});
        PROVINCE_COORDINATES.put("Salta", new double[]{-24.7821, -65.4232});
        PROVINCE_COORDINATES.put("San Juan", new double[]{-31.5375, -68.5364});
        PROVINCE_COORDINATES.put("San Luis", new double[]{-33.2950, -66.3356});
        PROVINCE_COORDINATES.put("Santa Cruz", new double[]{-51.6226, -69.2181});
        PROVINCE_COORDINATES.put("Santa Fe", new double[]{-32.9587, -60.6930});
        PROVINCE_COORDINATES.put("Santiago del Estero", new double[]{-27.7951, -64.2615});
        PROVINCE_COORDINATES.put("Tierra del Fuego", new double[]{-54.8019, -68.3030});
        PROVINCE_COORDINATES.put("Tucumán", new double[]{-26.8083, -65.2176});
    }

    /**
     * Resuelve latitud y longitud automáticamente usando Geocoder en segundo plano,
     * o recurre a las coordenadas provinciales si no hay conexión a internet disponible.
     */
    public static double[] resolveCoordinates(Context context, String address, String city, String province) {
        double lat = 0.0;
        double lng = 0.0;

        if (Geocoder.isPresent()) {
            try {
                Geocoder geocoder = new Geocoder(context, new Locale("es", "AR"));
                String query = address + ", " + city + ", " + province + ", Argentina";
                List<Address> results = geocoder.getFromLocationName(query, 1);
                if (results != null && !results.isEmpty()) {
                    Address loc = results.get(0);
                    lat = loc.getLatitude();
                    lng = loc.getLongitude();
                    return new double[]{lat, lng};
                }
            } catch (Exception ignored) {
                // Falla de red o emulador sin servicios de geocodificación
            }
        }

        // Si falló Geocoder, usamos la contingencia provincial
        double[] fallback = PROVINCE_COORDINATES.get(province);
        if (fallback != null) {
            lat = fallback[0];
            lng = fallback[1];
        } else {
            // Coordenadas por defecto (Centro de Argentina / Obelisco de Buenos Aires)
            lat = -34.6037;
            lng = -58.3816;
        }

        return new double[]{lat, lng};
    }

    /**
     * Abre nativamente la aplicación de Google Maps en el celular (o navegador como fallback)
     * fijando el marcador con el nombre de la concesionaria (Clase 06: Intent Implícito).
     */
    public static void openGoogleMaps(Context context, String agencyName, String address, String city, String province, double lat, double lng) {
        try {
            String fullQuery = agencyName + ", " + address + ", " + city + ", " + province;
            Uri gmmIntentUri;

            if (lat != 0.0 && lng != 0.0) {
                // Pin con coordenadas exactas y etiqueta con el nombre de la agencia
                gmmIntentUri = Uri.parse("geo:" + lat + "," + lng + "?q=" + Uri.encode(lat + "," + lng + "(" + agencyName + ")"));
            } else {
                // Pin por consulta de dirección textual
                gmmIntentUri = Uri.parse("geo:0,0?q=" + Uri.encode(fullQuery + ", Argentina"));
            }

            Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
            mapIntent.setPackage("com.google.android.apps.maps");

            // Si Maps no puede resolver el intent directamente, abrimos mediante selector o web
            if (mapIntent.resolveActivity(context.getPackageManager()) == null) {
                mapIntent.setPackage(null);
            }

            context.startActivity(mapIntent);
        } catch (ActivityNotFoundException e) {
            // Fallback directo a navegador web en caso de emuladores que no tengan app de mapas
            String webUrl = "https://www.google.com/maps/search/?api=1&query=" + Uri.encode(agencyName + " " + address + " " + city + " " + province);
            Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(webUrl));
            context.startActivity(webIntent);
        } catch (Exception e) {
            Toast.makeText(context, context.getString(R.string.maps_error), Toast.LENGTH_SHORT).show();
        }
    }
}
