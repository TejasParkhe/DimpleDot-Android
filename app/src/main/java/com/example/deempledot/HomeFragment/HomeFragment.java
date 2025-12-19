package com.example.deempledot.HomeFragment;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.example.deempledot.AddressBookActivity.AddressBookActivity;
import com.example.deempledot.Banner.Banner;
import com.example.deempledot.Banner.BannerAdapter;

import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.DiscountBanner.DiscountBanner;
import com.example.deempledot.DiscountBanner.DiscountBannerAdapter;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.ProductListActivity.ProductListActivity;
import com.example.deempledot.R;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    // Views
    private ViewPager2 viewPagerBanner;
    private TabLayout tabIndicator;
    private RecyclerView rvDiscountBanners;
    private TextView tvHeaderAddress;

    // Adapters & Lists
    private BannerAdapter bannerAdapter;
    private final List<Banner> bannerList = new ArrayList<>();
    private DiscountBannerAdapter discountAdapter;
    private final List<DiscountBanner> discountList = new ArrayList<>();

    // Firebase
    private DatabaseReference bannersRef, discountRef, userAddressRef;
    private final Handler sliderHandler = new Handler(Looper.getMainLooper());
    private Runnable sliderRunnable;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_home, container, false);

        initViews(root);
        setupMainBanner();
        setupDiscountBanners();
        loadUserAddress();

        return root;
    }

    private void initViews(View root) {
        viewPagerBanner = root.findViewById(R.id.viewPagerBanner);
        tabIndicator = root.findViewById(R.id.tabIndicator);
        rvDiscountBanners = root.findViewById(R.id.rvDiscountBanners);
        tvHeaderAddress = root.findViewById(R.id.tvHeaderAddress);

        root.findViewById(R.id.layoutAddressHeader).setOnClickListener(v ->
                startActivity(new Intent(getActivity(), AddressBookActivity.class)));

        root.findViewById(R.id.btnCart).setOnClickListener(v ->
                startActivity(new Intent(getActivity(), CartActivity.class)));
    }

    private void setupMainBanner() {
        bannerAdapter = new BannerAdapter(requireContext(), bannerList, this::handleMainBannerClick);
        viewPagerBanner.setAdapter(bannerAdapter);
        new TabLayoutMediator(tabIndicator, viewPagerBanner, (tab, position) -> {}).attach();

        bannersRef = FirebaseDatabase.getInstance().getReference("Banners");
        bannersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                bannerList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Banner b = ds.getValue(Banner.class);
                    if (b != null) { b.setId(ds.getKey()); bannerList.add(b); }
                }
                bannerAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
        startAutoSlide();
    }

    private void setupDiscountBanners() {
        // Grid Layout with span 2 for Side-by-Side (Left & Right)
        rvDiscountBanners.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        discountAdapter = new DiscountBannerAdapter(requireContext(), discountList, this::handleDiscountBannerClick);
        rvDiscountBanners.setAdapter(discountAdapter);

        discountRef = FirebaseDatabase.getInstance().getReference("DiscountBanners");
        discountRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                discountList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    DiscountBanner db = ds.getValue(DiscountBanner.class);
                    if (db != null) { db.setId(ds.getKey()); discountList.add(db); }
                }
                discountAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void handleMainBannerClick(Banner banner) {
        if (banner.hasSingleProduct()) {
            Intent intent = new Intent(getActivity(), ProductDetailsActivity.class);
            intent.putExtra("productId", banner.getProductId());
            startActivity(intent);
        } else {
            openProductList(banner.getTitle(), banner.getProductList() != null ?
                    new ArrayList<>(banner.getProductList().values()) : null);
        }
    }

    private void handleDiscountBannerClick(DiscountBanner banner) {
        if (banner.getProductList() != null) {
            openProductList(banner.getTitle(), new ArrayList<>(banner.getProductList().values()));
        }
    }

    private void openProductList(String title, ArrayList<String> ids) {
        Intent intent = new Intent(getActivity(), ProductListActivity.class);
        intent.putExtra("title", title);
        intent.putStringArrayListExtra("productIds", ids);
        startActivity(intent);
    }

    private void loadUserAddress() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        userAddressRef = FirebaseDatabase.getInstance().getReference("Users")
                .child(FirebaseAuth.getInstance().getCurrentUser().getUid()).child("Addresses");

        userAddressRef.limitToFirst(1).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        String fullAddr = ds.child("fullAddress").getValue(String.class);
                        if (fullAddr != null) tvHeaderAddress.setText(fullAddr);
                    }
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void startAutoSlide() {
        sliderRunnable = () -> {
            if (viewPagerBanner != null && bannerAdapter.getItemCount() > 0) {
                int next = (viewPagerBanner.getCurrentItem() + 1) % bannerAdapter.getItemCount();
                viewPagerBanner.setCurrentItem(next, true);
            }
            sliderHandler.postDelayed(sliderRunnable, 4000);
        };
        sliderHandler.postDelayed(sliderRunnable, 4000);
    }

    @Override public void onPause() { super.onPause(); sliderHandler.removeCallbacks(sliderRunnable); }
    @Override public void onResume() { super.onResume(); sliderHandler.postDelayed(sliderRunnable, 4000); }
}