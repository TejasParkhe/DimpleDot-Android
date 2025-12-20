package com.example.deempledot.HomeFragment;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.example.deempledot.AddressBookActivity.AddressBookActivity;
import com.example.deempledot.AddressBookActivity.AddressModel;
import com.example.deempledot.Banner.Banner;
import com.example.deempledot.Banner.BannerAdapter;
import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.DiscountBanner.DiscountBanner;
import com.example.deempledot.DiscountBanner.DiscountBannerAdapter;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductAdapter;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.ProductListActivity.ProductListActivity;
import com.example.deempledot.R;
import com.example.deempledot.VideoImageModel.VideoImageAdapter;
import com.example.deempledot.VideoImageModel.VideoImageModel;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HomeFragment extends Fragment {

    // Views
    private ViewPager2 viewPagerBanner;
    private TabLayout tabIndicator;
    private RecyclerView rvDiscountBanners, rvNewArrivals, rvBestSelling, rvVideoImages;
    private TextView tvHeaderAddress;
    private VideoView videoViewBanner;
    private ProgressBar videoLoader;

    // Adapters & Lists
    private BannerAdapter bannerAdapter;
    private final List<Banner> bannerList = new ArrayList<>();
    private DiscountBannerAdapter discountAdapter;
    private final List<DiscountBanner> discountList = new ArrayList<>();
    private VideoImageAdapter videoImageAdapter;
    private final List<VideoImageModel> videoImageList = new ArrayList<>();

    // Sections
    private ProductAdapter adapterNewArrivals, adapterBestSelling;
    private final List<Product> listNewArrivals = new ArrayList<>();
    private final List<Product> listBestSelling = new ArrayList<>();
    private final ArrayList<String> idListNewArrivals = new ArrayList<>();
    private final ArrayList<String> idListBestSelling = new ArrayList<>();

    // Firebase & Handlers
    private DatabaseReference bannersRef, discountRef, userAddressRef;
    private String currentAddressId = null;
    private final Handler sliderHandler = new Handler(Looper.getMainLooper());
    private Runnable sliderRunnable;

    // Location
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) checkGpsAndStartTracking();
                else if (tvHeaderAddress != null) tvHeaderAddress.setText("Permission Denied (Tap to set)");
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_home, container, false);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
        initViews(root);
        setupMainBanner();
        setupDiscountBanners();
        setupLocationLogic();
        checkUserAddressStatus();
        return root;
    }

    private void initViews(View root) {
        viewPagerBanner = root.findViewById(R.id.viewPagerBanner);
        tabIndicator = root.findViewById(R.id.tabIndicator);
        rvDiscountBanners = root.findViewById(R.id.rvDiscountBanners);
        tvHeaderAddress = root.findViewById(R.id.tvHeaderAddress);
        videoViewBanner = root.findViewById(R.id.videoViewBanner);
        videoLoader = root.findViewById(R.id.videoLoader);
        rvVideoImages = root.findViewById(R.id.rvVideoImages);

        // Sections setup
        rvNewArrivals = root.findViewById(R.id.rvNewArrivals);
        rvBestSelling = root.findViewById(R.id.rvBestSelling);

        adapterNewArrivals = new ProductAdapter(listNewArrivals, this::onProductClicked);
        rvNewArrivals.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvNewArrivals.setAdapter(adapterNewArrivals);

        adapterBestSelling = new ProductAdapter(listBestSelling, this::onProductClicked);
        rvBestSelling.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvBestSelling.setAdapter(adapterBestSelling);

        // Video Image scroller setup
        videoImageAdapter = new VideoImageAdapter(videoImageList, model -> {
            if (model.productList != null) {
                ArrayList<String> pIds = new ArrayList<>(model.productList.keySet());
                openProductList(model.title, pIds);
            }
        });
        rvVideoImages.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvVideoImages.setAdapter(videoImageAdapter);

        // Click listeners
        root.findViewById(R.id.btnViewAllNewArrivals).setOnClickListener(v -> openProductList("New Arrivals", idListNewArrivals));
        root.findViewById(R.id.btnViewAllBestSelling).setOnClickListener(v -> openProductList("Best Selling", idListBestSelling));
        root.findViewById(R.id.layoutAddressHeader).setOnClickListener(v -> startActivity(new Intent(getActivity(), AddressBookActivity.class)));
        root.findViewById(R.id.btnCart).setOnClickListener(v -> startActivity(new Intent(getActivity(), CartActivity.class)));

        // Fetch Section Data
        fetchSectionData("HomeNewArrivals", listNewArrivals, adapterNewArrivals, idListNewArrivals);
        fetchSectionData("HomeBestSelling", listBestSelling, adapterBestSelling, idListBestSelling);
        fetchVideoBannerData();
    }

    private void onProductClicked(Product product) {
        Intent intent = new Intent(getActivity(), ProductDetailsActivity.class);
        intent.putExtra("productId", product.getId());
        startActivity(intent);
    }

    private void fetchSectionData(String nodeName, List<Product> targetList, ProductAdapter adapter, ArrayList<String> idStore) {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference(nodeName).child("productList");
        ref.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                idStore.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String pId = ds.getValue(String.class);
                    if (pId != null) idStore.add(pId);
                }
                loadLimitedProducts(idStore, targetList, adapter);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadLimitedProducts(List<String> ids, List<Product> targetList, ProductAdapter adapter) {
        DatabaseReference productsRef = FirebaseDatabase.getInstance().getReference("Products");
        targetList.clear();
        int limit = Math.min(ids.size(), 7);
        for (int i = 0; i < limit; i++) {
            String productId = ids.get(i);
            productsRef.child(productId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Product p = snapshot.getValue(Product.class);
                    if (p != null) {
                        p.setId(snapshot.getKey());
                        targetList.add(p);
                        adapter.notifyDataSetChanged();
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    private void fetchVideoBannerData() {
        DatabaseReference videoRef = FirebaseDatabase.getInstance().getReference("VideoBanners").child("banner_1");
        videoRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || !snapshot.exists()) return;
                String videoUrl = snapshot.child("videoUrl").getValue(String.class);
                if (videoUrl != null) playBannerVideo(videoUrl);

                videoImageList.clear();
                DataSnapshot imagesSnapshot = snapshot.child("imagesList");
                for (DataSnapshot ds : imagesSnapshot.getChildren()) {
                    VideoImageModel model = ds.getValue(VideoImageModel.class);
                    if (model != null) videoImageList.add(model);
                }
                videoImageAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void playBannerVideo(String url) {
        videoLoader.setVisibility(View.VISIBLE);
        videoViewBanner.setVideoPath(url);
        videoViewBanner.setOnPreparedListener(mp -> {
            videoLoader.setVisibility(View.GONE);
            mp.setLooping(true);
            mp.setVolume(0, 0);
            videoViewBanner.start();
        });
    }

    // --- Location Tracking ---
    private void setupLocationLogic() {
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (!isAdded() || getContext() == null) return;
                for (android.location.Location location : locationResult.getLocations()) {
                    if (location != null) updateLiveLocation(location.getLatitude(), location.getLongitude());
                }
            }
        };
    }

    private void checkUserAddressStatus() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        userAddressRef = FirebaseDatabase.getInstance().getReference("Users")
                .child(FirebaseAuth.getInstance().getCurrentUser().getUid()).child("Addresses");
        userAddressRef.limitToFirst(1).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || getContext() == null) return;
                if (snapshot.exists()) {
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        currentAddressId = ds.getKey();
                        String fullAddr = ds.child("fullAddress").getValue(String.class);
                        if (fullAddr != null) tvHeaderAddress.setText(fullAddr);
                    }
                }
                requestLocationPermission();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void requestLocationPermission() {
        Context context = getContext();
        if (context == null || !isAdded()) return;
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            checkGpsAndStartTracking();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void checkGpsAndStartTracking() {
        Context context = getContext();
        if (context == null || !isAdded()) return;
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) startContinuousTracking();
        else startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
    }

    private void startContinuousTracking() {
        Context context = getContext();
        if (context == null || !isAdded() || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 30000).setMinUpdateIntervalMillis(15000).build();
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
    }

    private void updateLiveLocation(double lat, double lng) {
        Context context = getContext();
        if (context == null || !isAdded()) return;
        Geocoder geocoder = new Geocoder(context, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                String fullAddress = addr.getAddressLine(0);
                tvHeaderAddress.setText(fullAddress);
                if (currentAddressId != null) {
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("latitude", lat);
                    updates.put("longitude", lng);
                    updates.put("fullAddress", fullAddress);
                    userAddressRef.child(currentAddressId).updateChildren(updates);
                } else {
                    saveDetectedAddressToFirebase(addr, lat, lng);
                }
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void saveDetectedAddressToFirebase(Address addr, double lat, double lng) {
        String id = userAddressRef.push().getKey();
        String fullAddr = addr.getAddressLine(0);
        String city = addr.getLocality() != null ? addr.getLocality() : "";
        String pin = addr.getPostalCode() != null ? addr.getPostalCode() : "";
        String road = addr.getThoroughfare() != null ? addr.getThoroughfare() : "";
        String house = addr.getSubThoroughfare() != null ? addr.getSubThoroughfare() : "Current Location";
        AddressModel model = new AddressModel(id, fullAddr, house, road, city, pin, "Home", lat, lng);
        if (id != null) userAddressRef.child(id).setValue(model);
    }

    // --- Banner & Navigation ---
    private void setupMainBanner() {
        bannerAdapter = new BannerAdapter(requireContext(), bannerList, this::handleMainBannerClick);
        viewPagerBanner.setAdapter(bannerAdapter);
        new TabLayoutMediator(tabIndicator, viewPagerBanner, (tab, position) -> {}).attach();
        bannersRef = FirebaseDatabase.getInstance().getReference("Banners");
        bannersRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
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
        rvDiscountBanners.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        discountAdapter = new DiscountBannerAdapter(requireContext(), discountList, this::handleDiscountBannerClick);
        rvDiscountBanners.setAdapter(discountAdapter);
        discountRef = FirebaseDatabase.getInstance().getReference("DiscountBanners");
        discountRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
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
            openProductList(banner.getTitle(), banner.getProductList() != null ? new ArrayList<>(banner.getProductList().values()) : null);
        }
    }

    private void handleDiscountBannerClick(DiscountBanner banner) {
        if (banner.getProductList() != null) openProductList(banner.getTitle(), new ArrayList<>(banner.getProductList().values()));
    }

    private void openProductList(String title, ArrayList<String> ids) {
        Intent intent = new Intent(getActivity(), ProductListActivity.class);
        intent.putExtra("title", title);
        intent.putStringArrayListExtra("productIds", ids);
        startActivity(intent);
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

    @Override public void onPause() {
        super.onPause();
        sliderHandler.removeCallbacks(sliderRunnable);
        if (fusedLocationClient != null) fusedLocationClient.removeLocationUpdates(locationCallback);
        if (videoViewBanner != null) videoViewBanner.pause();
    }

    @Override public void onResume() {
        super.onResume();
        sliderHandler.postDelayed(sliderRunnable, 4000);
        startContinuousTracking();
        if (videoViewBanner != null && !videoViewBanner.isPlaying()) videoViewBanner.start();
    }
}