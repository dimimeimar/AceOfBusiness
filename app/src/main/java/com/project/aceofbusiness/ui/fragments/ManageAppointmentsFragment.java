package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.AppointmentAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Appointment;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.utils.DateUtils;
import com.project.aceofbusiness.utils.JsonUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ManageAppointmentsFragment extends BaseFragment {
    private Spinner businessFilterSpinner, statusFilterSpinner;
    private ListView appointmentsListView;
    private ProgressBar progressBar;
    private TextView emptyStateTV;

    private UserManager userManager;
    private List<Business> userBusinesses;
    private List<Appointment> allAppointments;
    private List<Appointment> filteredAppointments;
    private AppointmentAdapter appointmentAdapter;

    private String selectedBusinessFilter = "all";
    private String selectedStatusFilter = "all";

    public ManageAppointmentsFragment() {
    }

    public static ManageAppointmentsFragment newInstance() {
        return new ManageAppointmentsFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userManager = UserManager.getInstance();
        userBusinesses = new ArrayList<>();
        allAppointments = new ArrayList<>();
        filteredAppointments = new ArrayList<>();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_manage_appointments, container, false);
        initializeViews(view);
        setupSpinners();
        setupListView();
        loadUserBusinesses();
        return view;
    }

    private void initializeViews(View view) {
        businessFilterSpinner = view.findViewById(R.id.businessFilterSpinner);
        statusFilterSpinner = view.findViewById(R.id.statusFilterSpinner);
        appointmentsListView = view.findViewById(R.id.appointmentsListView);
        progressBar = view.findViewById(R.id.progressBar);
        emptyStateTV = view.findViewById(R.id.emptyStateTV);
        appointmentAdapter = new AppointmentAdapter(getContext(), filteredAppointments, this::handleAppointmentAction);
        appointmentsListView.setAdapter(appointmentAdapter);
    }

    private void setupSpinners() {
        String[] statusOptions = {
                getString(R.string.filter_all_statuses),
                getString(R.string.status_pending_label),
                getString(R.string.status_accepted_label),
                getString(R.string.status_rejected_label),
                getString(R.string.status_suggested_label),
                getString(R.string.filter_status_cancelled)
        };
        ArrayAdapter<String> statusAdapter = new ArrayAdapter<String>(
                getContext(), android.R.layout.simple_spinner_item, statusOptions) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                ((TextView) view.findViewById(android.R.id.text1)).setTextColor(0xFFFFFFFF);
                view.setBackgroundColor(0xFF1A1A1A);
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                ((TextView) view.findViewById(android.R.id.text1)).setTextColor(0xFFFFFFFF);
                view.setBackgroundColor(0xFF1A1A1A);
                return view;
            }
        };
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusFilterSpinner.setAdapter(statusAdapter);

        statusFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                switch (position) {
                    case 0: selectedStatusFilter = "all"; break;
                    case 1: selectedStatusFilter = "pending"; break;
                    case 2: selectedStatusFilter = "accepted"; break;
                    case 3: selectedStatusFilter = "rejected"; break;
                    case 4: selectedStatusFilter = "suggested"; break;
                    case 5: selectedStatusFilter = "cancelled"; break;
                }
                applyFilters();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        businessFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 0) selectedBusinessFilter = "all";
                else if (position <= userBusinesses.size())
                    selectedBusinessFilter = userBusinesses.get(position - 1).getId();
                applyFilters();
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void setupListView() {
        appointmentsListView.setOnItemClickListener((parent, view, position, id) ->
                showAppointmentDetails(filteredAppointments.get(position)));
    }

    private void loadUserBusinesses() {
        String currentUserId = userManager.getCurrentUserId();
        if (currentUserId == null) {
            Toast.makeText(getContext(), getString(R.string.user_not_authenticated), Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true);

        SupabaseManager.getInstance().select(
                "businesses",
                "owner_id=eq." + currentUserId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            userBusinesses.clear();
                            for (int i = 0; i < results.length(); i++) {
                                try {
                                    JSONObject obj = results.getJSONObject(i);
                                    Business business = new Business();
                                    business.setId(JsonUtils.string(obj, "id"));
                                    business.setName(JsonUtils.string(obj, "name"));
                                    userBusinesses.add(business);
                                } catch (Exception e) {}
                            }
                            updateBusinessSpinner();
                            loadAppointments();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> {
                            showLoading(false);
                            Toast.makeText(getContext(), getString(R.string.failed_to_load_businesses), Toast.LENGTH_SHORT).show();
                        });
                    }
                }
        );
    }

    private void updateBusinessSpinner() {
        List<String> names = new ArrayList<>();
        names.add(getString(R.string.filter_all_businesses));
        for (Business b : userBusinesses) names.add(b.getName());
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(getContext(),
                android.R.layout.simple_spinner_item, names) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                ((TextView) view.findViewById(android.R.id.text1)).setTextColor(0xFFFFFFFF);
                view.setBackgroundColor(0xFF1A1A1A);
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                ((TextView) view.findViewById(android.R.id.text1)).setTextColor(0xFFFFFFFF);
                view.setBackgroundColor(0xFF1A1A1A);
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        businessFilterSpinner.setAdapter(adapter);
    }

    private void loadAppointments() {
        if (userBusinesses.isEmpty()) {
            showLoading(false);
            showEmptyState(getString(R.string.no_businesses_yet));
            return;
        }

        StringBuilder ids = new StringBuilder();
        for (int i = 0; i < userBusinesses.size(); i++) {
            if (i > 0) ids.append(",");
            ids.append(userBusinesses.get(i).getId());
        }

        SupabaseManager.getInstance().select(
                "appointments",
                "business_id=in.(" + ids + ")",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            showLoading(false);
                            allAppointments.clear();

                            for (int i = 0; i < results.length(); i++) {
                                try {
                                    JSONObject obj = results.getJSONObject(i);
                                    Appointment appointment = new Appointment();
                                    appointment.setId(JsonUtils.string(obj, "id"));
                                    appointment.setUserId(JsonUtils.string(obj, "user_id"));
                                    appointment.setBusinessId(JsonUtils.string(obj, "business_id"));
                                    appointment.setBusinessName(JsonUtils.string(obj, "business_name"));
                                    appointment.setRequestedTime(JsonUtils.string(obj, "requested_time"));
                                    appointment.setDescription(JsonUtils.string(obj, "description"));
                                    appointment.setStatus(JsonUtils.string(obj, "status", "pending"));
                                    appointment.setSuggestedTime(JsonUtils.string(obj, "suggested_time"));
                                    appointment.setRejectionReason(JsonUtils.string(obj, "rejection_reason"));
                                    appointment.setCreatedAt(DateUtils.parseTimestamp(JsonUtils.string(obj, "created_at")));
                                    appointment.setRequestedDate(DateUtils.parseDay(JsonUtils.string(obj, "requested_date")));
                                    allAppointments.add(appointment);
                                } catch (Exception e) {}
                            }

                            Collections.sort(allAppointments, (a1, a2) -> {
                                if (a1.getCreatedAt() == null) return 1;
                                if (a2.getCreatedAt() == null) return -1;
                                return a2.getCreatedAt().compareTo(a1.getCreatedAt());
                            });

                            if (allAppointments.isEmpty()) showEmptyState(getString(R.string.no_appointments_yet));
                            else applyFilters();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> {
                            showLoading(false);
                            Toast.makeText(getContext(), getString(R.string.failed_to_load_appointments), Toast.LENGTH_SHORT).show();
                            showEmptyState(getString(R.string.error_loading_appointments));
                        });
                    }
                }
        );
    }

    private void applyFilters() {
        filteredAppointments.clear();
        for (Appointment a : allAppointments) {
            boolean businessMatch = selectedBusinessFilter.equals("all") ||
                    a.getBusinessId().equals(selectedBusinessFilter);
            boolean statusMatch = selectedStatusFilter.equals("all") ||
                    a.getStatus().equalsIgnoreCase(selectedStatusFilter);
            if (businessMatch && statusMatch) filteredAppointments.add(a);
        }

        appointmentAdapter.updateAppointments(filteredAppointments);

        if (filteredAppointments.isEmpty()) showEmptyState(getString(R.string.no_appointments_found_with_filters));
        else hideEmptyState();
    }

    private void handleAppointmentAction(Appointment appointment, String action) {
        if ("view".equals(action)) showAppointmentDetails(appointment);
    }

    private void showAppointmentDetails(Appointment appointment) {
        AppointmentDetailsFragment fragment = AppointmentDetailsFragment.newInstance(appointment.getId());
        getParentFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.slide_in_left, android.R.anim.slide_out_right,
                        android.R.anim.slide_in_left, android.R.anim.slide_out_right)
                .replace(R.id.fragment_container, fragment, "appointment_details_fragment")
                .addToBackStack("appointment_details_fragment")
                .commit();
    }

    private void showLoading(boolean show) {
        if (show) {
            progressBar.setVisibility(View.VISIBLE);
            appointmentsListView.setVisibility(View.GONE);
            emptyStateTV.setVisibility(View.GONE);
        } else {
            progressBar.setVisibility(View.GONE);
            appointmentsListView.setVisibility(View.VISIBLE);
        }
    }

    private void showEmptyState(String message) {
        emptyStateTV.setText(message);
        emptyStateTV.setVisibility(View.VISIBLE);
        appointmentsListView.setVisibility(View.GONE);
    }

    private void hideEmptyState() {
        emptyStateTV.setVisibility(View.GONE);
        appointmentsListView.setVisibility(View.VISIBLE);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!allAppointments.isEmpty()) loadAppointments();
    }
}
