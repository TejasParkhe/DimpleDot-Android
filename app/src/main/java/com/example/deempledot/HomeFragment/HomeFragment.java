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
import androidx.viewpager2.widget.ViewPager2;

import com.example.deempledot.Banner.Banner;
import com.example.deempledot.Banner.BannerAdapter;

import com.example.deempledot.ProductListActivity.ProductListActivity;
import com.example.deempledot.R;
// Removed unused imports: import com.google.android.material.tabs.TabLayout;
// Removed unused imports: import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private static final String TAG = "HomeFragment";

    private ViewPager2 viewPagerBanner;
    // Removed: private TabLayout tabIndicator;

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
        // Removed: tabIndicator = root.findViewById(R.id.tabIndicator); // No longer in XML

        // Adapter
        bannerAdapter = new BannerAdapter(requireContext(), bannerList, banner -> {
            // On click → open ProductListActivity
            Intent intent = new Intent(getActivity(), ProductListActivity.class);
            intent.putExtra("productId", banner.getProductId());
            startActivity(intent);
        });
        viewPagerBanner.setAdapter(bannerAdapter);
        viewPagerBanner.setOffscreenPageLimit(1);

        // Indicator logic is removed as the TabLayout has been removed.
        /*
        new TabLayoutMediator(tabIndicator, viewPagerBanner, (tab, position) -> {
            // just dots, no text
        }).attach();
        */

        // Firebase reference: root -> "banners"
        bannersRef = FirebaseDatabase.getInstance()
                .getReference("banners");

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

    private void loadBannersFromFirebase() {
        // This will update automatically when data changes
        bannersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                bannerList.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    Banner banner = child.getValue(Banner.class);
                    Log.d(TAG, "onDataChange: child = " + child.getKey() + ", value = " + child);
                    if (banner != null) {
                        bannerList.add(banner);
                    }
                }

                Log.d(TAG, "onDataChange: total banners = " + bannerList.size());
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
}