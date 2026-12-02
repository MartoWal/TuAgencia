package com.davinci.tuagencia.ui.appointment;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.AppointmentDAO;
import com.davinci.tuagencia.model.Appointment;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Adaptador de RecyclerView para mostrar turnos y visitas programadas (Clases 03 y 08).
 * Soporta vistas diferenciadas para Clientes y Concesionarias, con acciones rápidas
 * de confirmación, cancelación con motivo, llamada telefónica y apertura en Google Maps.
 */
public class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.ViewHolder> {

    public interface OnAppointmentActionListener {
        void onConfirm(Appointment appointment);
        void onCancel(Appointment appointment);
        void onCall(Appointment appointment);
        void onViewMap(Appointment appointment);
        void onRateAgency(Appointment appointment);
        void onItemClick(Appointment appointment);
    }

    private final Context context;
    private final List<Appointment> list;
    private final boolean isAgencyView;
    private final OnAppointmentActionListener listener;
    private Map<Integer, Float> userRatingsByAgency = new HashMap<>();

    public AppointmentAdapter(Context context, List<Appointment> list, boolean isAgencyView, OnAppointmentActionListener listener) {
        this.context = context;
        this.list = list != null ? list : new ArrayList<>();
        this.isAgencyView = isAgencyView;
        this.listener = listener;
    }

    public void setUserRatingsByAgency(Map<Integer, Float> ratingsMap) {
        this.userRatingsByAgency = ratingsMap != null ? new HashMap<>(ratingsMap) : new HashMap<>();
        notifyDataSetChanged();
    }

    public void updateList(List<Appointment> newList) {
        this.list.clear();
        if (newList != null) {
            this.list.addAll(newList);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_appointment_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Appointment app = list.get(position);
        if (app == null) return;

        // Fecha y Hora
        String fecha = app.getFecha() != null && !app.getFecha().isEmpty() ? app.getFecha() : "-";
        String hora = app.getHora() != null && !app.getHora().isEmpty() ? app.getHora() : "-";
        holder.tvDateTime.setText(String.format("%s · %s hs", fecha, hora));

        // Estado y Badge
        String status = app.getEstado() != null ? app.getEstado().toUpperCase() : Appointment.STATUS_PENDIENTE;
        holder.tvStatusBadge.setText(status);

        if (Appointment.STATUS_CONFIRMADO.equalsIgnoreCase(status)) {
            holder.tvStatusBadge.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_badge_new));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.text_on_primary));
        } else if (Appointment.STATUS_CANCELADO.equalsIgnoreCase(status)) {
            holder.tvStatusBadge.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_badge_used));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.error));
        } else {
            // PENDIENTE
            holder.tvStatusBadge.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_badge_both));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.text_on_primary));
        }

        // Motivo del turno
        holder.tvReason.setText(app.getMotivo() != null ? app.getMotivo() : "Visita comercial");

        // Datos del destinatario y contacto según rol
        if (isAgencyView) {
            // Vista de la Agencia: muestra datos del Cliente
            String clientName = app.getClientNombre() != null && !app.getClientNombre().isEmpty() ? app.getClientNombre() : "Cliente";
            holder.tvTarget.setText(String.format("Cliente: %s", clientName));

            holder.layoutAgencyAddress.setVisibility(View.GONE);

            // Teléfono del cliente
            if (app.getClientTelefono() != null && !app.getClientTelefono().isEmpty()) {
                holder.tvPhone.setText(app.getClientTelefono());
                holder.tvPhone.setVisibility(View.VISIBLE);
            } else {
                holder.tvPhone.setText("Sin teléfono");
            }

            // Email del cliente
            if (app.getClientEmail() != null && !app.getClientEmail().isEmpty()) {
                holder.tvEmail.setText(app.getClientEmail());
                holder.tvEmail.setVisibility(View.VISIBLE);
            } else {
                holder.tvEmail.setVisibility(View.GONE);
            }

            // Botón Ver en Maps: oculto para agencia
            holder.btnViewMap.setVisibility(View.GONE);

            // Botón Llamar: llama al cliente
            boolean hasClientPhone = app.getClientTelefono() != null && !app.getClientTelefono().isEmpty();
            holder.btnCall.setVisibility(hasClientPhone ? View.VISIBLE : View.GONE);
            holder.btnCall.setText("Llamar");

        } else {
            // Vista del Cliente: muestra datos de la Concesionaria
            String agencyName = app.getAgencyNombre() != null && !app.getAgencyNombre().isEmpty() ? app.getAgencyNombre() : "Concesionaria";
            holder.tvTarget.setText(String.format("Concesionaria: %s", agencyName));

            // Dirección física de la agencia
            if (app.getAgencyDireccion() != null && !app.getAgencyDireccion().isEmpty()) {
                holder.tvAgencyAddress.setText(app.getAgencyDireccion());
                holder.layoutAgencyAddress.setVisibility(View.VISIBLE);
            } else {
                holder.layoutAgencyAddress.setVisibility(View.GONE);
            }

            // Teléfono de la agencia
            String agencyPhone = app.getAgencyTelefono() != null && !app.getAgencyTelefono().isEmpty()
                    ? app.getAgencyTelefono() : "Consultar en agencia";
            holder.tvPhone.setText(agencyPhone);

            holder.tvEmail.setVisibility(View.GONE);

            // Botón Ver en Maps: visible para cliente
            holder.btnViewMap.setVisibility(View.VISIBLE);
            holder.btnViewMap.setOnClickListener(v -> {
                if (listener != null) listener.onViewMap(app);
            });

            // Botón Llamar: llama a la agencia
            boolean hasAgencyPhone = app.getAgencyTelefono() != null && !app.getAgencyTelefono().isEmpty();
            holder.btnCall.setVisibility(hasAgencyPhone ? View.VISIBLE : View.GONE);
            holder.btnCall.setText("Llamar Agencia");
        }

        // Notas / Comentarios
        if (app.getComentarios() != null && !app.getComentarios().isEmpty()) {
            holder.tvNotes.setText(String.format("Comentarios: %s", app.getComentarios()));
            holder.tvNotes.setVisibility(View.VISIBLE);
        } else {
            holder.tvNotes.setVisibility(View.GONE);
        }

        // Motivo de Cancelación
        boolean isCancelled = Appointment.STATUS_CANCELADO.equalsIgnoreCase(status);
        if (isCancelled && app.getMotivoCancelacion() != null && !app.getMotivoCancelacion().isEmpty()) {
            holder.tvCancelReason.setText(String.format("Cancelado: \"%s\"", app.getMotivoCancelacion()));
            holder.layoutCancelReason.setVisibility(View.VISIBLE);
        } else {
            holder.layoutCancelReason.setVisibility(View.GONE);
        }

        // Botón Confirmar (solo para la Agencia si está pendiente)
        boolean isPending = Appointment.STATUS_PENDIENTE.equalsIgnoreCase(status);
        holder.btnConfirm.setVisibility((isAgencyView && isPending) ? View.VISIBLE : View.GONE);
        holder.btnConfirm.setOnClickListener(v -> {
            if (listener != null) listener.onConfirm(app);
        });

        // Botón Calificar Concesionaria (solo para Clientes en turnos confirmados con fecha y hora pasadas)
        boolean isPastConfirmed = AppointmentDAO.isPastConfirmedAppointment(app);
        boolean canRate = !isAgencyView && isPastConfirmed;
        holder.btnRate.setVisibility(canRate ? View.VISIBLE : View.GONE);
        if (canRate) {
            Float existingRating = userRatingsByAgency.get(app.getAgencyId());
            if (existingRating != null && existingRating >= 1.0f) {
                holder.btnRate.setText(context.getString(R.string.btn_edit_rating_format, existingRating));
            } else {
                holder.btnRate.setText(R.string.btn_rate_agency);
            }
            holder.btnRate.setOnClickListener(v -> {
                if (listener != null) listener.onRateAgency(app);
            });
        }

        // Botón Cancelar (disponible si no está cancelado y aún no pasó siendo confirmado)
        holder.btnCancel.setVisibility((!isCancelled && !isPastConfirmed) ? View.VISIBLE : View.GONE);
        holder.btnCancel.setOnClickListener(v -> {
            if (listener != null) listener.onCancel(app);
        });

        // Botón Llamar
        holder.btnCall.setOnClickListener(v -> {
            if (listener != null) listener.onCall(app);
        });

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(app);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvDateTime, tvStatusBadge, tvReason, tvTarget;
        View layoutAgencyAddress;
        TextView tvAgencyAddress;
        TextView tvPhone, tvEmail, tvNotes;
        View layoutCancelReason;
        TextView tvCancelReason;
        MaterialButton btnViewMap, btnCall, btnCancel, btnRate, btnConfirm;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDateTime = itemView.findViewById(R.id.tvAppItemDateTime);
            tvStatusBadge = itemView.findViewById(R.id.tvAppItemStatusBadge);
            tvReason = itemView.findViewById(R.id.tvAppItemReason);
            tvTarget = itemView.findViewById(R.id.tvAppItemTarget);
            layoutAgencyAddress = itemView.findViewById(R.id.layoutAppItemAgencyAddress);
            tvAgencyAddress = itemView.findViewById(R.id.tvAppItemAgencyAddress);
            tvPhone = itemView.findViewById(R.id.tvAppItemPhone);
            tvEmail = itemView.findViewById(R.id.tvAppItemEmail);
            tvNotes = itemView.findViewById(R.id.tvAppItemNotes);
            layoutCancelReason = itemView.findViewById(R.id.layoutAppItemCancelReason);
            tvCancelReason = itemView.findViewById(R.id.tvAppItemCancelReason);
            btnViewMap = itemView.findViewById(R.id.btnAppItemViewMap);
            btnCall = itemView.findViewById(R.id.btnAppItemCall);
            btnCancel = itemView.findViewById(R.id.btnAppItemCancel);
            btnRate = itemView.findViewById(R.id.btnAppItemRate);
            btnConfirm = itemView.findViewById(R.id.btnAppItemConfirm);
        }
    }
}
