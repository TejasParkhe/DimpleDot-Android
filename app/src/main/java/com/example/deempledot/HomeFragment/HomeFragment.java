package com.example.deempledot.HomeFragment;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2; // CORRECT IMPORT

import com.example.deempledot.Banner.Banner;
import com.example.deempledot.Banner.BannerAdapter;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.ProductListActivity.ProductListActivity;
import com.example.deempledot.R;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class HomeFragment extends Fragment {

    private static final String TAG = "HomeFragment";

    private ViewPager2 viewPagerBanner; // CHANGED: Use AndroidX ViewPager2
    private TabLayout tabIndicator;

    private BannerAdapter bannerAdapter;
    private final List<Banner> bannerList = new ArrayList<>();

    private final Handler sliderHandler = new Handler(Looper.getMainLooper());
    private Runnable sliderRunnable;

    private DatabaseReference bannersRef;

    public HomeFragment() { }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View root = inflater.inflate(R.layout.fragment_home, container, false);

        viewPagerBanner = root.findViewById(R.id.viewPagerBanner);
        tabIndicator = root.findViewById(R.id.tabIndicator);

        // Initialize adapter with click listener
        bannerAdapter = new BannerAdapter(requireContext(), bannerList, banner -> {
            handleBannerClick(banner);
        });
        viewPagerBanner.setAdapter(bannerAdapter);
        viewPagerBanner.setOffscreenPageLimit(1);

        // Set up tab indicator
        new TabLayoutMediator(tabIndicator, viewPagerBanner, (tab, position) -> {
            // No text needed, just the dots
        }).attach();

        // Firebase reference
        bannersRef = FirebaseDatabase.getInstance().getReference("Banners");

        loadBannersFromFirebase();
        setupAutoSlide();

        viewPagerBanner.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                // Reset auto-slide timer when user swipes
                sliderHandler.removeCallbacks(sliderRunnable);
                sliderHandler.postDelayed(sliderRunnable, 4000);
            }
        });

        return root;
    }

    private void handleBannerClick(Banner banner) {
        if (banner.hasSingleProduct()) {
            // Case 1: Single product banner - go directly to ProductDetailsActivity
            Log.d(TAG, "Single product banner clicked: " + banner.getProductId());
            Intent intent = new Intent(getActivity(), ProductDetailsActivity.class);
            intent.putExtra("productId", banner.getProductId());
            startActivity(intent);
        }
        else if (banner.hasMultipleProducts()) {
            // Case 2: Multiple products banner - go to ProductListActivity with filtered products
            Log.d(TAG, "Multiple products banner clicked with " + banner.getProductList().size() + " products");
            Intent intent = new Intent(getActivity(), ProductListActivity.class);

            // Pass the product IDs as an ArrayList
            Map<String, String> productListMap = banner.getProductList();
            ArrayList<String> productIds = new ArrayList<>(productListMap.values());
            intent.putStringArrayListExtra("productIds", productIds);

            // Pass banner title for the toolbar
            if (banner.getTitle() != null && !banner.getTitle().isEmpty()) {
                intent.putExtra("title", banner.getTitle());
            }
            startActivity(intent);
        }
        else {
            // Case 3: General banner - show all products
            Log.d(TAG, "General banner clicked");
            Intent intent = new Intent(getActivity(), ProductListActivity.class);
            if (banner.getTitle() != null && !banner.getTitle().isEmpty()) {
                intent.putExtra("title", banner.getTitle());
            }
            startActivity(intent);
        }
    }

    private void loadBannersFromFirebase() {
        bannersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                bannerList.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    try {
                        Banner banner = child.getValue(Banner.class);
                        if (banner != null) {
                            // Set the ID from Firebase key
                            banner.setId(child.getKey());

                            // Log for debugging
                            Log.d(TAG, "Banner loaded: " + banner.getId() +
                                    ", productId: " + banner.getProductId() +
                                    ", hasProductList: " + (banner.getProductList() != null));

                            bannerList.add(banner);
                        }
                    } catch (DatabaseException e) {
                        Log.e(TAG, "Skipping malformed banner entry: " + child.getKey(), e);
                    }
                }

                Log.d(TAG, "Total banners loaded: " + bannerList.size());
                bannerAdapter.notifyDataSetChanged();

                if (!bannerList.isEmpty()) {
                    viewPagerBanner.setCurrentItem(0, false);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Firebase error: " + error.getMessage());
            }
        });
    }

    private void setupAutoSlide() {
        sliderRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isAdded()) {
                    sliderHandler.postDelayed(this, 4000);
                    return;
                }

                int count = bannerAdapter.getItemCount();
                if (count > 0) {
                    int next = (viewPagerBanner.getCurrentItem() + 1) % count;
                    viewPagerBanner.setCurrentItem(next, true);
                }
                sliderHandler.postDelayed(this, 4000);
            }
        };

        sliderHandler.postDelayed(sliderRunnable, 4000);
    }

    @Override
    public void onPause() {
        super.onPause();
        sliderHandler.removeCallbacks(sliderRunnable);
    }

    @Override
    public void onResume() {
        super.onResume();
        sliderHandler.postDelayed(sliderRunnable, 4000);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        sliderHandler.removeCallbacks(sliderRunnable);
    }
}