package com.davinci.tuagencia.ui.vehicle;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.davinci.tuagencia.R;
import com.davinci.tuagencia.data.AgencyDAO;
import com.davinci.tuagencia.data.VehicleDAO;
import com.davinci.tuagencia.model.Agency;
import com.davinci.tuagencia.model.Vehicle;
import com.davinci.tuagencia.util.AppExecutors;
import com.davinci.tuagencia.util.SessionManager;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import java.util.List;

/**
 * Pantalla principal del catálogo y stock comercial para usuarios con rol Agencia.
 * Permite buscar, filtrar por condición (0km/usados), ordenar, dar de alta, editar y eliminar.
 */
public class AgencyStockActivity extends AppCompatActivity implements VehicleAdapter.OnVehicleActionListener {

    public static final String EXTRA_AGENCY_ID = "extra_agency_id";
    public static final String EXTRA_AGENCY_NAME = "extra_agency_name";
    public static final String EXTRA_CLIENT_MODE = "extra_client_mode";

    private MaterialToolbar toolbar;
    private EditText etSearchStock;
    private ChipGroup chipGroupFilters;
    private TextView tvStockCount;
    private MaterialButton btnSortStock;
    private RecyclerView rvStockVehicles;
    private LinearLayout layoutStockEmptyState;
    private TextView tvStockEmptyDesc;
    private MaterialButton btnEmptyAddVehicle;
    private ExtendedFloatingActionButton fabAddVehicle;

    private VehicleDAO vehicleDAO;
    private AgencyDAO agencyDAO;
    private SessionManager sessionManager;
    private VehicleAdapter adapter;

    private int currentAgencyId = -1;
    private String agencyName = "";
    private boolean isClientMode = false;
    private String currentQuery = "";
    private String currentCondition = "TODOS";
    private String currentStatus = "TODOS";
    private String currentSort = "NEWEST_FIRST";
    private int currentSortIndex = 0;

    private ActivityResultLauncher<Intent> addEditVehicleLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_agency_stock);

        vehicleDAO = new VehicleDAO(this);
        agencyDAO = new AgencyDAO(this);
        sessionManager = new SessionManager(this);

        isClientMode = getIntent().getBooleanExtra(EXTRA_CLIENT_MODE, false);
        agencyName = getIntent().getStringExtra(EXTRA_AGENCY_NAME);

        initViews();
        setupToolbar();
        setupRecyclerView();
        setupSearchAndFilters();
        setupSortButton();
        setupLaunchers();

        resolveAgencyAndLoadStock();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbarStock);
        etSearchStock = findViewById(R.id.etSearchStock);
        chipGroupFilters = findViewById(R.id.chipGroupStockFilters);
        tvStockCount = findViewById(R.id.tvStockCount);
        btnSortStock = findViewById(R.id.btnSortStock);
        rvStockVehicles = findViewById(R.id.rvStockVehicles);
        layoutStockEmptyState = findViewById(R.id.layoutStockEmptyState);
        tvStockEmptyDesc = findViewById(R.id.tvStockEmptyDesc);
        btnEmptyAddVehicle = findViewById(R.id.btnEmptyAddVehicle);
        fabAddVehicle = findViewById(R.id.fabAddVehicle);

        if (isClientMode) {
            fabAddVehicle.setVisibility(View.GONE);
            btnEmptyAddVehicle.setVisibility(View.GONE);
            if (tvStockEmptyDesc != null) {
                tvStockEmptyDesc.setText(R.string.stock_empty_client_desc);
            }
        } else {
            fabAddVehicle.setOnClickListener(v -> openAddVehicle());
            btnEmptyAddVehicle.setOnClickListener(v -> openAddVehicle());
        }
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            if (isClientMode && agencyName != null && !agencyName.trim().isEmpty()) {
                getSupportActionBar().setTitle(getString(R.string.title_agency_stock_client, agencyName));
            } else {
                getSupportActionBar().setTitle(R.string.title_agency_stock);
            }
        }
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupRecyclerView() {
        adapter = new VehicleAdapter(this, this);
        if (isClientMode) {
            adapter.setClientMode(true);
        }
        rvStockVehicles.setLayoutManager(new LinearLayoutManager(this));
        rvStockVehicles.setAdapter(adapter);

        // Ocultar FAB al hacer scroll hacia abajo para maximizar espacio (solo agencias)
        if (!isClientMode) {
            rvStockVehicles.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                    if (dy > 12 && fabAddVehicle.isExtended()) {
                        fabAddVehicle.shrink();
                    } else if (dy < -12 && !fabAddVehicle.isExtended()) {
                        fabAddVehicle.extend();
                    }
                }
            });
        }
    }

    private void setupSearchAndFilters() {
        // Búsqueda en tiempo real
        etSearchStock.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = (s != null) ? s.toString().trim() : "";
                loadStock();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // Filtros por chips
        chipGroupFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int checkedId = checkedIds.get(0);

            if (checkedId == R.id.chipStock0km) {
                currentCondition = "0KM";
                currentStatus = "TODOS";
            } else if (checkedId == R.id.chipStockUsed) {
                currentCondition = "USADO";
                currentStatus = "TODOS";
            } else if (checkedId == R.id.chipStockAvailable) {
                currentCondition = "TODOS";
                currentStatus = "DISPONIBLE";
            } else {
                currentCondition = "TODOS";
                currentStatus = "TODOS";
            }
            loadStock();
        });
    }

    private void setupSortButton() {
        btnSortStock.setOnClickListener(v -> {
            String[] sortOptions = new String[]{
                    getString(R.string.sort_recent_desc),
                    getString(R.string.sort_price_asc),
                    getString(R.string.sort_price_desc),
                    getString(R.string.sort_year_desc),
                    getString(R.string.sort_mileage_asc)
            };

            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.sort_vehicle_title)
                    .setSingleChoiceItems(sortOptions, currentSortIndex, (dialog, which) -> {
                        currentSortIndex = which;
                        switch (which) {
                            case 1: currentSort = "PRICE_ASC"; break;
                            case 2: currentSort = "PRICE_DESC"; break;
                            case 3: currentSort = "YEAR_DESC"; break;
                            case 4: currentSort = "MILEAGE_ASC"; break;
                            default: currentSort = "NEWEST_FIRST"; break;
                        }
                        btnSortStock.setText(sortOptions[which]);
                        dialog.dismiss();
                        loadStock();
                    })
                    .setNegativeButton(R.string.btn_cancel, null)
                    .show();
        });
    }

    private void setupLaunchers() {
        addEditVehicleLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK) {
                        loadStock();
                    }
                }
        );
    }

    private void resolveAgencyAndLoadStock() {
        currentAgencyId = getIntent().getIntExtra(EXTRA_AGENCY_ID, -1);
        if (currentAgencyId > 0) {
            AppExecutors.getInstance().diskIO().execute(() -> {
                if (agencyName == null || agencyName.trim().isEmpty()) {
                    Agency ag = agencyDAO.getById(currentAgencyId);
                    if (ag != null) {
                        agencyName = ag.getNombre();
                        AppExecutors.getInstance().mainThread().post(() -> {
                            if (isClientMode && getSupportActionBar() != null) {
                                getSupportActionBar().setTitle(getString(R.string.title_agency_stock_client, agencyName));
                            }
                        });
                    }
                }
                // Sincronizar stock con la nube (Supabase) al abrir la pantalla
                vehicleDAO.syncAgencyVehiclesFromCloud(currentAgencyId);
                AppExecutors.getInstance().mainThread().post(this::loadStock);
            });
            return;
        }

        AppExecutors.getInstance().diskIO().execute(() -> {
            Agency agency = agencyDAO.getByUserId(sessionManager.getUserId());
            if (agency != null) {
                currentAgencyId = agency.getId();
                agencyName = agency.getNombre();
                vehicleDAO.syncAgencyVehiclesFromCloud(currentAgencyId);
            }
            AppExecutors.getInstance().mainThread().post(this::loadStock);
        });
    }

    private void loadStock() {
        if (currentAgencyId <= 0) return;

        AppExecutors.getInstance().diskIO().execute(() -> {
            List<Vehicle> list = vehicleDAO.filterStock(currentAgencyId, currentQuery, currentCondition, currentStatus, currentSort);
            int totalStock = vehicleDAO.getStockCount(currentAgencyId);

            AppExecutors.getInstance().mainThread().post(() -> {
                adapter.setVehicles(list);

                tvStockCount.setText(getString(R.string.agencies_count_format, list.size())
                        .replace("concesionarias", "vehículos"));

                if (list.isEmpty()) {
                    rvStockVehicles.setVisibility(View.GONE);
                    layoutStockEmptyState.setVisibility(View.VISIBLE);
                } else {
                    rvStockVehicles.setVisibility(View.VISIBLE);
                    layoutStockEmptyState.setVisibility(View.GONE);
                }
            });
        });
    }

    private void openAddVehicle() {
        Intent intent = new Intent(this, AddEditVehicleActivity.class);
        intent.putExtra(AddEditVehicleActivity.EXTRA_AGENCY_ID, currentAgencyId);
        addEditVehicleLauncher.launch(intent);
    }

    @Override
    public void onEdit(Vehicle vehicle) {
        Intent intent = new Intent(this, AddEditVehicleActivity.class);
        intent.putExtra(AddEditVehicleActivity.EXTRA_VEHICLE_ID, vehicle.getId());
        intent.putExtra(AddEditVehicleActivity.EXTRA_AGENCY_ID, currentAgencyId);
        addEditVehicleLauncher.launch(intent);
    }

    @Override
    public void onDelete(Vehicle vehicle) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_delete_vehicle_title)
                .setMessage(getString(R.string.dialog_delete_vehicle_msg, vehicle.getFullTitle()))
                .setPositiveButton(R.string.btn_delete, (dialog, which) -> {
                    AppExecutors.getInstance().diskIO().execute(() -> {
                        int rows = vehicleDAO.delete(vehicle.getId());
                        AppExecutors.getInstance().mainThread().post(() -> {
                            if (rows > 0) {
                                Toast.makeText(AgencyStockActivity.this, R.string.vehicle_deleted_success, Toast.LENGTH_SHORT).show();
                                loadStock();
                            } else {
                                Toast.makeText(AgencyStockActivity.this, R.string.error_occurred, Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }

    @Override
    public void onChangeStatus(Vehicle vehicle, View anchorView) {
        PopupMenu popup = new PopupMenu(this, anchorView);
        popup.getMenu().add(0, 1, 0, R.string.status_disponible);
        popup.getMenu().add(0, 2, 1, R.string.status_reservado);
        popup.getMenu().add(0, 3, 2, R.string.status_pausado);
        popup.getMenu().add(0, 4, 3, R.string.status_vendido);

        popup.setOnMenuItemClickListener(item -> {
            String newStatus = Vehicle.STATUS_DISPONIBLE;
            int itemId = item.getItemId();
            if (itemId == 2) newStatus = Vehicle.STATUS_RESERVADO;
            else if (itemId == 3) newStatus = Vehicle.STATUS_PAUSADO;
            else if (itemId == 4) newStatus = Vehicle.STATUS_VENDIDO;

            final String finalStatus = newStatus;
            AppExecutors.getInstance().diskIO().execute(() -> {
                vehicleDAO.updateStatus(vehicle.getId(), finalStatus);
                AppExecutors.getInstance().mainThread().post(this::loadStock);
            });
            return true;
        });
        popup.show();
    }

    @Override
    public void onRequestAppointment(Vehicle vehicle) {
        if (vehicle == null) return;
        Intent intent = new Intent(this, com.davinci.tuagencia.ui.appointment.RequestAppointmentActivity.class);
        intent.putExtra(com.davinci.tuagencia.ui.appointment.RequestAppointmentActivity.EXTRA_AGENCY_ID, currentAgencyId);
        intent.putExtra(com.davinci.tuagencia.ui.appointment.RequestAppointmentActivity.EXTRA_AGENCY_NAME, agencyName);
        intent.putExtra(com.davinci.tuagencia.ui.appointment.RequestAppointmentActivity.EXTRA_VEHICLE_ID, vehicle.getId());
        intent.putExtra(com.davinci.tuagencia.ui.appointment.RequestAppointmentActivity.EXTRA_VEHICLE_INFO, vehicle.getFullTitle());
        intent.putExtra(com.davinci.tuagencia.ui.appointment.RequestAppointmentActivity.EXTRA_VEHICLE_YEAR, vehicle.getYear());
        intent.putExtra(com.davinci.tuagencia.ui.appointment.RequestAppointmentActivity.EXTRA_VEHICLE_PRICE, vehicle.getFormattedPrice());
        intent.putExtra(com.davinci.tuagencia.ui.appointment.RequestAppointmentActivity.EXTRA_VEHICLE_IMAGE, vehicle.getImagePath());
        startActivity(intent);
    }

    @Override
    public void onItemClick(Vehicle vehicle) {
        if (isClientMode) {
            onRequestAppointment(vehicle);
        } else {
            onEdit(vehicle);
        }
    }
}
