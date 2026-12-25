package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.PostAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.models.Post;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class FeedFragment extends Fragment {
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
                                post.setId(obj.optString("id"));
                                post.setBusinessId(obj.optString("business_id"));
                                post.setCaption(obj.optString("caption"));
                                post.setImageUrl(obj.optString("image_url"));
                                post.setThumbnailUrl(obj.optString("thumbnail_url"));
                                post.setImageCount(obj.optInt("image_count", 1));
                                post.setLikes(obj.optInt("likes_count", 0));
                                post.setBusinessName("...");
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
                            android.util.Log.e("FeedFragment", "Error loading posts: " + error);
                        });
                    }
                }
        );
    }

    private void enrichPostsWithBusinessNames() {
        for (Post post : postsList) {
            if (post.getBusinessId() == null || post.getBusinessId().isEmpty()) continue;

            SupabaseManager.getInstance().select(
                    "businesses",
                    "id=eq." + post.getBusinessId() + "&select=name",
                    new SupabaseManager.SelectCallback() {
                        @Override
                        public void onSuccess(JSONArray results) {
                            if (results.length() > 0) {
                                try {
                                    String name = results.getJSONObject(0).optString("name", getString(R.string.unknown_business));
                                    post.setBusinessName(name);
                                    runOnUI(() -> postAdapter.notifyDataSetChanged());
                                } catch (Exception e) {}
                            }
                        }
                        @Override public void onError(String error) {}
                    }
            );
        }
    }

    private void openBusinessDisplay(String businessId) {
        if (businessId == null || businessId.isEmpty()) return;

        SupabaseManager.getInstance().select(
                "businesses",
                "id=eq." + businessId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        if (results.length() == 0) return;
                        try {
                            JSONObject obj = results.getJSONObject(0);
                            Business business = new Business();
                            business.setId(obj.optString("id"));
                            business.setName(obj.optString("name"));
                            business.setDescription(obj.optString("description"));
                            business.setAddress(obj.optString("address"));
                            business.setPhone(obj.optString("phone"));
                            business.setEmail(obj.optString("email"));
                            business.setCategory(obj.optString("category"));
                            business.setFollowers(obj.optInt("followers", 0));
                            business.setRating(obj.optInt("rating_sum", 0));
                            business.setRatingCount(obj.optInt("rating_count", 0));
                            business.setProfileImageUrl(obj.optString("profile_image_url"));

                            runOnUI(() -> {
                                BusinessDisplayFragment fragment = BusinessDisplayFragment.newInstance(business);
                                getParentFragmentManager().beginTransaction()
                                        .replace(R.id.fragment_container, fragment)
                                        .addToBackStack(null)
                                        .commit();
                            });
                        } catch (Exception e) {
                            android.util.Log.e("FeedFragment", "Parse error: " + e.getMessage());
                        }
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() ->
                                Toast.makeText(getContext(), getString(R.string.error_loading_business), Toast.LENGTH_SHORT).show());
                    }
                }
        );
    }

    private void runOnUI(Runnable action) {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(action);
        }
    }
}