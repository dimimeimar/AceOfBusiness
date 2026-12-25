package com.project.aceofbusiness.ui.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

public class LikesListActivity extends BaseActivity  {
    private ListView likesListView;
    private ProgressBar progressBar;
    private TextView emptyTextView, titleTextView;

    private String postId;
    private List<String> likerEmails;
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_likes_list);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        likerEmails = new ArrayList<>();
        postId = getIntent().getStringExtra("postId");

        initializeViews();
        setupListView();
        loadLikes();
    }

    private void initializeViews() {
        likesListView = findViewById(R.id.likesListView);
        progressBar = findViewById(R.id.progressBar);
        emptyTextView = findViewById(R.id.emptyTextView);
        titleTextView = findViewById(R.id.titleTextView);
    }

    private void setupListView() {
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, likerEmails);
        likesListView.setAdapter(adapter);
    }

    private void loadLikes() {
        if (postId == null) {
            Toast.makeText(this, getString(R.string.invalid_post), Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        likesListView.setVisibility(View.GONE);
        emptyTextView.setVisibility(View.GONE);

        SupabaseManager.getInstance().select(
                "likes",
                "post_id=eq." + postId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUiThread(() -> progressBar.setVisibility(View.GONE));

                        if (results.length() == 0) {
                            runOnUiThread(() -> {
                                emptyTextView.setText(getString(R.string.no_likes_yet));
                                emptyTextView.setVisibility(View.VISIBLE);
                            });
                            return;
                        }

                        likerEmails.clear();
                        for (int i = 0; i < results.length(); i++) {
                            try {
                                String userId = results.getJSONObject(i).optString("user_id");
                                loadUserEmail(userId);
                            } catch (Exception e) {}
                        }

                        runOnUiThread(() -> likesListView.setVisibility(View.VISIBLE));
                    }

                    @Override
                    public void onError(String error) {
                        runOnUiThread(() -> {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(LikesListActivity.this, getString(R.string.failed_to_load_likes), Toast.LENGTH_SHORT).show();
                            emptyTextView.setText(getString(R.string.error_loading_likes));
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
                                        likerEmails.add(email);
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