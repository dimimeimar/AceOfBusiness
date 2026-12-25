package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.fragment.app.Fragment;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.models.User;
import com.project.aceofbusiness.ui.activities.MainActivity;

public class HelpCenterFragment extends Fragment {
    private EditText nameEditText, emailEditText, subjectEditText, messageEditText;
    private Spinner categorySpinner;
    private Button submitButton;
    private UserManager userManager;

    public HelpCenterFragment() {
    }

    public static HelpCenterFragment newInstance() {
        return new HelpCenterFragment();
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        userManager = UserManager.getInstance();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_help_center, container, false);
        initializeViews(view);
        setupCategorySpinner();
        setupSubmitButton();
        prefillUserData();
        return view;
    }

    private void initializeViews(View view) {
        nameEditText = view.findViewById(R.id.nameEditText);
        emailEditText = view.findViewById(R.id.emailEditText);
        categorySpinner = view.findViewById(R.id.categorySpinner);
        subjectEditText = view.findViewById(R.id.subjectEditText);
        messageEditText = view.findViewById(R.id.messageEditText);
        submitButton = view.findViewById(R.id.submitButton);
    }

    private void setupCategorySpinner() {
        String[] categories = {
                getString(R.string.select_category),
                getString(R.string.help_category_technical_issue),
                getString(R.string.help_category_business_account_help),
                getString(R.string.help_category_feature_request),
                getString(R.string.help_category_report_problem),
                getString(R.string.help_category_general_inquiry),
                getString(R.string.help_category_other)
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                getContext(), android.R.layout.simple_spinner_item, categories) {
            @Override
            public View getView(int position, View convertView, android.view.ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                ((android.widget.TextView) view.findViewById(android.R.id.text1)).setTextColor(0xFF000000);
                view.setBackgroundColor(0xFFE0E0E0);
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, android.view.ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                ((android.widget.TextView) view.findViewById(android.R.id.text1)).setTextColor(0xFF000000);
                view.setBackgroundColor(0xFFFFFFFF);
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(adapter);
    }

    private void prefillUserData() {
        User currentUser = userManager.getCurrentUser();
        if (currentUser != null && currentUser.getEmail() != null) {
            emailEditText.setText(currentUser.getEmail());
        }
    }

    private void setupSubmitButton() {
        submitButton.setOnClickListener(v -> submitHelpRequest());
    }

    private void submitHelpRequest() {
        String name = nameEditText.getText().toString().trim();
        String email = emailEditText.getText().toString().trim();
        String category = categorySpinner.getSelectedItem().toString();
        String subject = subjectEditText.getText().toString().trim();
        String message = messageEditText.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_enter_name), Toast.LENGTH_SHORT).show();
            return;
        }
        if (email.isEmpty() || !MainActivity.isValidEmail(email)) {
            Toast.makeText(getContext(), getString(R.string.please_enter_valid_email), Toast.LENGTH_SHORT).show();
            return;
        }
        if (categorySpinner.getSelectedItemPosition() == 0) {
            Toast.makeText(getContext(), getString(R.string.please_select_category), Toast.LENGTH_SHORT).show();
            return;
        }
        if (subject.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_enter_subject), Toast.LENGTH_SHORT).show();
            return;
        }
        if (message.isEmpty()) {
            Toast.makeText(getContext(), getString(R.string.please_enter_message), Toast.LENGTH_SHORT).show();
            return;
        }

        submitButton.setEnabled(false);
        submitButton.setText(R.string.sending);

        new Thread(() -> {
            try {
                org.json.JSONObject data = new org.json.JSONObject();
                data.put("name", name);
                data.put("email", email);
                data.put("category", category);
                data.put("subject", subject);
                data.put("message", message);

                okhttp3.Request request = new okhttp3.Request.Builder()
                        .url("https://ycoylrscbbnrmbgrsjtg.supabase.co/functions/v1/send-help-email")
                        .addHeader("Authorization", "Bearer " + SupabaseManager.getInstance().getAccessToken())
                        .addHeader("Content-Type", "application/json")
                        .post(okhttp3.RequestBody.create(data.toString(),
                                okhttp3.MediaType.parse("application/json")))
                        .build();

                okhttp3.OkHttpClient client = new okhttp3.OkHttpClient();
                okhttp3.Response response = client.newCall(request).execute();

                boolean success = response.isSuccessful();
                response.close();

                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        submitButton.setEnabled(true);
                        submitButton.setText(getString(R.string.submit));
                        if (success) {
                            Toast.makeText(getContext(), getString(R.string.message_sent_success),
                                    Toast.LENGTH_LONG).show();

                            clearForm();
                        } else {
                            Toast.makeText(getContext(),
                                    getString(R.string.message_sent_failed),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            } catch (Exception e) {
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        submitButton.setEnabled(true);
                        submitButton.setText(getString(R.string.submit));
                        Toast.makeText(getContext(), getString(R.string.message_sent_failed), Toast.LENGTH_SHORT).show();
                    });
                }
            }
        }).start();
    }

    private void clearForm() {
        nameEditText.setText("");
        subjectEditText.setText("");
        messageEditText.setText("");
        categorySpinner.setSelection(0);
        prefillUserData();
    }
}