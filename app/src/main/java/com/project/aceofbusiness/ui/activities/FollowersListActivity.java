package com.project.aceofbusiness.ui.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class FollowersListActivity extends BaseActivity  {
    private ListView followersListView;
    private ProgressBar progressBar;
    private TextView emptyTextView, titleTextView;

    private String businessId;
    private String businessName;
    private List<String> followerEmails;
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_followers_list);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        followerEmails = new ArrayList<>();
        businessId = getIntent().getStringExtra("businessId");
        businessName = getIntent().getStringExtra("businessName");

        initializeViews();
        setupListView();
        loadFollowers();
    }

    private void initializeViews() {
        followersListView = findViewById(R.id.followersListView);
        progressBar = findViewById(R.id.progressBar);
        emptyTextView = findViewById(R.id.emptyTextView);
        titleTextView = findViewById(R.id.titleTextView);
        if (businessName != null) titleTextView.setText(getString(R.string.followers_of, businessName));
    }

    private void setupListView() {
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, followerEmails);
        followersListView.setAdapter(adapter);
    }

    private void loadFollowers() {
        if (businessId == null) {
            Toast.makeText(this, getString(R.string.invalid_business), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        followersListView.setVisibility(View.GONE);
        emptyTextView.setVisibility(View.GONE);

        SupabaseManager.getInstance().select(
                "follows",
                "business_id=eq." + businessId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUiThread(() -> progressBar.setVisibility(View.GONE));

                        if (results.length() == 0) {
                            runOnUiThread(() -> {
                                emptyTextView.setText(getString(R.string.no_followers_yet));
                                emptyTextView.setVisibility(View.VISIBLE);
                            });
                            return;
                        }

                        followerEmails.clear();
                        for (int i = 0; i < results.length(); i++) {
                            try {
                                String userId = results.getJSONObject(i).optString("follower_id");
                                loadUserEmail(userId);
                            } catch (Exception e) {}
                        }

                        runOnUiThread(() -> followersListView.setVisibility(View.VISIBLE));
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(FollowersListActivity.this, getString(R.string.failed_to_load_followers), Toast.LENGTH_SHORT).show();
                            emptyTextView.setText(getString(R.string.error_loading_followers));
                            emptyTextView.setVisibility(View.VISIBLE);
                        });
                    }
                }
        );
    }

    private void loadUserEmail(String userId) {
        SupabaseManager.getInstance().select(
                "users",
                "id=eq." + userId + "&select=email",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() > 0) {
                            try {
                                String email = results.getJSONObject(0).optString("email");
                                if (!email.isEmpty()) {
                                    runOnUiThread(() -> {
                                        followerEmails.add(email);
                                        adapter.notifyDataSetChanged();
                                    });
                                }
                            } catch (Exception e) {}
                        }
                    }
                    @Override public void onError(String error) {}
                }
        );
    }
}