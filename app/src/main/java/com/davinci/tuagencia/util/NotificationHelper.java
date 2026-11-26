package com.davinci.tuagencia.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.model.Appointment;
import com.davinci.tuagencia.ui.appointment.AppointmentsActivity;

/**
 * Helper para gestión de Notificaciones locales del sistema (Clase 06 / Android Notificaciones).
 * Emite alertas al dueño de la agencia cuando un cliente agenda una visita.
 */
public class NotificationHelper {

    public static final String CHANNEL_ID = "turnos_channel";
    public static final String CHANNEL_NAME = "Turnos y Visitas Programadas";
    public static final String CHANNEL_DESC = "Notificaciones de turnos agendados en las concesionarias";

    public static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(CHANNEL_DESC);
            channel.enableVibration(true);

            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Envía una notificación local notificando el nuevo turno programado.
     */
    public static void sendAppointmentNotification(Context context, Appointment appointment, String agencyName) {
        createNotificationChannel(context);

        Intent intent = new Intent(context, AppointmentsActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                (int) System.currentTimeMillis(),
                intent,
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                        ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                        : PendingIntent.FLAG_UPDATE_CURRENT
        );

        String title = "¡Nuevo Turno en " + agencyName + "!";
        String content = appointment.getClientNombre() + " agendó visita para el "
                + appointment.getFecha() + " a las " + appointment.getHora() + " hs.";

        StringBuilder bigText = new StringBuilder();
        bigText.append("Motivo: ").append(appointment.getMotivo());
        if (appointment.getClientTelefono() != null && !appointment.getClientTelefono().isEmpty()) {
            bigText.append("\nContacto: ").append(appointment.getClientTelefono());
        }
        if (appointment.getComentarios() != null && !appointment.getComentarios().isEmpty()) {
            bigText.append("\nDetalles: ").append(appointment.getComentarios());
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_car)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(bigText.toString()))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        try {
            NotificationManagerCompat managerCompat = NotificationManagerCompat.from(context);
            if (managerCompat.areNotificationsEnabled()) {
                managerCompat.notify((int) System.currentTimeMillis(), builder.build());
            }
        } catch (Throwable t) {
            // Manejo seguro en todas las versiones de Android si los permisos están revocados o no disponibles
            android.util.Log.w("NotificationHelper", "No se pudo emitir la notificación: " + t.getMessage());
        }
    }
}
