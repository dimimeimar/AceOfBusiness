package com.project.aceofbusiness.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.project.aceofbusiness.R;
import com.project.aceofbusiness.adapters.PostAdapter;
import com.project.aceofbusiness.managers.SupabaseManager;
import com.project.aceofbusiness.models.Business;
import com.project.aceofbusiness.models.Post;
import com.project.aceofbusiness.utils.BusinessMapper;
import com.project.aceofbusiness.utils.JsonUtils;
import com.project.aceofbusiness.utils.AppCache;
import com.project.aceofbusiness.utils.ImageRatios;
import com.project.aceofbusiness.utils.Screens;
import com.project.aceofbusiness.adapters.CategoryAdapter;
import com.project.aceofbusiness.ui.activities.HomeActivity;
import com.project.aceofbusiness.utils.CategoryUtils;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class FeedFragment extends BaseFragment {
    private static final int[] QUICK_CATEGORIES = {13, 14, 15, 16, 0, 21, 12, 1};
    private static final int BUSINESS_CHUNK = 100;
    private static final int FIRST_SCREEN_POSTS = 8;
    private static final int PRELOADED_POSTS = 40;
    private static final long IMAGE_WAIT_MS = 2500;

    private RecyclerView postsRecyclerView;
    private PostAdapter postAdapter;
    private SwipeRefreshLayout feedRefresh;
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
        setupCategoryChips(view.findViewById(R.id.categoryChips));
        loadPosts();
        return view;
    }

    private void initializeViews(View view) {
        postsRecyclerView = view.findViewById(R.id.postsRecyclerView);
        progressBar = view.findViewById(R.id.progressBar);
        emptyStateTextView = view.findViewById(R.id.emptyStateTextView);
        feedRefresh = view.findViewById(R.id.feedRefresh);
        feedRefresh.setColorSchemeResources(R.color.on_accent);
        feedRefresh.setProgressBackgroundColorSchemeResource(R.color.accent);
        feedRefresh.setOnRefreshListener(this::loadPosts);
    }

    private void setupCategoryChips(LinearLayout container) {
        String[] categories = getResources().getStringArray(R.array.categories);
        for (int index : QUICK_CATEGORIES) {
            addChip(container, CategoryUtils.display(categories[index]), v -> {
                if (getActivity() instanceof CategoryAdapter.OnCategoryClickListener) {
                    ((CategoryAdapter.OnCategoryClickListener) getActivity()).onCategoryClick(categories[index], index);
                }
            });
        }
        addChip(container, getString(R.string.all_categories), v -> {
            if (getActivity() instanceof HomeActivity) ((HomeActivity) getActivity()).openCategories();
        });
    }

    private void addChip(LinearLayout container, String text, View.OnClickListener listener) {
        Button chip = (Button) getLayoutInflater().inflate(R.layout.item_chip, container, false);
        chip.setText(text);
        chip.setOnClickListener(listener);
        container.addView(chip);
    }

    private void setupRecyclerView() {
        postsRecyclerView.setLayoutManager(
                new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL));
        postsRecyclerView.setItemAnimator(null);
        postsRecyclerView.setHasFixedSize(true);
        postAdapter = new PostAdapter(getContext(), AppCache.getFeed(), post -> openBusinessDisplay(post.getBusinessId()));
        postsRecyclerView.setAdapter(postAdapter);
    }

    public void refresh() {
        if (getView() == null) return;
        postsRecyclerView.smoothScrollToPosition(0);
        loadPosts();
    }

    private void loadPosts() {
        progressBar.setVisibility(postAdapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        emptyStateTextView.setVisibility(View.GONE);

        SupabaseManager.getInstance().select(
                "posts",
                "order=created_at.desc",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        List<Post> posts = new ArrayList<>();
                        for (int i = 0; i < results.length(); i++) {
                            JSONObject row = results.optJSONObject(i);
                            if (row != null) posts.add(parsePost(row));
                        }
                        runOnUI(() -> loadBusinesses(posts));
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> {
                            feedRefresh.setRefreshing(false);
                            progressBar.setVisibility(View.GONE);
                            if (postAdapter.getItemCount() == 0) emptyStateTextView.setVisibility(View.VISIBLE);
                            Toast.makeText(getContext(), getString(R.string.failed_to_load_posts_simple), Toast.LENGTH_SHORT).show();
                        });
                    }
                }
        );
    }

    private Post parsePost(JSONObject row) {
        Post post = new Post();
        post.setId(JsonUtils.string(row, "id"));
        post.setBusinessId(JsonUtils.string(row, "business_id"));
        post.setCaption(JsonUtils.string(row, "caption"));
        post.setImageUrl(JsonUtils.string(row, "image_url"));
        post.setThumbnailUrl(JsonUtils.string(row, "thumbnail_url"));
        post.setImageCount(row.optInt("image_count", 1));
        post.setLikes(row.optInt("likes_count", 0));
        return post;
    }

    private void loadBusinesses(List<Post> posts) {
        Set<String> ids = new LinkedHashSet<>();
        for (Post post : posts) {
            if (!post.getBusinessId().isEmpty()) ids.add(post.getBusinessId());
        }
        loadBusinessChunk(posts, new ArrayList<>(ids), 0);
    }

    private void loadBusinessChunk(List<Post> posts, List<String> ids, int start) {
        if (start >= ids.size()) {
            prepareImages(posts);
            return;
        }
        int end = Math.min(start + BUSINESS_CHUNK, ids.size());

        SupabaseManager.getInstance().select(
                "businesses",
                "id=in.(" + String.join(",", ids.subList(start, end)) + ")",
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            AppCache.putBusinesses(BusinessMapper.fromJson(requireContext(), results));
                            loadBusinessChunk(posts, ids, end);
                        });
                    }

                    @Override
                    public void onError(String error) {
                        runOnUI(() -> loadBusinessChunk(posts, ids, end));
                    }
                }
        );
    }

    private void prepareImages(List<Post> posts) {
        List<String> urls = new ArrayList<>();
        for (Post post : posts) {
            Business business = AppCache.getBusiness(post.getBusinessId());
            post.setBusinessName(business != null ? business.getName() : "");
            urls.add(post.getThumbnailUrl());
        }

        int visible = Math.min(FIRST_SCREEN_POSTS, urls.size());
        ImageRatios.resolve(requireContext(), urls.subList(0, visible), IMAGE_WAIT_MS, () -> runOnUI(() -> {
            showPosts(posts);
            int next = Math.min(PRELOADED_POSTS, urls.size());
            ImageRatios.resolve(requireContext(), urls.subList(visible, next), IMAGE_WAIT_MS, () -> { });
        }));
    }

    private void showPosts(List<Post> posts) {
        boolean atTop = !postsRecyclerView.canScrollVertically(-1);
        AppCache.setFeed(posts);
        feedRefresh.setRefreshing(false);
        progressBar.setVisibility(View.GONE);
        emptyStateTextView.setVisibility(posts.isEmpty() ? View.VISIBLE : View.GONE);
        postAdapter.submit(posts);
        if (atTop) postsRecyclerView.scrollToPosition(0);
    }

    private void openBusinessDisplay(String businessId) {
        if (businessId == null || businessId.isEmpty()) return;

        Business cached = AppCache.getBusiness(businessId);
        if (cached != null) {
            showBusiness(cached);
            return;
        }

        SupabaseManager.getInstance().select(
                "businesses",
                "id=eq." + businessId,
                new SupabaseManager.SelectCallback() {
                    @Override
                    public void onSuccess(JSONArray results) {
                        runOnUI(() -> {
                            JSONObject row = results.optJSONObject(0);
                            if (row != null) showBusiness(BusinessMapper.fromJson(requireContext(), row));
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

    private void showBusiness(Business business) {
        Screens.open(getParentFragmentManager(), BusinessDisplayFragment.newInstance(business), "business_display_fragment");
    }
}
