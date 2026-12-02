package com.davinci.tuagencia.ui.vehicle;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.SupabaseConfig;
import com.davinci.tuagencia.model.Vehicle;
import com.google.android.material.button.MaterialButton;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter para el listado de vehículos inspirado en MercadoLibre Autos:
 * Foto en primer plano, precio en grande, datos principales y scroll súper fluido.
 * Soporta dos modos:
 * - Modo Agencia: Gestión comercial (cambiar estado, editar, eliminar).
 * - Modo Cliente: Catálogo público con botón directo para solicitar turno por vehículo.
 */
public class VehicleAdapter extends RecyclerView.Adapter<VehicleAdapter.VehicleViewHolder> {

    public interface OnVehicleActionListener {
        void onEdit(Vehicle vehicle);
        void onDelete(Vehicle vehicle);
        void onChangeStatus(Vehicle vehicle, View anchorView);
        void onRequestAppointment(Vehicle vehicle);
        void onItemClick(Vehicle vehicle);
    }

    private final Context context;
    private final List<Vehicle> vehicleList = new ArrayList<>();
    private final OnVehicleActionListener listener;
    private boolean isClientMode = false;

    public VehicleAdapter(Context context, OnVehicleActionListener listener) {
        this.context = context;
        this.listener = listener;
        setHasStableIds(true);
    }

    public void setClientMode(boolean clientMode) {
        this.isClientMode = clientMode;
        notifyDataSetChanged();
    }

    public void setVehicles(List<Vehicle> list) {
        vehicleList.clear();
        if (list != null) {
            vehicleList.addAll(list);
        }
        notifyDataSetChanged();
    }

    @Override
    public long getItemId(int position) {
        return vehicleList.get(position).getId();
    }

    @NonNull
    @Override
    public VehicleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_vehicle_card, parent, false);
        return new VehicleViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VehicleViewHolder holder, int position) {
        Vehicle vehicle = vehicleList.get(position);
        holder.bind(vehicle);
    }

    @Override
    public int getItemCount() {
        return vehicleList.size();
    }

    class VehicleViewHolder extends RecyclerView.ViewHolder {

        private final ImageView ivPhoto;
        private final TextView tvConditionBadge;
        private final TextView tvStatusBadge;
        private final TextView tvPrice;
        private final TextView tvYearKm;
        private final TextView tvTitle;
        private final TextView tvSpecs;

        private final View layoutAgencyActions;
        private final MaterialButton btnChangeStatus;
        private final MaterialButton btnEdit;
        private final MaterialButton btnDelete;
        private final MaterialButton btnRequestAppointment;

        public VehicleViewHolder(@NonNull View itemView) {
            super(itemView);
            ivPhoto = itemView.findViewById(R.id.ivCardVehiclePhoto);
            tvConditionBadge = itemView.findViewById(R.id.tvCardConditionBadge);
            tvStatusBadge = itemView.findViewById(R.id.tvCardStatusBadge);
            tvPrice = itemView.findViewById(R.id.tvCardVehiclePrice);
            tvYearKm = itemView.findViewById(R.id.tvCardVehicleYearKm);
            tvTitle = itemView.findViewById(R.id.tvCardVehicleTitle);
            tvSpecs = itemView.findViewById(R.id.tvCardVehicleSpecs);

            layoutAgencyActions = itemView.findViewById(R.id.layoutAgencyActions);
            btnChangeStatus = itemView.findViewById(R.id.btnCardChangeStatus);
            btnEdit = itemView.findViewById(R.id.btnCardEditVehicle);
            btnDelete = itemView.findViewById(R.id.btnCardDeleteVehicle);
            btnRequestAppointment = itemView.findViewById(R.id.btnCardRequestAppointment);
        }

        public void bind(Vehicle vehicle) {
            // 1. Datos Principales (Estilo MercadoLibre Autos)
            tvPrice.setText(vehicle.getFormattedPrice());
            tvTitle.setText(vehicle.getFullTitle());

            // Año y Kilometraje
            String yearKmText = vehicle.getYear() + " · " + vehicle.getFormattedMileage();
            tvYearKm.setText(yearKmText);

            // Especificaciones Técnicas secundarias
            StringBuilder specs = new StringBuilder();
            specs.append(vehicle.getTransmission());
            if (vehicle.getFuelType() != null && !vehicle.getFuelType().isEmpty()) {
                specs.append(" · ").append(vehicle.getFuelType());
            }
            if (vehicle.getColor() != null && !vehicle.getColor().trim().isEmpty()) {
                specs.append(" · ").append(vehicle.getColor());
            }
            tvSpecs.setText(specs.toString());

            // 2. Badges sobre la foto
            if (vehicle.isZeroKm()) {
                tvConditionBadge.setText(R.string.cond_0km);
                tvConditionBadge.setBackgroundResource(R.drawable.bg_badge_new);
                tvConditionBadge.setTextColor(context.getColor(R.color.badge_new_car_text));
            } else {
                tvConditionBadge.setText(context.getString(R.string.cond_usado));
                tvConditionBadge.setBackgroundResource(R.drawable.bg_badge_used);
                tvConditionBadge.setTextColor(context.getColor(R.color.text_primary));
            }

            String status = vehicle.getStatus();
            if (Vehicle.STATUS_RESERVADO.equalsIgnoreCase(status)) {
                tvStatusBadge.setText(R.string.status_reservado);
                tvStatusBadge.setBackgroundColor(Color.parseColor("#FEF3C7"));
                tvStatusBadge.setTextColor(Color.parseColor("#92400E"));
                tvStatusBadge.setVisibility(View.VISIBLE);
            } else if (Vehicle.STATUS_PAUSADO.equalsIgnoreCase(status)) {
                tvStatusBadge.setText(R.string.status_pausado);
                tvStatusBadge.setBackgroundColor(Color.parseColor("#F3F4F6"));
                tvStatusBadge.setTextColor(Color.parseColor("#4B5563"));
                tvStatusBadge.setVisibility(View.VISIBLE);
            } else if (Vehicle.STATUS_VENDIDO.equalsIgnoreCase(status)) {
                tvStatusBadge.setText(R.string.status_vendido);
                tvStatusBadge.setBackgroundColor(Color.parseColor("#FEE2E2"));
                tvStatusBadge.setTextColor(Color.parseColor("#991B1B"));
                tvStatusBadge.setVisibility(View.VISIBLE);
            } else {
                // Disponible
                if (isClientMode) {
                    tvStatusBadge.setVisibility(View.GONE);
                } else {
                    tvStatusBadge.setText(R.string.status_disponible);
                    tvStatusBadge.setBackgroundColor(Color.parseColor("#DCFCE7"));
                    tvStatusBadge.setTextColor(Color.parseColor("#166534"));
                    tvStatusBadge.setVisibility(View.VISIBLE);
                }
            }

            // 3. Carga de Foto de Alta Velocidad con Glide y Caché (soporta URL en la nube y archivo local)
            String photoPath = vehicle.getImagePath();
            if (photoPath != null && !photoPath.trim().isEmpty()) {
                if (SupabaseConfig.isCloudUrl(photoPath)) {
                    Glide.with(context)
                            .load(photoPath)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .centerCrop()
                            .placeholder(R.drawable.ic_car)
                            .error(R.drawable.ic_car)
                            .transition(DrawableTransitionOptions.withCrossFade(200))
                            .into(ivPhoto);
                } else {
                    File imgFile = new File(photoPath);
                    if (imgFile.exists()) {
                        Glide.with(context)
                                .load(imgFile)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .centerCrop()
                                .placeholder(R.drawable.ic_car)
                                .error(R.drawable.ic_car)
                                .transition(DrawableTransitionOptions.withCrossFade(200))
                                .into(ivPhoto);
                    } else {
                        ivPhoto.setImageResource(R.drawable.ic_car);
                    }
                }
            } else {
                ivPhoto.setImageResource(R.drawable.ic_car);
            }

            // 4. Visibilidad de acciones según el Rol
            if (isClientMode) {
                layoutAgencyActions.setVisibility(View.GONE);
                btnRequestAppointment.setVisibility(View.VISIBLE);
                btnRequestAppointment.setEnabled(vehicle.isAvailable());
                if (!vehicle.isAvailable()) {
                    btnRequestAppointment.setText("Vehículo no disponible");
                } else {
                    btnRequestAppointment.setText(R.string.btn_schedule_appointment_for_car);
                }
            } else {
                layoutAgencyActions.setVisibility(View.VISIBLE);
                btnRequestAppointment.setVisibility(View.GONE);
                btnChangeStatus.setText(status + " ▼");
            }

            // 5. Listeners
            itemView.setOnClickListener(v -> {
                if (listener != null) listener.onItemClick(vehicle);
            });

            btnEdit.setOnClickListener(v -> {
                if (listener != null) listener.onEdit(vehicle);
            });

            btnDelete.setOnClickListener(v -> {
                if (listener != null) listener.onDelete(vehicle);
            });

            btnChangeStatus.setOnClickListener(v -> {
                if (listener != null) listener.onChangeStatus(vehicle, btnChangeStatus);
            });

            btnRequestAppointment.setOnClickListener(v -> {
                if (listener != null) listener.onRequestAppointment(vehicle);
            });
        }
    }
}
