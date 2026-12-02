package com.davinci.tuagencia.ui.compare;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.AgencyDAO;
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.GeoLocationHelper;
import com.davinci.tuagencia.util.SessionManager;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Módulo Comparador de Concesionarias (Requerimiento especial del Trabajo Práctico).
 * Permite seleccionar dos concesionarias de Argentina y contrastar lado a lado
 * sus marcas, flota, ubicación, reputación y acceso a Google Maps.
 */
public class CompareAgenciesActivity extends AppCompatActivity {

    private Toolbar toolbar;
    private Spinner spinnerCompare1, spinnerCompare2;
    private TextView tvSameWarning;
    private TextView tvName1, tvName2, tvLoc1, tvLoc2, tvBrands1, tvBrands2;
    private TextView tvFleet1, tvFleet2, tvRating1, tvRating2;
    private MaterialButton btnMap1, btnMap2;

    private AgencyDAO agencyDAO;
    private List<Agency> allAgencies = new ArrayList<>();
    private Agency selectedAgency1 = null;
    private Agency selectedAgency2 = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (new SessionManager(this).isAgency()) {
            Toast.makeText(this, getString(R.string.compare_restricted_for_agency), Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_compare_agencies);

        agencyDAO = new AgencyDAO(this);

        initViews();
        setupToolbar();
        loadAgenciesForComparison();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarCompare);
        spinnerCompare1 = findViewById(R.id.spinnerCompare1);
        spinnerCompare2 = findViewById(R.id.spinnerCompare2);
        tvSameWarning = findViewById(R.id.tvCompareSameWarning);

        tvName1 = findViewById(R.id.tvCompareName1);
        tvName2 = findViewById(R.id.tvCompareName2);
        tvLoc1 = findViewById(R.id.tvCompareLocation1);
        tvLoc2 = findViewById(R.id.tvCompareLocation2);
        tvBrands1 = findViewById(R.id.tvCompareBrands1);
        tvBrands2 = findViewById(R.id.tvCompareBrands2);
        tvFleet1 = findViewById(R.id.tvCompareFleet1);
        tvFleet2 = findViewById(R.id.tvCompareFleet2);
        tvRating1 = findViewById(R.id.tvCompareRating1);
        tvRating2 = findViewById(R.id.tvCompareRating2);

        btnMap1 = findViewById(R.id.btnCompareMap1);
        btnMap2 = findViewById(R.id.btnCompareMap2);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
    }

    private void loadAgenciesForComparison() {
        AppExecutors.getInstance().diskIO().execute(() -> {
            allAgencies = agencyDAO.getAll();

            AppExecutors.getInstance().mainThread().post(() -> {
                if (allAgencies.size() < 2) {
                    Toast.makeText(this, getString(R.string.compare_empty_state), Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }

                setupSpinners();
            });
        });
    }

    private void setupSpinners() {
        List<String> names = new ArrayList<>();
        for (Agency a : allAgencies) {
            names.add(a.getNombre() + " (" + a.getCiudad() + ")");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        spinnerCompare1.setAdapter(adapter);
        spinnerCompare2.setAdapter(adapter);

        // Pre-seleccionar la primera y la segunda concesionaria por defecto
        spinnerCompare1.setSelection(0);
        spinnerCompare2.setSelection(1);

        spinnerCompare1.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedAgency1 = allAgencies.get(position);
                updateComparisonUI();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        spinnerCompare2.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedAgency2 = allAgencies.get(position);
                updateComparisonUI();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        // Botones directos a Google Maps (Clase 06)
        btnMap1.setOnClickListener(v -> {
            if (selectedAgency1 != null) {
                GeoLocationHelper.openGoogleMaps(
                        this,
                        selectedAgency1.getNombre(),
                        selectedAgency1.getDireccion(),
                        selectedAgency1.getCiudad(),
                        selectedAgency1.getProvincia(),
                        selectedAgency1.getLatitud(),
                        selectedAgency1.getLongitud()
                );
            }
        });

        btnMap2.setOnClickListener(v -> {
            if (selectedAgency2 != null) {
                GeoLocationHelper.openGoogleMaps(
                        this,
                        selectedAgency2.getNombre(),
                        selectedAgency2.getDireccion(),
                        selectedAgency2.getCiudad(),
                        selectedAgency2.getProvincia(),
                        selectedAgency2.getLatitud(),
                        selectedAgency2.getLongitud()
                );
            }
        });
    }

    private void updateComparisonUI() {
        if (selectedAgency1 == null || selectedAgency2 == null) return;

        // Validar si ambas selecciones son la misma concesionaria
        if (selectedAgency1.getId() == selectedAgency2.getId()) {
            tvSameWarning.setVisibility(View.VISIBLE);
        } else {
            tvSameWarning.setVisibility(View.GONE);
        }

        // Columna 1
        tvName1.setText(selectedAgency1.getNombre());
        tvLoc1.setText(String.format("%s\n%s, %s", selectedAgency1.getDireccion(), selectedAgency1.getCiudad(), selectedAgency1.getProvincia()));
        tvBrands1.setText(selectedAgency1.getMarcas());
        tvFleet1.setText(selectedAgency1.getTipoVehiculos());
        if (selectedAgency1.getCalificacion() <= 0f) {
            tvRating1.setText(R.string.rating_unrated);
        } else {
            tvRating1.setText(String.format(Locale.getDefault(), "★ %.1f / 5.0", selectedAgency1.getCalificacion()));
        }

        // Columna 2
        tvName2.setText(selectedAgency2.getNombre());
        tvLoc2.setText(String.format("%s\n%s, %s", selectedAgency2.getDireccion(), selectedAgency2.getCiudad(), selectedAgency2.getProvincia()));
        tvBrands2.setText(selectedAgency2.getMarcas());
        tvFleet2.setText(selectedAgency2.getTipoVehiculos());
        if (selectedAgency2.getCalificacion() <= 0f) {
            tvRating2.setText(R.string.rating_unrated);
        } else {
            tvRating2.setText(String.format(Locale.getDefault(), "★ %.1f / 5.0", selectedAgency2.getCalificacion()));
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
