package com.davinci.tuagencia.ui.main;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SnapHelper;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.AgencyDAO;
import com.davinci.tuagencia.data.AppointmentDAO;
import com.davinci.tuagencia.data.VehicleDAO;
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.ui.agency.AddEditAgencyActivity;
import com.davinci.tuagencia.ui.agency.DetailAgencyActivity;
import com.davinci.tuagencia.ui.appointment.AppointmentsActivity;
import com.davinci.tuagencia.ui.auth.LoginActivity;
import com.davinci.tuagencia.ui.compare.CompareAgenciesActivity;
import com.davinci.tuagencia.ui.profile.UserProfileActivity;
import com.davinci.tuagencia.ui.vehicle.AgencyStockActivity;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.GeoLocationHelper;
import com.davinci.tuagencia.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pantalla Principal de la aplicación.
 * Diferenciada estrictamente por roles:
 * - Rol Agencia: Panel administrativo exclusivo para gestión de su perfil, datos de contacto
 *   y métricas de turnos de visita (sin acceso a catálogo de competidores ni buscadores).
 * - Rol Particular / Cliente: Catálogo de búsqueda, filtros, comparador y solicitud de turnos.
 * - Rol Administrador: Catálogo completo con altas, bajas, modificaciones y supervisión general.
 */
public class MainActivity extends AppCompatActivity {

    private Toolbar toolbar;
    private TextView tvToolbarUserGreeting;

    // Elementos del Catálogo (Clientes y Admin)
    private View layoutSearchAndFilters;
    private View layoutCatalogContainer;
    private EditText etSearchQuery;
    private ImageView ivClearSearch;
    private Spinner spinnerFilterProvince, spinnerFilterBrand;
    private TextView tvAgenciesCount, tvEmptyState;
    private RecyclerView rvAgencies;
    private LinearLayout layoutEmptyState;

    // Elementos del Panel Administrativo de Concesionaria (Rol Agencia)
    private NestedScrollView layoutAgencyDashboard;
    private View layoutDashContent;
    private View layoutDashEmptyAgency;
    private TextView tvDashAgencyName, tvDashFleetBadge, tvDashRating;
    private TextView tvDashKpiTotalTurnos, tvDashKpiPendingTurnos;
    private MaterialButton btnDashManageAppointments;
    private TextView tvDashKpiTotalStock, tvDashKpiAvailableStock;
    private MaterialCardView cardDashKpiTotalStock, cardDashKpiAvailableStock;
    private MaterialButton btnDashManageStock;
    private TextView tvDashAddress, tvDashPhone, tvDashWeb, tvDashBrands, tvDashCuit;
    private View layoutDashWeb;
    private MaterialButton btnDashMap, btnDashCall, btnDashWeb, btnDashEditAgency, btnDashManageProfile, btnDashRegisterAgency;

    // Componentes compartidos
    private ProgressBar pbLoading;
    private FloatingActionButton fabAddAgency;

    private AgencyDAO agencyDAO;
    private AppointmentDAO appointmentDAO;
    private VehicleDAO vehicleDAO;
    private AgencyAdapter agencyAdapter;
    private SessionManager sessionManager;
    private Agency myAgency = null;

    private String currentSearchTerm = "";
    private String currentProvinceFilter = "";
    private String currentBrandFilter = "";
    private boolean hasSyncedCloudVehiclesOnce = false;
    private SnapHelper scrollySnapHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        agencyDAO = new AgencyDAO(this);
        appointmentDAO = new AppointmentDAO(this);
        vehicleDAO = new VehicleDAO(this);
        sessionManager = new SessionManager(this);

        initViews();
        setupToolbar();
        applyRolePermissions();
        setupRecyclerView();
        setupFilters();
        setupListeners();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateUserGreeting();
        applyRolePermissions();
        loadData();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarMain);
        tvToolbarUserGreeting = findViewById(R.id.tvToolbarUserGreeting);

        // Catálogo
        layoutSearchAndFilters = findViewById(R.id.layoutSearchAndFilters);
        layoutCatalogContainer = findViewById(R.id.layoutCatalogContainer);
        etSearchQuery = findViewById(R.id.etSearchQuery);
        ivClearSearch = findViewById(R.id.ivClearSearch);
        spinnerFilterProvince = findViewById(R.id.spinnerFilterProvince);
        spinnerFilterBrand = findViewById(R.id.spinnerFilterBrand);
        tvAgenciesCount = findViewById(R.id.tvAgenciesCount);
        rvAgencies = findViewById(R.id.rvAgencies);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        tvEmptyState = findViewById(R.id.tvEmptyState);

        // Dashboard Agencia
        layoutAgencyDashboard = findViewById(R.id.layoutAgencyDashboard);
        layoutDashContent = findViewById(R.id.layoutDashContent);
        layoutDashEmptyAgency = findViewById(R.id.layoutDashEmptyAgency);
        tvDashAgencyName = findViewById(R.id.tvDashAgencyName);
        tvDashFleetBadge = findViewById(R.id.tvDashFleetBadge);
        tvDashRating = findViewById(R.id.tvDashRating);
        tvDashKpiTotalTurnos = findViewById(R.id.tvDashKpiTotalTurnos);
        tvDashKpiPendingTurnos = findViewById(R.id.tvDashKpiPendingTurnos);
        btnDashManageAppointments = findViewById(R.id.btnDashManageAppointments);

        // Stock y Catálogo de Vehículos
        tvDashKpiTotalStock = findViewById(R.id.tvDashKpiTotalStock);
        tvDashKpiAvailableStock = findViewById(R.id.tvDashKpiAvailableStock);
        cardDashKpiTotalStock = findViewById(R.id.cardDashKpiTotalStock);
        cardDashKpiAvailableStock = findViewById(R.id.cardDashKpiAvailableStock);
        btnDashManageStock = findViewById(R.id.btnDashManageStock);

        tvDashAddress = findViewById(R.id.tvDashAddress);
        tvDashPhone = findViewById(R.id.tvDashPhone);
        tvDashWeb = findViewById(R.id.tvDashWeb);
        layoutDashWeb = findViewById(R.id.layoutDashWeb);
        tvDashBrands = findViewById(R.id.tvDashBrands);
        tvDashCuit = findViewById(R.id.tvDashCuit);
        btnDashMap = findViewById(R.id.btnDashMap);
        btnDashCall = findViewById(R.id.btnDashCall);
        btnDashWeb = findViewById(R.id.btnDashWeb);
        btnDashEditAgency = findViewById(R.id.btnDashEditAgency);
        btnDashManageProfile = findViewById(R.id.btnDashManageProfile);
        btnDashRegisterAgency = findViewById(R.id.btnDashRegisterAgency);

        // Comunes
        pbLoading = findViewById(R.id.pbMainLoading);
        fabAddAgency = findViewById(R.id.fabAddAgency);
    }

    private void applyRolePermissions() {
        boolean isAgency = sessionManager.isAgency();
        boolean isAdmin = sessionManager.isAdmin();

        if (isAgency) {
            // El usuario Agencia NO ve buscador, filtros ni listado de competidores
            layoutSearchAndFilters.setVisibility(View.GONE);
            layoutCatalogContainer.setVisibility(View.GONE);
            layoutAgencyDashboard.setVisibility(View.VISIBLE);
            fabAddAgency.setVisibility(View.GONE);
        } else {
            // Clientes y Administradores ven el catálogo completo
            layoutSearchAndFilters.setVisibility(View.VISIBLE);
            layoutCatalogContainer.setVisibility(View.VISIBLE);
            layoutAgencyDashboard.setVisibility(View.GONE);
            fabAddAgency.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
        }

        invalidateOptionsMenu();
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        updateUserGreeting();
    }

    private void updateUserGreeting() {
        String userName = sessionManager.getUserName();
        if (tvToolbarUserGreeting != null) {
            if (!userName.isEmpty()) {
                tvToolbarUserGreeting.setText("Hola, " + userName);
                tvToolbarUserGreeting.setVisibility(View.VISIBLE);
            } else {
                tvToolbarUserGreeting.setVisibility(View.GONE);
            }
        }
    }

    private void setupRecyclerView() {
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        rvAgencies.setLayoutManager(layoutManager);
        agencyAdapter = new AgencyAdapter(this, new ArrayList<>(), agency -> {
            Intent intent = new Intent(MainActivity.this, DetailAgencyActivity.class);
            intent.putExtra(DetailAgencyActivity.EXTRA_AGENCY_ID, agency.getId());
            startActivity(intent);
        });
        rvAgencies.setAdapter(agencyAdapter);

        // Snap magnético vertical para Scrollytelling Full-Story
        scrollySnapHelper = new LinearSnapHelper();
        scrollySnapHelper.attachToRecyclerView(rvAgencies);

        // Motor Scrollytelling 60 FPS: Escala, Profundidad y Parallax Multicapa
        rvAgencies.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                applyScrollytellingTransforms();
            }

            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    updateScrollyChapterCounter();
                }
            }
        });
    }

    /**
     * Aplica transformaciones fluidas en tiempo real (escala, atenuación y parallax
     * de foto hero + texto editorial) según la distancia de cada tarjeta al centro.
     */
    private void applyScrollytellingTransforms() {
        int rvHeight = rvAgencies.getHeight();
        if (rvHeight <= 0) return;

        float rvCenterY = rvHeight / 2f;
        int childCount = rvAgencies.getChildCount();

        for (int i = 0; i < childCount; i++) {
            View child = rvAgencies.getChildAt(i);
            float childCenterY = (child.getTop() + child.getBottom()) / 2f;
            float distanceRatio = (childCenterY - rvCenterY) / rvCenterY;
            float clampedDist = Math.max(-1f, Math.min(1f, distanceRatio));
            float absDist = Math.abs(clampedDist);

            // Escala y opacidad para destacar la agencia protagonista
            float scale = 1.0f - (0.06f * absDist);
            float alpha = 1.0f - (0.34f * absDist);
            child.setScaleX(scale);
            child.setScaleY(scale);
            child.setAlpha(alpha);

            RecyclerView.ViewHolder vh = rvAgencies.getChildViewHolder(child);
            if (vh instanceof AgencyAdapter.AgencyViewHolder) {
                AgencyAdapter.AgencyViewHolder avh = (AgencyAdapter.AgencyViewHolder) vh;
                // Parallax inverso en la foto hero y monograma
                avh.ivHeroPhoto.setTranslationY(clampedDist * -52f);
                avh.tvWatermark.setTranslationY(clampedDist * -36f);
                // Desplazamiento sutil en el bloque editorial para profundidad multicapa
                avh.layoutEditorialContent.setTranslationY(clampedDist * 18f);
            }
        }
        updateScrollyChapterCounter();
    }

    private void updateScrollyChapterCounter() {
        int total = agencyAdapter != null ? agencyAdapter.getItemCount() : 0;
        if (total <= 0 || scrollySnapHelper == null || rvAgencies.getLayoutManager() == null) {
            return;
        }
        View snapView = scrollySnapHelper.findSnapView(rvAgencies.getLayoutManager());
        int currentPos = (snapView != null) ? rvAgencies.getChildAdapterPosition(snapView) : 0;
        if (currentPos < 0) currentPos = 0;
        tvAgenciesCount.setText(getString(R.string.scrolly_counter_format, currentPos + 1, total));
    }

    private void setupFilters() {
        ArrayAdapter<CharSequence> provinceAdapter = ArrayAdapter.createFromResource(
                this, R.array.provincias_filtro, android.R.layout.simple_spinner_item);
        provinceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilterProvince.setAdapter(provinceAdapter);

        ArrayAdapter<CharSequence> brandAdapter = ArrayAdapter.createFromResource(
                this, R.array.marcas_filtro, android.R.layout.simple_spinner_item);
        brandAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerFilterBrand.setAdapter(brandAdapter);
    }

    private void setupListeners() {
        // Buscador y filtros de catálogo (Clientes y Admin)
        etSearchQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchTerm = s.toString().trim();
                ivClearSearch.setVisibility(currentSearchTerm.isEmpty() ? View.GONE : View.VISIBLE);
                loadCatalogData();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        ivClearSearch.setOnClickListener(v -> etSearchQuery.setText(""));

        spinnerFilterProvince.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentProvinceFilter = parent.getItemAtPosition(position).toString();
                loadCatalogData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        spinnerFilterBrand.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                currentBrandFilter = parent.getItemAtPosition(position).toString();
                loadCatalogData();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        fabAddAgency.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditAgencyActivity.class);
            startActivity(intent);
        });

        // Listeners del Panel Administrativo de Concesionaria
        btnDashManageAppointments.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AppointmentsActivity.class);
            startActivity(intent);
        });

        View.OnClickListener openStockListener = v -> {
            if (myAgency != null) {
                Intent intent = new Intent(MainActivity.this, AgencyStockActivity.class);
                intent.putExtra(AgencyStockActivity.EXTRA_AGENCY_ID, myAgency.getId());
                startActivity(intent);
            }
        };
        btnDashManageStock.setOnClickListener(openStockListener);
        cardDashKpiTotalStock.setOnClickListener(openStockListener);
        cardDashKpiAvailableStock.setOnClickListener(openStockListener);

        btnDashMap.setOnClickListener(v -> {
            if (myAgency != null) {
                GeoLocationHelper.openGoogleMaps(
                        MainActivity.this,
                        myAgency.getNombre(),
                        myAgency.getDireccion(),
                        myAgency.getCiudad(),
                        myAgency.getProvincia(),
                        myAgency.getLatitud(),
                        myAgency.getLongitud()
                );
            }
        });

        btnDashCall.setOnClickListener(v -> {
            if (myAgency != null && myAgency.getTelefono() != null && !myAgency.getTelefono().trim().isEmpty()) {
                Intent dialIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + myAgency.getTelefono().trim()));
                try {
                    startActivity(dialIntent);
                } catch (Exception e) {
                    Toast.makeText(this, getString(R.string.call_error), Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "No hay teléfono configurado", Toast.LENGTH_SHORT).show();
            }
        });

        btnDashWeb.setOnClickListener(v -> {
            if (myAgency != null && myAgency.getWeb() != null && !myAgency.getWeb().trim().isEmpty()) {
                String url = myAgency.getWeb().trim();
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "https://" + url;
                }
                Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                try {
                    startActivity(browserIntent);
                } catch (Exception e) {
                    Toast.makeText(this, getString(R.string.browser_error), Toast.LENGTH_SHORT).show();
                }
            }
        });

        btnDashEditAgency.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditAgencyActivity.class);
            if (myAgency != null) {
                intent.putExtra(AddEditAgencyActivity.EXTRA_AGENCY_ID, myAgency.getId());
            }
            startActivity(intent);
        });

        btnDashRegisterAgency.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditAgencyActivity.class);
            startActivity(intent);
        });

        btnDashManageProfile.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, UserProfileActivity.class);
            startActivity(intent);
        });
    }

    private void loadData() {
        if (sessionManager.isAgency()) {
            loadAgencyDashboardData();
        } else {
            loadCatalogData();
        }
    }

    /**
     * Carga exclusiva para el rol Agencia: obtiene la concesionaria propia y sus métricas de turnos.
     * No consulta ni expone agencias competidoras.
     */
    private void loadAgencyDashboardData() {
        pbLoading.setVisibility(View.VISIBLE);
        final int currentUserId = sessionManager.getUserId();

        AppExecutors.getInstance().diskIO().execute(() -> {
            Agency ownAgency = agencyDAO.getByUserId(currentUserId);
            if (ownAgency == null && sessionManager.isAgency()) {
                ownAgency = agencyDAO.repairOrLinkAgencyForUser(currentUserId, sessionManager.getUserEmail());
            }

            int totalTurnos = 0;
            int pendingTurnos = 0;
            int totalStock = 0;
            int availableStock = 0;

            if (ownAgency != null) {
                totalTurnos = appointmentDAO.getTotalCountByAgencyId(ownAgency.getId());
                pendingTurnos = appointmentDAO.getPendingCountByAgencyId(ownAgency.getId());
                totalStock = vehicleDAO.getStockCount(ownAgency.getId());
                availableStock = vehicleDAO.getAvailableCount(ownAgency.getId());
            }

            final Agency finalAgency = ownAgency;
            final int finalTotal = totalTurnos;
            final int finalPending = pendingTurnos;
            final int finalStock = totalStock;
            final int finalAvailable = availableStock;

            AppExecutors.getInstance().mainThread().post(() -> {
                pbLoading.setVisibility(View.GONE);
                myAgency = finalAgency;
                bindAgencyDashboard(finalAgency, finalTotal, finalPending, finalStock, finalAvailable);
            });
        });
    }

    private void bindAgencyDashboard(Agency ownAgency, int totalTurnos, int pendingTurnos, int totalStock, int availableStock) {
        if (ownAgency != null) {
            layoutDashContent.setVisibility(View.VISIBLE);
            layoutDashEmptyAgency.setVisibility(View.GONE);

            tvDashAgencyName.setText(ownAgency.getNombre());
            tvDashFleetBadge.setText(ownAgency.getTipoVehiculos());
            if (ownAgency.getCalificacion() <= 0f) {
                tvDashRating.setText(R.string.rating_unrated_short);
            } else {
                tvDashRating.setText(String.format(Locale.US, "%.1f", ownAgency.getCalificacion()));
            }

            // Métricas de Stock de Vehículos
            tvDashKpiTotalStock.setText(String.valueOf(totalStock));
            tvDashKpiAvailableStock.setText(String.valueOf(availableStock));

            // Métricas de Turnos
            tvDashKpiTotalTurnos.setText(String.valueOf(totalTurnos));
            tvDashKpiPendingTurnos.setText(String.valueOf(pendingTurnos));

            // Datos de contacto y ubicación
            String addressText = String.format("%s · %s, %s",
                    ownAgency.getDireccion(), ownAgency.getCiudad(), ownAgency.getProvincia());
            tvDashAddress.setText(addressText);

            if (ownAgency.getTelefono() != null && !ownAgency.getTelefono().trim().isEmpty()) {
                tvDashPhone.setText(ownAgency.getTelefono().trim());
                btnDashCall.setVisibility(View.VISIBLE);
            } else {
                tvDashPhone.setText("Sin teléfono registrado");
                btnDashCall.setVisibility(View.GONE);
            }

            if (ownAgency.getWeb() != null && !ownAgency.getWeb().trim().isEmpty()) {
                layoutDashWeb.setVisibility(View.VISIBLE);
                tvDashWeb.setText(ownAgency.getWeb().trim());
            } else {
                layoutDashWeb.setVisibility(View.GONE);
            }

            tvDashBrands.setText(ownAgency.getMarcas() != null && !ownAgency.getMarcas().isEmpty()
                    ? ownAgency.getMarcas() : "-");

            tvDashCuit.setText(ownAgency.getCuit() != null && !ownAgency.getCuit().isEmpty()
                    ? ownAgency.getCuit() : "-");

        } else {
            // Usuario Agencia que aún no dio de alta su concesionaria
            layoutDashContent.setVisibility(View.GONE);
            layoutDashEmptyAgency.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Carga de catálogo Scrollytelling para Clientes y Administradores.
     * Sincroniza en segundo plano las portadas de vehículos desde Supabase una vez por sesión.
     */
    private void loadCatalogData() {
        pbLoading.setVisibility(View.VISIBLE);

        AppExecutors.getInstance().diskIO().execute(() -> {
            if (!hasSyncedCloudVehiclesOnce) {
                hasSyncedCloudVehiclesOnce = true;
                vehicleDAO.syncAllVehiclesFromCloud();
            }

            List<Agency> results = agencyDAO.filter(currentSearchTerm, currentProvinceFilter, currentBrandFilter, -1);

            AppExecutors.getInstance().mainThread().post(() -> {
                pbLoading.setVisibility(View.GONE);
                agencyAdapter.updateList(results);

                int count = results.size();
                if (count == 0) {
                    tvAgenciesCount.setText(getString(R.string.agencies_count_format, 0));
                    layoutEmptyState.setVisibility(View.VISIBLE);
                    rvAgencies.setVisibility(View.GONE);
                } else {
                    tvAgenciesCount.setText(getString(R.string.scrolly_counter_format, 1, count));
                    layoutEmptyState.setVisibility(View.GONE);
                    rvAgencies.setVisibility(View.VISIBLE);
                    rvAgencies.post(this::applyScrollytellingTransforms);
                }
            });
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        MenuItem compareItem = menu.findItem(R.id.action_compare);
        if (compareItem != null) {
            compareItem.setVisible(!sessionManager.isAgency());
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_appointments) {
            Intent intent = new Intent(MainActivity.this, AppointmentsActivity.class);
            startActivity(intent);
            return true;
        } else if (id == R.id.action_compare) {
            if (sessionManager.isAgency()) {
                Toast.makeText(this, getString(R.string.compare_restricted_for_agency), Toast.LENGTH_SHORT).show();
                return true;
            }
            Intent intent = new Intent(MainActivity.this, CompareAgenciesActivity.class);
            startActivity(intent);
            return true;
        } else if (id == R.id.action_profile) {
            Intent intent = new Intent(MainActivity.this, UserProfileActivity.class);
            startActivity(intent);
            return true;
        } else if (id == R.id.action_logout) {
            sessionManager.logout();
            Toast.makeText(this, getString(R.string.menu_logout), Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(MainActivity.this, LoginActivity.class);
            startActivity(intent);
            finish();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }
}
