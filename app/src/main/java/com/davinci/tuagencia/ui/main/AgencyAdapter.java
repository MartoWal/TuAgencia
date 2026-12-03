package com.davinci.tuagencia.ui.main;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;
import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.SupabaseConfig;
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.util.GeoLocationHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Adaptador Scrollytelling Full-Story para el catálogo de concesionarias.
 * Renderiza cada agencia como una portada editorial de showroom con foto hero
 * del stock en la nube (o monograma metálico), chips individuales por marca,
 * contador de stock, ubicación y soporte para Parallax 60 FPS en el scroll.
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
        int total = agencyList.size();

        // Resetear transformaciones de Parallax al reciclar la vista
        holder.itemView.setScaleX(1f);
        holder.itemView.setScaleY(1f);
        holder.itemView.setAlpha(1f);
        holder.ivHeroPhoto.setTranslationY(0f);
        holder.tvWatermark.setTranslationY(0f);
        holder.layoutEditorialContent.setTranslationY(0f);

        // 1. Índice de capítulo Scrollytelling (ej. 01 / 06)
        holder.tvStoryIndex.setText(String.format(Locale.getDefault(), "%02d / %02d", position + 1, total));

        // 2. Nombre, ubicación y calificación
        holder.tvAgencyName.setText(agency.getNombre());
        holder.tvLocation.setText(String.format("%s · %s", agency.getCiudad(), agency.getProvincia()));

        if (agency.getCalificacion() <= 0f) {
            holder.tvRating.setText(R.string.rating_unrated_short);
        } else {
            holder.tvRating.setText(String.format(Locale.getDefault(), "%.1f", agency.getCalificacion()));
        }

        // 3. Badge de Flota (0km / Usados / Ambos)
        String tipo = agency.getTipoVehiculos();
        if (tipo != null && tipo.contains("0km") && !tipo.contains("Usados")) {
            holder.tvFleetType.setText(R.string.badge_0km);
            holder.tvFleetType.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_badge_new));
            holder.tvFleetType.setTextColor(ContextCompat.getColor(context, R.color.badge_new_car_text));
        } else if (tipo != null && tipo.contains("Usados") && !tipo.contains("0km")) {
            holder.tvFleetType.setText(R.string.badge_used);
            holder.tvFleetType.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_badge_used));
            holder.tvFleetType.setTextColor(ContextCompat.getColor(context, R.color.badge_used_car_text));
        } else {
            holder.tvFleetType.setText(R.string.badge_both);
            holder.tvFleetType.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_badge_both));
            holder.tvFleetType.setTextColor(ContextCompat.getColor(context, R.color.badge_both_text));
        }

        // 4. Foto Hero del Stock (Supabase o local) + Monograma fallback
        holder.tvWatermark.setText(buildMonogram(agency.getNombre()));
        String cover = agency.getCoverImageUrl();
        boolean hasPhoto = false;

        if (cover != null && !cover.trim().isEmpty()) {
            if (SupabaseConfig.isCloudUrl(cover)) {
                hasPhoto = true;
                holder.ivHeroPhoto.setVisibility(View.VISIBLE);
                holder.tvWatermark.setVisibility(View.GONE);
                Glide.with(context)
                        .load(cover)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                        .transition(DrawableTransitionOptions.withCrossFade(250))
                        .into(holder.ivHeroPhoto);
            } else {
                File f = new File(cover);
                if (f.exists()) {
                    hasPhoto = true;
                    holder.ivHeroPhoto.setVisibility(View.VISIBLE);
                    holder.tvWatermark.setVisibility(View.GONE);
                    Glide.with(context)
                            .load(f)
                            .diskCacheStrategy(DiskCacheStrategy.ALL)
                            .centerCrop()
                            .transition(DrawableTransitionOptions.withCrossFade(250))
                            .into(holder.ivHeroPhoto);
                }
            }
        }

        if (!hasPhoto) {
            Glide.with(context).clear(holder.ivHeroPhoto);
            holder.ivHeroPhoto.setVisibility(View.GONE);
            holder.tvWatermark.setVisibility(View.VISIBLE);
        }

        // 5. Chips individuales por cada Marca Oficial
        populateBrandChips(holder.layoutBrandChips, agency.getMarcas());

        // 6. Contador de stock
        int stockCount = agency.getCantidadVehiculos();
        if (stockCount == 1) {
            holder.tvStockSummary.setText(R.string.scrolly_stock_count_single);
        } else if (stockCount > 1) {
            holder.tvStockSummary.setText(context.getString(R.string.scrolly_stock_count_plural, stockCount));
        } else {
            holder.tvStockSummary.setText(R.string.scrolly_verified_dealer);
        }

        // 7. Acciones (Explorar Agencia y Google Maps)
        View.OnClickListener openDetailListener = v -> {
            if (clickListener != null) {
                clickListener.onAgencyClick(agency);
            }
        };
        holder.cardView.setOnClickListener(openDetailListener);
        holder.btnExplore.setOnClickListener(openDetailListener);

        holder.btnOpenMap.setOnClickListener(v -> GeoLocationHelper.openGoogleMaps(
                context,
                agency.getNombre(),
                agency.getDireccion(),
                agency.getCiudad(),
                agency.getProvincia(),
                agency.getLatitud(),
                agency.getLongitud()
        ));
    }

    private void populateBrandChips(LinearLayout container, String marcasCsv) {
        container.removeAllViews();
        if (marcasCsv == null || marcasCsv.trim().isEmpty()) return;

        float density = context.getResources().getDisplayMetrics().density;
        int padH = (int) (12 * density);
        int padV = (int) (5 * density);
        int marginEnd = (int) (6 * density);

        String[] brands = marcasCsv.split(",");
        for (String raw : brands) {
            String brand = raw.trim();
            if (brand.isEmpty()) continue;

            TextView chip = new TextView(context);
            chip.setText(brand);
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            chip.setTextColor(ContextCompat.getColor(context, R.color.text_primary));
            chip.setBackground(ContextCompat.getDrawable(context, R.drawable.bg_brand_chip_dark));
            chip.setPadding(padH, padV, padH, padV);
            chip.setAllCaps(false);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd(marginEnd);
            chip.setLayoutParams(lp);
            container.addView(chip);
        }
    }

    private String buildMonogram(String name) {
        if (name == null || name.trim().isEmpty()) return "TA";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    @Override
    public int getItemCount() {
        return agencyList.size();
    }

    public static class AgencyViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        public ImageView ivHeroPhoto;
        public TextView tvWatermark;
        public LinearLayout layoutEditorialContent;
        TextView tvStoryIndex, tvAgencyName, tvLocation, tvRating, tvFleetType, tvStockSummary;
        LinearLayout layoutBrandChips;
        MaterialButton btnExplore, btnOpenMap;

        public AgencyViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardAgencyItem);
            ivHeroPhoto = itemView.findViewById(R.id.ivCardHeroPhoto);
            tvWatermark = itemView.findViewById(R.id.tvCardWatermark);
            layoutEditorialContent = itemView.findViewById(R.id.layoutCardEditorialContent);
            tvStoryIndex = itemView.findViewById(R.id.tvCardStoryIndex);
            tvAgencyName = itemView.findViewById(R.id.tvCardAgencyName);
            tvLocation = itemView.findViewById(R.id.tvCardLocation);
            tvRating = itemView.findViewById(R.id.tvCardRating);
            tvFleetType = itemView.findViewById(R.id.tvCardFleetType);
            tvStockSummary = itemView.findViewById(R.id.tvCardStockSummary);
            layoutBrandChips = itemView.findViewById(R.id.layoutCardBrandChips);
            btnExplore = itemView.findViewById(R.id.btnCardExplore);
            btnOpenMap = itemView.findViewById(R.id.btnCardOpenMap);
        }
    }
}
