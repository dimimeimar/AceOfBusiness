package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.AppointmentAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.Appointment;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MyAppointmentsFragment extends Fragment {
    private ListView appointmentsListView;
    private ProgressBar progressBar;
    private TextView emptyStateTV;
    private Spinner statusFilterSpinner;

    private AppointmentAdapter appointmentAdapter;
    private List<Appointment> allAppointments;
    private List<Appointment> filteredAppointments;
    private String selectedStatusFilter = "all";

    public MyAppointmentsFragment() {
    }

    public static MyAppointmentsFragment newInstance() {
        return new MyAppointmentsFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        allAppointments = new ArrayList<>();
        filteredAppointments = new ArrayList<>();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_my_appointments, container, false);

        initializeViews(view);
        setupStatusFilter();
        setupListView();
        loadMyAppointments();

        return view;
    }

    private void initializeViews(View view) {
        appointmentsListView = view.findViewById(R.id.appointmentsListView);
        progressBar = view.findViewById(R.id.progressBar);
        emptyStateTV = view.findViewById(R.id.emptyStateTV);
        statusFilterSpinner = view.findViewById(R.id.statusFilterSpinner);

        appointmentAdapter = new AppointmentAdapter(getContext(), filteredAppointments, this::handleAppointmentAction);
        appointmentsListView.setAdapter(appointmentAdapter);
    }

    private void setupStatusFilter() {
        List<String> statuses = new ArrayList<>();
        statuses.add(getString(R.string.filter_all_statuses));
        statuses.add(getString(R.string.status_pending_label));
        statuses.add(getString(R.string.status_accepted_label));
        statuses.add(getString(R.string.status_rejected_label));
        statuses.add(getString(R.string.status_suggested_label));
        statuses.add(getString(R.string.filter_status_cancelled));

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                getContext(),
                android.R.layout.simple_spinner_item,
                statuses
        ) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                TextView textView = (TextView) view;
                textView.setTextColor(0xFFFFFFFF);
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                TextView textView = (TextView) view;
                textView.setTextColor(0xFFFFFFFF);
                textView.setBackgroundColor(0xFF2E2E2E);
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusFilterSpinner.setAdapter(adapter);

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

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupListView() {
        appointmentsListView.setOnItemClickListener((parent, view, position, id) -> {
            Appointment appointment = filteredAppointments.get(position);
            showAppointmentDetails(appointment);
        });
    }

    private void loadMyAppointments() {
        showLoading(true);

        String currentUserId = UserManager.getInstance().getCurrentUserId();
        if (currentUserId == null) {
            showLoading(false);
            showEmptyState(getString(R.string.user_not_authenticated));
            return;
        }

        SupabaseManager.getInstance().select(
                "appointments",
                "user_id=eq." + currentUserId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(org.json.JSONArray results) {
                        allAppointments.clear();

                        for (int i = 0; i < results.length(); i++) {
                            try {
                                org.json.JSONObject obj = results.getJSONObject(i);
                                Appointment appointment = new Appointment();
                                appointment.setId(obj.optString("id"));
                                appointment.setUserId(obj.optString("user_id"));
                                appointment.setBusinessId(obj.optString("business_id"));
                                appointment.setBusinessName(obj.optString("business_name"));
                                appointment.setRequestedTime(obj.optString("requested_time"));
                                appointment.setDescription(obj.optString("description"));
                                appointment.setStatus(obj.optString("status", "pending"));
                                appointment.setSuggestedTime(obj.optString("suggested_time"));
                                appointment.setRejectionReason(obj.optString("rejection_reason"));

                                appointment.setRequestedDate(parseSupabaseDate(obj.optString("requested_date")));
                                allAppointments.add(appointment);
                            } catch (Exception e) {}
                        }

                        Collections.sort(allAppointments, (a1, a2) -> {
                            if (a1.getCreatedAt() == null) return 1;
                            if (a2.getCreatedAt() == null) return -1;
                            return a2.getCreatedAt().compareTo(a1.getCreatedAt());
                        });

                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                showLoading(false);
                                if (allAppointments.isEmpty()) showEmptyState(getString(R.string.no_appointments_yet));
                                else applyFilters();
                            });
                        }
                    }

                    @Override
                    public void onError(String error) {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> {
                                showLoading(false);
                                showEmptyState(getString(R.string.error_loading_appointments));
                            });
                        }
                    }
                }
        );
    }
    private void applyFilters() {
        filteredAppointments.clear();

        for (Appointment appointment : allAppointments) {
            boolean statusMatch = selectedStatusFilter.equals("all") ||
                    appointment.getStatus().equalsIgnoreCase(selectedStatusFilter);

            if (statusMatch) {
                filteredAppointments.add(appointment);
            }
        }

        appointmentAdapter.updateAppointments(filteredAppointments);

        if (filteredAppointments.isEmpty()) {
            showEmptyState(getString(R.string.no_appointments_found_with_filters));
        } else {
            hideEmptyState();
        }
    }

    private void handleAppointmentAction(Appointment appointment, String action) {
        if ("view".equals(action)) {
            showAppointmentDetails(appointment);
        }
    }

    private void showAppointmentDetails(Appointment appointment) {
        UserAppointmentDetailsFragment fragment = UserAppointmentDetailsFragment.newInstance(appointment.getId());
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .addToBackStack(null)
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
        if (!allAppointments.isEmpty()) {
            loadMyAppointments();
        }
    }

    private Date parseSupabaseDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        String[] formats = {
                "yyyy-MM-dd HH:mm:ssX",
                "yyyy-MM-dd'T'HH:mm:ssX",
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss"
        };
        for (String format : formats) {
            try {
                return new SimpleDateFormat(format, Locale.getDefault()).parse(dateStr);
            } catch (Exception e) {}
        }
        return null;
    }
}