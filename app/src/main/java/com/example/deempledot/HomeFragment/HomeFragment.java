package com.example.deempledot.HomeFragment;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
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
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.CompositePageTransformer;
import androidx.viewpager2.widget.MarginPageTransformer;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.example.deempledot.AddressBookActivity.AddressBookActivity;
import com.example.deempledot.AddressBookActivity.AddressModel;
import com.example.deempledot.Banner.Banner;
import com.example.deempledot.Banner.BannerAdapter;
import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.CategoryFragment.Category;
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
import com.google.android.material.card.MaterialCardView;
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

    // UI Components
    private ViewPager2 viewPagerBanner;
    private TabLayout tabIndicator;
    private RecyclerView rvCategories, rvDiscountBanners, rvNewArrivals, rvBestSelling, rvVideoImages;
    private TextView tvHeaderAddress;
    private ImageView imgTrendingBanner;
    private ImageView iconBlink, btnCart;
    private MaterialCardView searchCard;
    private View layoutAddressHeader; // Clickable address area

    // Adapters & Lists
    private BannerAdapter bannerAdapter;
    private final List<Banner> bannerList = new ArrayList<>();

    private DiscountBannerAdapter discountAdapter;
    private final List<DiscountBanner> discountList = new ArrayList<>();

    private VideoImageAdapter videoImageAdapter;
    private final List<VideoImageModel> videoImageList = new ArrayList<>();

    private ProductAdapter adapterNewArrivals, adapterBestSelling;
    private final List<Product> listNewArrivals = new ArrayList<>();
    private final List<Product> listBestSelling = new ArrayList<>();
    private final ArrayList<String> idListNewArrivals = new ArrayList<>();
    private final ArrayList<String> idListBestSelling = new ArrayList<>();

    private HomeCategoryAdapter categoryAdapter;
    private final List<Category> categoryList = new ArrayList<>();

    // Logic Variables
    private DatabaseReference userAddressRef;
    private String currentAddressId = null;
    private final Handler sliderHandler = new Handler(Looper.getMainLooper());
    private Runnable sliderRunnable;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) checkGpsAndStartTracking();
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_home, container, false);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        initViews(root);
        startBlinkAnimation();
        setupSearchLogic();

        fetchCategories();
        setupMainBanner();
        setupDiscountBanners();
        setupProductLists();

        setupLocationLogic();
        checkUserAddressStatus();

        return root;
    }

    private void initViews(View root) {
        viewPagerBanner = root.findViewById(R.id.viewPagerBanner);
        tabIndicator = root.findViewById(R.id.tabIndicator);
        rvCategories = root.findViewById(R.id.rvCategories);
        rvDiscountBanners = root.findViewById(R.id.rvDiscountBanners);
        tvHeaderAddress = root.findViewById(R.id.tvHeaderAddress);
        searchCard = root.findViewById(R.id.searchCard);
        imgTrendingBanner = root.findViewById(R.id.imgTrendingBanner);
        rvBestSelling = root.findViewById(R.id.rvBestSelling);
        iconBlink = root.findViewById(R.id.iconBlink); // This is the Heart Icon
        btnCart = root.findViewById(R.id.btnCart); // This is the Cart Icon
        rvVideoImages = root.findViewById(R.id.rvVideoImages);
        rvNewArrivals = root.findViewById(R.id.rvNewArrivals);
        layoutAddressHeader = root.findViewById(R.id.layoutAddressHeader);

        // Click Listeners
        root.findViewById(R.id.btnViewAllNewArrivals).setOnClickListener(v -> openProductList("New Arrivals", idListNewArrivals));
        root.findViewById(R.id.btnViewAllBestSelling).setOnClickListener(v -> openProductList("Best Selling", idListBestSelling));

        layoutAddressHeader.setOnClickListener(v -> startActivity(new Intent(getActivity(), AddressBookActivity.class)));

        btnCart.setOnClickListener(v -> startActivity(new Intent(getActivity(), CartActivity.class)));

        // Wishlist click (optional, if you have WishlistActivity)
        iconBlink.setOnClickListener(v -> Toast.makeText(getContext(), "Wishlist clicked", Toast.LENGTH_SHORT).show());
    }

    private void setupSearchLogic() {
        if (searchCard != null) {
            searchCard.setOnClickListener(v -> {
                Intent intent = new Intent(getContext(), ProductListActivity.class);
                intent.putExtra("title", "Search");
                intent.putExtra("isSearchMode", true);
                startActivity(intent);
            });
        }
    }

    private void startBlinkAnimation() {
        if (iconBlink == null) return;
        // Subtle Pulse Animation for the Heart Icon
        ObjectAnimator scaleDown = ObjectAnimator.ofPropertyValuesHolder(
                iconBlink,
                PropertyValuesHolder.ofFloat("scaleX", 1.1f),
                PropertyValuesHolder.ofFloat("scaleY", 1.1f));
        scaleDown.setDuration(1000);
        scaleDown.setRepeatCount(ObjectAnimator.INFINITE);
        scaleDown.setRepeatMode(ObjectAnimator.REVERSE);
        scaleDown.start();
    }

    private void setupMainBanner() {
        bannerAdapter = new BannerAdapter(requireContext(), bannerList, this::handleMainBannerClick);
        viewPagerBanner.setAdapter(bannerAdapter);

        // Banner Animation and Spacing
        viewPagerBanner.setClipToPadding(false);
        viewPagerBanner.setClipChildren(false);
        viewPagerBanner.setOffscreenPageLimit(3);

        CompositePageTransformer compositePageTransformer = new CompositePageTransformer();
        compositePageTransformer.addTransformer(new MarginPageTransformer(24)); // Gap between banner items
        compositePageTransformer.addTransformer((page, position) -> {
            float r = 1 - Math.abs(position);
            page.setScaleY(0.90f + r * 0.10f); // Scale effect
        });
        viewPagerBanner.setPageTransformer(compositePageTransformer);

        // Link Indicator
        new TabLayoutMediator(tabIndicator, viewPagerBanner, (tab, position) -> {}).attach();

        FirebaseDatabase.getInstance().getReference("Banners").addValueEventListener(new ValueEventListener() {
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

    // ... [Rest of the methods: setupDiscountBanners, setupProductLists, etc. remain the same as previous correct version] ...
    // Just ensure the Location logic updates the tvHeaderAddress properly

    private void setupDiscountBanners() {
        rvDiscountBanners.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        discountAdapter = new DiscountBannerAdapter(requireContext(), discountList, this::handleDiscountBannerClick);
        rvDiscountBanners.setAdapter(discountAdapter);

        FirebaseDatabase.getInstance().getReference("DiscountBanners").addValueEventListener(new ValueEventListener() {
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

    private void setupProductLists() {
        adapterNewArrivals = new ProductAdapter(listNewArrivals, this::onProductClicked);
        rvNewArrivals.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvNewArrivals.setAdapter(adapterNewArrivals);

        adapterBestSelling = new ProductAdapter(listBestSelling, this::onProductClicked);
        rvBestSelling.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvBestSelling.setAdapter(adapterBestSelling);

        fetchSectionData("HomeNewArrivals", listNewArrivals, adapterNewArrivals, idListNewArrivals);
        fetchSectionData("HomeBestSelling", listBestSelling, adapterBestSelling, idListBestSelling);
        fetchVideoBannerData();

        videoImageAdapter = new VideoImageAdapter(videoImageList, model -> {
            if (model.productList != null) openProductList(model.title, new ArrayList<>(model.productList.keySet()));
        });
        rvVideoImages.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvVideoImages.setAdapter(videoImageAdapter);
    }

    // Helper methods... (Same as before)

    private void fetchVideoBannerData() {
        DatabaseReference trendingRef = FirebaseDatabase.getInstance().getReference("VideoBanners").child("banner_1");
        trendingRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded() || !snapshot.exists()) return;
                String imageUrl = snapshot.child("imageUrl").getValue(String.class);
                if (imageUrl == null) imageUrl = snapshot.child("videoUrl").getValue(String.class);
                if (imageUrl != null && imgTrendingBanner != null) {
                    Glide.with(requireContext()).load(imageUrl).centerCrop().into(imgTrendingBanner);
                }
                videoImageList.clear();
                for (DataSnapshot ds : snapshot.child("imagesList").getChildren()) {
                    VideoImageModel model = ds.getValue(VideoImageModel.class);
                    if (model != null) videoImageList.add(model);
                }
                videoImageAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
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
            productsRef.child(ids.get(i)).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Product p = snapshot.getValue(Product.class);
                    if (p != null) { p.setId(snapshot.getKey()); targetList.add(p); adapter.notifyDataSetChanged(); }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    // ... [Rest of Helper methods: startAutoSlide, onProductClicked, handleMainBannerClick, Location Logic] ...
    // ... [Include all from previous response] ...
    // Note: I've included the critical initViews and setupMainBanner changes above.

    // Quick Location Logic Refresh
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

    private void updateLiveLocation(double lat, double lng) {
        Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                String fullAddress = addresses.get(0).getAddressLine(0);
                tvHeaderAddress.setText(fullAddress); // Updates the UI
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    // ... [Rest of methods remain unchanged] ...

    private void fetchCategories() {
        categoryAdapter = new HomeCategoryAdapter(requireContext(), categoryList);
        rvCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvCategories.setAdapter(categoryAdapter);
        FirebaseDatabase.getInstance().getReference("Categories").addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                categoryList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Category cat = ds.getValue(Category.class);
                    if (cat != null) { cat.setId(ds.getKey()); categoryList.add(cat); }
                }
                categoryAdapter.notifyDataSetChanged();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private void startAutoSlide() {
        sliderRunnable = () -> {
            if (viewPagerBanner != null && bannerAdapter.getItemCount() > 0) {
                int next = (viewPagerBanner.getCurrentItem() + 1) % bannerAdapter.getItemCount();
                viewPagerBanner.setCurrentItem(next, true);
            }
            sliderHandler.postDelayed(sliderRunnable, 5000);
        };
        sliderHandler.postDelayed(sliderRunnable, 5000);
    }

    private void onProductClicked(Product product) {
        Intent intent = new Intent(getActivity(), ProductDetailsActivity.class);
        intent.putExtra("productId", product.getId());
        startActivity(intent);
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

    private void checkUserAddressStatus() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        userAddressRef = FirebaseDatabase.getInstance().getReference("Users")
                .child(FirebaseAuth.getInstance().getCurrentUser().getUid()).child("Addresses");
        userAddressRef.limitToFirst(1).addValueEventListener(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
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
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            checkGpsAndStartTracking();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void checkGpsAndStartTracking() {
        LocationManager lm = (LocationManager) requireContext().getSystemService(Context.LOCATION_SERVICE);
        if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) startContinuousTracking();
        else startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
    }

    private void startContinuousTracking() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;
        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 30000).setMinUpdateIntervalMillis(15000).build();
        fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper());
    }

    private void saveDetectedAddressToFirebase(Address addr, double lat, double lng) {
        String id = userAddressRef.push().getKey();
        AddressModel model = new AddressModel(id, addr.getAddressLine(0), "Current Location", "",
                addr.getLocality(), addr.getPostalCode(), "Home", lat, lng);
        if (id != null) userAddressRef.child(id).setValue(model);
    }

    @Override
    public void onPause() {
        super.onPause();
        sliderHandler.removeCallbacks(sliderRunnable);
        if (fusedLocationClient != null) fusedLocationClient.removeLocationUpdates(locationCallback);
    }

    @Override
    public void onResume() {
        super.onResume();
        sliderHandler.postDelayed(sliderRunnable, 5000);
        startContinuousTracking();
    }

    // Inner Class: Category Adapter
    public static class HomeCategoryAdapter extends RecyclerView.Adapter<HomeCategoryAdapter.ViewHolder> {
        private Context context;
        private List<Category> list;
        public HomeCategoryAdapter(Context context, List<Category> list) { this.context = context; this.list = list; }

        @NonNull @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(context).inflate(R.layout.item_home_category, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Category item = list.get(position);
            holder.tvName.setText(item.getName());
            Glide.with(context).load(item.getIcon()).placeholder(R.drawable.ic_category).into(holder.imgIcon);
            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(context, ProductListActivity.class);
                intent.putExtra("title", item.getName());
                context.startActivity(intent);
            });
        }
        @Override public int getItemCount() { return list.size(); }
        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName; ImageView imgIcon;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvCategoryName);
                imgIcon = itemView.findViewById(R.id.imgCategory);
            }
        }
    }
}