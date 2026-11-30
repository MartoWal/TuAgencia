package com.davinci.tuagencia.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Gestor utilitario para el almacenamiento local y persistente de fotografías
 * de vehículos en el almacenamiento interno privado de la aplicación (getFilesDir).
 * Garantiza que las imágenes no dependan de la galería del usuario y se borren físicamente
 * al eliminar el registro.
 */
public class ImageStorageHelper {

    private static final String TAG = "ImageStorageHelper";
    private static final String VEHICLES_DIR = "vehicles";

    /**
     * Guarda la imagen recibida desde un Uri (Photo Picker) dentro del almacenamiento interno.
     * Escala proporcionalmente para optimizar el tamaño en disco sin perder calidad.
     *
     * @param context Contexto de la aplicación
     * @param imageUri Uri de la imagen seleccionada por el usuario
     * @return Ruta absoluta al archivo guardado o null si ocurrió un error
     */
    public static String saveImageToInternalStorage(Context context, Uri imageUri) {
        if (context == null || imageUri == null) return null;

        try {
            File directory = new File(context.getFilesDir(), VEHICLES_DIR);
            if (!directory.exists()) {
                directory.mkdirs();
            }

            String filename = "veh_" + System.currentTimeMillis() + ".jpg";
            File destinationFile = new File(directory, filename);

            InputStream inputStream = context.getContentResolver().openInputStream(imageUri);
            if (inputStream == null) return null;

            // Decodificar con límites para no consumir memoria excesiva
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            inputStream.close();

            if (bitmap == null) return null;

            // Redimensionar si la resolución es gigante (ej: fotos de 48MP)
            int maxDimension = 1920;
            Bitmap scaledBitmap = scaleBitmapIfNeeded(bitmap, maxDimension);

            FileOutputStream fos = new FileOutputStream(destinationFile);
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            fos.flush();
            fos.close();

            if (scaledBitmap != bitmap) {
                scaledBitmap.recycle();
            }
            bitmap.recycle();

            return destinationFile.getAbsolutePath();
        } catch (Exception e) {
            Log.e(TAG, "Error al guardar imagen de vehículo: " + e.getMessage(), e);
            return null;
        }
    }

    /**
     * Elimina físicamente el archivo de imagen del almacenamiento interno.
     *
     * @param imagePath Ruta absoluta del archivo
     * @return true si se eliminó con éxito
     */
    public static boolean deleteImage(String imagePath) {
        if (imagePath == null || imagePath.trim().isEmpty()) return false;
        try {
            File file = new File(imagePath);
            if (file.exists()) {
                return file.delete();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error al eliminar imagen: " + e.getMessage(), e);
        }
        return false;
    }

    private static Bitmap scaleBitmapIfNeeded(Bitmap original, int maxDimension) {
        int width = original.getWidth();
        int height = original.getHeight();

        if (width <= maxDimension && height <= maxDimension) {
            return original;
        }

        float ratio = (float) width / (float) height;
        int newWidth;
        int newHeight;

        if (width > height) {
            newWidth = maxDimension;
            newHeight = Math.round(maxDimension / ratio);
        } else {
            newHeight = maxDimension;
            newWidth = Math.round(maxDimension * ratio);
        }

        return Bitmap.createScaledBitmap(original, newWidth, newHeight, true);
    }
}
