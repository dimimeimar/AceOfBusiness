package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.PostAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.models.Post;
import com.project.aceofbusiness.utils.BusinessMapper;
import com.project.aceofbusiness.utils.JsonUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FeedFragment extends BaseFragment {
    private static final int NAMES_CHUNK = 100;

    private RecyclerView postsRecyclerView;
    private PostAdapter postAdapter;
    private List<Post> postsList;
    private ProgressBar progressBar;
    private TextView emptyStateTextView;

    public static FeedFragment newInstance() {
        return new FeedFragment();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_feed, container, false);
        initializeViews(view);
        setupRecyclerView();
        loadPosts();
        return view;
    }

    private void initializeViews(View view) {
        postsRecyclerView = view.findViewById(R.id.postsRecyclerView);
        progressBar = view.findViewById(R.id.progressBar);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        postsList = new ArrayList<>();
    }

    private void setupRecyclerView() {
        StaggeredGridLayoutManager layoutManager =
                new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        postsRecyclerView.setLayoutManager(layoutManager);

        postAdapter = new PostAdapter(getContext(), postsList, post -> openBusinessDisplay(post.getBusinessId()));
        postsRecyclerView.setAdapter(postAdapter);
    }

    private void loadPosts() {
        progressBar.setVisibility(View.VISIBLE);
        emptyStateTextView.setVisibility(View.GONE);

        SupabaseManager.getInstance().select(
                "posts",
                "order=created_at.desc",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() == 0) {
                            runOnUI(() -> {
                                progressBar.setVisibility(View.GONE);
                                emptyStateTextView.setVisibility(View.VISIBLE);
                            });
                            return;
                        }

                        postsList.clear();
                        for (int i = 0; i < results.length(); i++) {
                            try {
                                JSONObject obj = results.getJSONObject(i);
                                Post post = new Post();
                                post.setId(JsonUtils.string(obj, "id"));
                                post.setBusinessId(JsonUtils.string(obj, "business_id"));
                                post.setCaption(JsonUtils.string(obj, "caption"));
                                post.setImageUrl(JsonUtils.string(obj, "image_url"));
                                post.setThumbnailUrl(JsonUtils.string(obj, "thumbnail_url"));
                                post.setImageCount(obj.optInt("image_count", 1));
                                post.setLikes(obj.optInt("likes_count", 0));
                                post.setBusinessName("");
                                postsList.add(post);
                            } catch (Exception e) {
                                android.util.Log.e("FeedFragment", "Parse error: " + e.getMessage());
                            }
                        }

                        runOnUI(() -> {
                            progressBar.setVisibility(View.GONE);
                            postAdapter.notifyDataSetChanged();
                        });

                        enrichPostsWithBusinessNames();
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> {
                            progressBar.setVisibility(View.GONE);
                            emptyStateTextView.setVisibility(View.VISIBLE);
                            Toast.makeText(getContext(), getString(R.string.failed_to_load_posts_simple), Toast.LENGTH_SHORT).show();
                        });
                    }
                }
        );
    }

    private void enrichPostsWithBusinessNames() {
        List<Post> posts = postsList;
        List<String> ids = new ArrayList<>();
        for (Post post : posts) {
            String id = post.getBusinessId();
            if (id != null && !id.isEmpty() && !ids.contains(id)) ids.add(id);
        }
        for (int start = 0; start < ids.size(); start += NAMES_CHUNK) {
            loadBusinessNames(posts, ids.subList(start, Math.min(start + NAMES_CHUNK, ids.size())));
        }
    }

    private void loadBusinessNames(List<Post> posts, List<String> ids) {
        SupabaseManager.getInstance().select(
                "businesses",
                "id=in.(" + String.join(",", ids) + ")&select=id,name",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        Map<String, String> names = new HashMap<>();
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject row = results.optJSONObject(i);
                            if (row != null) names.put(JsonUtils.string(row, "id"), JsonUtils.string(row, "name"));
                        }
                        for (Post post : posts) {
                            String name = names.get(post.getBusinessId());
                            if (name != null) post.setBusinessName(name);
                        }
                        runOnUI(() -> postAdapter.notifyDataSetChanged());
                    }

                    @Override public void onError(String error) {}
                }
        );
    }

    private void openBusinessDisplay(String businessId) {
        if (businessId == null || businessId.isEmpty()) return;

        SupabaseManager.getInstance().select(
                "businesses",
                "id=eq." + businessId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            JSONObject row = results.optJSONObject(0);
                            if (row == null || getParentFragmentManager().isStateSaved()) return;
                            Business business = BusinessMapper.fromJson(requireContext(), row);
                            getParentFragmentManager().beginTransaction()
                                    .replace(R.id.fragment_container, BusinessDisplayFragment.newInstance(business))
                                    .addToBackStack(null)
                                    .commit();
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() ->
                                Toast.makeText(getContext(), getString(R.string.error_loading_business), Toast.LENGTH_SHORT).show());
                    }
                }
        );
    }
}
