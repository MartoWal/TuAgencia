package com.davinci.tuagencia.ui.main;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.util.GeoLocationHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adaptador de RecyclerView con patrón ViewHolder (Clase 08).
 * Renderiza eficientemente las tarjetas de concesionarias en el catálogo.
 */
public class AgencyAdapter extends RecyclerView.Adapter<AgencyAdapter.AgencyViewHolder> {

    public interface OnAgencyClickListener {
        void onAgencyClick(Agency agency);
    }

    private final Context context;
    private List<Agency> agencyList;
    private final OnAgencyClickListener clickListener;

    public AgencyAdapter(Context context, List<Agency> agencyList, OnAgencyClickListener clickListener) {
        this.context = context;
        this.agencyList = (agencyList != null) ? agencyList : new ArrayList<>();
        this.clickListener = clickListener;
    }

    public void updateList(List<Agency> newList) {
        this.agencyList = (newList != null) ? newList : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AgencyViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_agency_card, parent, false);
        return new AgencyViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AgencyViewHolder holder, int position) {
        Agency agency = agencyList.get(position);

        holder.tvAgencyName.setText(agency.getNombre());
        holder.tvLocation.setText(String.format("%s, %s", agency.getCiudad(), agency.getProvincia()));
        holder.tvBrands.setText(context.getString(R.string.selected_brands_prefix, agency.getMarcas()));
        if (agency.getCalificacion() <= 0f) {
            holder.tvRating.setText(R.string.rating_unrated_short);
        } else {
            holder.tvRating.setText(String.format(Locale.getDefault(), "%.1f", agency.getCalificacion()));
        }

        // Configuración visual del Badge de Flota (0km / Usados / Ambos)
        String tipo = agency.getTipoVehiculos();
        holder.tvFleetType.setText(tipo);

        if (tipo != null && tipo.contains("0km") && !tipo.contains("Usados")) {
            holder.tvFleetType.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_badge_new));
            holder.tvFleetType.setTextColor(ContextCompat.getColor(context, R.color.badge_new_car_text));
        } else if (tipo != null && tipo.contains("Usados") && !tipo.contains("0km")) {
            holder.tvFleetType.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_badge_used));
            holder.tvFleetType.setTextColor(ContextCompat.getColor(context, R.color.badge_used_car_text));
        } else {
            holder.tvFleetType.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_badge_both));
            holder.tvFleetType.setTextColor(ContextCompat.getColor(context, R.color.badge_both_text));
        }

        // Clic en la tarjeta completa para ver el detalle
        holder.cardView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onAgencyClick(agency);
            }
        });

        // Clic directo en "Ver en Maps" (Intent Implícito Google Maps - Clase 06)
        holder.btnOpenMap.setOnClickListener(v -> {
            GeoLocationHelper.openGoogleMaps(
                    context,
                    agency.getNombre(),
                    agency.getDireccion(),
                    agency.getCiudad(),
                    agency.getProvincia(),
                    agency.getLatitud(),
                    agency.getLongitud()
            );
        });
    }

    @Override
    public int getItemCount() {
        return agencyList.size();
    }

    public static class AgencyViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        TextView tvAgencyName, tvLocation, tvBrands, tvRating, tvFleetType;
        MaterialButton btnOpenMap;

        public AgencyViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardAgencyItem);
            tvAgencyName = itemView.findViewById(R.id.tvCardAgencyName);
            tvLocation = itemView.findViewById(R.id.tvCardLocation);
            tvBrands = itemView.findViewById(R.id.tvCardBrands);
            tvRating = itemView.findViewById(R.id.tvCardRating);
            tvFleetType = itemView.findViewById(R.id.tvCardFleetType);
            btnOpenMap = itemView.findViewById(R.id.btnCardOpenMap);
        }
    }
}
