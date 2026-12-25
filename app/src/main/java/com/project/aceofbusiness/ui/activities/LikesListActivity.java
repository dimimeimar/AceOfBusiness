package com.project.aceofbusiness.ui.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.managers.UserManager;
import com.project.aceofbusiness.utils.JsonUtils;
import com.project.aceofbusiness.utils.UiUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class LikesListActivity extends BaseActivity  {
    private ListView likesListView;
    private ProgressBar progressBar;
    private TextView emptyTextView, titleTextView;

    private String postId;
    private List<String> userNames;
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        enableDarkEdgeToEdge();
        setContentView(R.layout.activity_likes_list);
        applyWindowInsets(findViewById(R.id.main));

        userNames = new ArrayList<>();
        postId = getIntent().getStringExtra("postId");

        initializeViews();
        setupListView();
        loadLikes();
    }

    private void initializeViews() {
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        likesListView = findViewById(R.id.likesListView);
        progressBar = findViewById(R.id.progressBar);
        emptyTextView = findViewById(R.id.emptyTextView);
        titleTextView = findViewById(R.id.titleTextView);
    }

    private void setupListView() {
        adapter = new ArrayAdapter<String>(this, R.layout.item_user, R.id.userNameTV, userNames) {
            @Override
            public View getView(int position, View convertView, android.view.ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                ((TextView) row.findViewById(R.id.userInitialTV)).setText(UiUtils.initial(getItem(position)));
                return row;
            }

            @Override
            public boolean isEnabled(int position) {
                return false;
            }
        };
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
                        if (results.length() == 0) {
                            progressBar.setVisibility(View.GONE);
                            emptyTextView.setText(getString(R.string.no_likes_yet));
                            emptyTextView.setVisibility(View.VISIBLE);
                            return;
                        }

                        List<String> userIds = new ArrayList<>();
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject row = results.optJSONObject(i);
                            if (row != null) userIds.add(JsonUtils.string(row, "user_id"));
                        }
                        showNames(userIds);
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

    private void showNames(List<String> userIds) {
        UserManager.getInstance().loadDisplayNames(userIds, names -> {
            progressBar.setVisibility(View.GONE);
            userNames.clear();
            for (String userId : userIds) {
                String name = names.get(userId);
                userNames.add(name != null ? name : getString(R.string.default_user_label));
            }
            adapter.notifyDataSetChanged();
            likesListView.setVisibility(View.VISIBLE);
        });
    }
}
