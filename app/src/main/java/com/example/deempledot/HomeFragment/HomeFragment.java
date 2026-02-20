package com.example.deempledot.HomeFragment;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.CompositePageTransformer;
import androidx.viewpager2.widget.MarginPageTransformer;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.example.deempledot.AddressBookActivity.AddressBookActivity;
import com.example.deempledot.Banner.Banner;
import com.example.deempledot.Banner.BannerAdapter;
import com.example.deempledot.CardItemsActivity.AddToCartAnimation;
import com.example.deempledot.CardItemsActivity.CartActivity;
import com.example.deempledot.CategoryFragment.Category;
import com.example.deempledot.CategoryFragment.CategoryItem;
import com.example.deempledot.CategoryFragment.SearchResult;
import com.example.deempledot.CategoryFragment.SearchResultsAdapter;
import com.example.deempledot.CategoryFragment.SubCategory;
import com.example.deempledot.DiscountBanner.DiscountBanner;
import com.example.deempledot.DiscountBanner.DiscountBannerAdapter;
import com.example.deempledot.ProductDetailsActivity.Product;
import com.example.deempledot.ProductDetailsActivity.ProductAdapter;
import com.example.deempledot.ProductDetailsActivity.ProductDetailsActivity;
import com.example.deempledot.ProductListActivity.ProductListActivity;
import com.example.deempledot.ProductListSideBar.ProductListSideBar;
import com.example.deempledot.R;
import com.example.deempledot.VideoImageModel.VideoImageAdapter;
import com.example.deempledot.VideoImageModel.VideoImageModel;
import com.example.deempledot.WishlistActivity.WishlistActivity;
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
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HomeFragment extends Fragment {

    // UI Components
    private ViewPager2 viewPagerBanner;
    private TabLayout tabIndicator;
    private RecyclerView rvCategories, rvDiscountBanners, rvSpecialOffers, rvNewArrivals, rvBestSelling, rvExtraSection, rvVideoImages;
    private RecyclerView rvDynamicSections;

    // Titles (Dynamic)
    private TextView tvTitleSpecialOffers, tvTitleNewArrivals, tvTitleBestSelling, tvTitleExtra, tvDiscountTitle, tvVideoBannerTitle, tvLogo;
    private View btnViewAllSpecial, btnViewAllNew, btnViewAllBest, btnViewAllExtra;

    // Layout Containers for Visibility Control
    private View layoutNewArrivals, layoutSpecialOffers, layoutBestSelling, layoutExtra;
    private View cardVideoBanner;

    private TextView tvHeaderAddress;
    private ImageView imgTrendingBanner, btnWishList, btnCart, btnVoiceSearch;
    private View layoutAddressHeader;
    private LinearLayout homeContentLayout;

    // Search
    private EditText etSearchInput;
    private ImageView btnCloseSearch;
    private RecyclerView rvSearchResults;
    private SearchResultsAdapter searchResultsAdapter;

    // Data Lists
    private List<SearchResult> categorySearchData = new ArrayList<>();
    private List<SearchResult> productSearchData = new ArrayList<>();
    private List<SearchResult> allSearchData = new ArrayList<>();
    private List<SearchResult> filteredResults = new ArrayList<>();

    // Banner Data
    private BannerAdapter bannerAdapter;
    private final List<Banner> bannerList = new ArrayList<>();

    // Video Data
    private VideoImageAdapter videoImageAdapter;
    private final List<VideoImageModel> videoImageList = new ArrayList<>();

    // Discount Data
    private DiscountBannerAdapter discountBannerAdapter;
    private final List<DiscountBanner> discountList = new ArrayList<>();

    // Section Data
    private HomeCategoryAdapter categoryAdapter;
    private final List<Category> categoryList = new ArrayList<>();

    // Dynamic Section Logic
    private HomeSectionAdapter homeSectionAdapter;
    private final List<HomeSectionModel> dynamicSectionList = new ArrayList<>();
    private final List<SectionStructure> rawSectionStructures = new ArrayList<>();
    private final Map<String, CategoryItem> allItemsMap = new HashMap<>();

    // Location & Banner
    private DatabaseReference userAddressRef;
    private final Handler sliderHandler = new Handler(Looper.getMainLooper());
    private Runnable sliderRunnable;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    // Activity Result Launchers
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) checkGpsAndStartTracking();
            });

    private final ActivityResultLauncher<Intent> voiceSearchLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (getActivity() != null && result.getResultCode() == getActivity().RESULT_OK && result.getData() != null) {
                    ArrayList<String> matches = result.getData().getStringArrayListExtra(
                            RecognizerIntent.EXTRA_RESULTS);
                    if (matches != null && !matches.isEmpty()) {
                        String voiceInput = matches.get(0);
                        etSearchInput.setText(voiceInput);
                        etSearchInput.setSelection(voiceInput.length());
                        performSearch(voiceInput);
                        showSearchMode(true);

                        // Visual feedback - reset mic icon
                        btnVoiceSearch.setImageResource(R.drawable.ic_mic);
                        btnVoiceSearch.clearColorFilter();
                    }
                }
            });

    private final ActivityResultLauncher<String> requestMicrophonePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    startVoiceSearch();
                } else {
                    Toast.makeText(getContext(), "Microphone permission is required for voice search",
                            Toast.LENGTH_SHORT).show();
                    // Reset mic icon
                    btnVoiceSearch.setImageResource(R.drawable.ic_mic);
                    btnVoiceSearch.clearColorFilter();
                }
            });

    public static class SectionStructure {
        String title;
        List<String> itemIds;

        SectionStructure(String title, List<String> itemIds) {
            this.title = title;
            this.itemIds = itemIds;
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_home, container, false);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        initViews(root);
        setupSearchLogic();
        setupVoiceSearch();

        // 1. Setup Basic Components
        setupMainBanner();
        fetchCategories();
        fetchDynamicStructure();
        fetchProductSections();
        fetchProductsForSearch();
        fetchVideoBannerData();
        setupDiscountBanners();

        // 2. Setup The Horizontal Product Sections
        setupDynamicProductSection("HomeSections/NewArrivals", layoutNewArrivals, tvTitleNewArrivals, rvNewArrivals, btnViewAllNew);
        setupDynamicProductSection("HomeSections/SpecialOffers", layoutSpecialOffers, tvTitleSpecialOffers, rvSpecialOffers, btnViewAllSpecial);
        setupDynamicProductSection("HomeSections/BestSelling", layoutBestSelling, tvTitleBestSelling, rvBestSelling, btnViewAllBest);
        setupDynamicProductSection("HomeSections/ExtraSection", layoutExtra, tvTitleExtra, rvExtraSection, btnViewAllExtra);

        // 3. Location
        setupLocationLogic();
        checkUserAddressStatus();

        return root;
    }

    private void initViews(View root) {
        viewPagerBanner = root.findViewById(R.id.viewPagerBanner);
        tabIndicator = root.findViewById(R.id.tabIndicator);
        rvCategories = root.findViewById(R.id.rvCategories);

        // Recyclers
        rvDiscountBanners = root.findViewById(R.id.rvDiscountBanners);
        rvSpecialOffers = root.findViewById(R.id.rvSpecialOffers);
        rvNewArrivals = root.findViewById(R.id.rvNewArrivals);
        rvBestSelling = root.findViewById(R.id.rvBestSelling);
        rvExtraSection = root.findViewById(R.id.rvExtraSection);
        rvVideoImages = root.findViewById(R.id.rvVideoImages);

        // Titles
        tvDiscountTitle = root.findViewById(R.id.tvDiscountTitle);
        tvTitleSpecialOffers = root.findViewById(R.id.tvTitleSpecialOffers);
        tvTitleNewArrivals = root.findViewById(R.id.tvTitleNewArrivals);
        tvTitleBestSelling = root.findViewById(R.id.tvTitleBestSelling);
        tvTitleExtra = root.findViewById(R.id.tvTitleExtra);
        tvVideoBannerTitle = root.findViewById(R.id.tvVideoBannerTitle);

        // Layout Containers
        layoutNewArrivals = root.findViewById(R.id.layoutNewArrivals);
        layoutSpecialOffers = root.findViewById(R.id.layoutSpecialOffers);
        layoutBestSelling = root.findViewById(R.id.layoutBestSelling);
        layoutExtra = root.findViewById(R.id.layoutExtra);
        cardVideoBanner = root.findViewById(R.id.cardVideoBanner);

        // Buttons
        btnViewAllSpecial = root.findViewById(R.id.btnViewAllSpecialOffers);
        btnViewAllNew = root.findViewById(R.id.btnViewAllNewArrivals);
        btnViewAllBest = root.findViewById(R.id.btnViewAllBestSelling);
        btnViewAllExtra = root.findViewById(R.id.btnViewAllExtra);

        tvHeaderAddress = root.findViewById(R.id.tvHeaderAddress);
        imgTrendingBanner = root.findViewById(R.id.imgTrendingBanner);
        btnWishList = root.findViewById(R.id.btn_wishlist);
        btnCart = root.findViewById(R.id.btnCart);
        btnVoiceSearch = root.findViewById(R.id.btnVoiceSearch);
        layoutAddressHeader = root.findViewById(R.id.layoutAddressHeader);
        homeContentLayout = root.findViewById(R.id.homeContentLayout);

        // Grid - For category items from HomeCategoryShow
        rvDynamicSections = root.findViewById(R.id.rvDynamicSections);
        homeSectionAdapter = new HomeSectionAdapter(getContext(), dynamicSectionList, this::handleCategoryItemClick);
        rvDynamicSections.setLayoutManager(new LinearLayoutManager(getContext()));
        rvDynamicSections.setAdapter(homeSectionAdapter);

        tvLogo = root.findViewById(R.id.tvLogo);

        // Setup logo with colors
        SpannableString spannable = new SpannableString("DimpleDot");
        spannable.setSpan(
                new ForegroundColorSpan(Color.parseColor("#C5A065")),
                0, 6,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        spannable.setSpan(
                new ForegroundColorSpan(Color.parseColor("#F48FB1")),
                6, 9,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        );
        tvLogo.setText(spannable);

        // Search views
        etSearchInput = root.findViewById(R.id.etSearchInput);
        btnCloseSearch = root.findViewById(R.id.btnCloseSearch);
        rvSearchResults = root.findViewById(R.id.rvSearchResults);

        // Click listeners
        layoutAddressHeader.setOnClickListener(v -> startActivity(new Intent(getActivity(), AddressBookActivity.class)));
        btnCart.setOnClickListener(v -> startActivity(new Intent(getActivity(), CartActivity.class)));
        btnWishList.setOnClickListener(v -> startActivity(new Intent(getActivity(), WishlistActivity.class)));
    }

    private void setupVoiceSearch() {
        btnVoiceSearch.setOnClickListener(v -> {
            // Visual feedback - change icon color to indicate active state
            btnVoiceSearch.setImageResource(R.drawable.ic_mic);
            btnVoiceSearch.setColorFilter(ContextCompat.getColor(requireContext(),
                    R.color.brand_gold), android.graphics.PorterDuff.Mode.SRC_IN);

            if (ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                startVoiceSearch();
            } else {
                requestMicrophonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
            }
        });
    }

    private void startVoiceSearch() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now to search for products...");

        try {
            voiceSearchLauncher.launch(intent);
        } catch (Exception e) {
            Toast.makeText(getContext(), "Voice search is not supported on this device",
                    Toast.LENGTH_SHORT).show();
            // Reset mic icon
            btnVoiceSearch.setImageResource(R.drawable.ic_mic);
            btnVoiceSearch.clearColorFilter();
        }
    }

    // --- DYNAMIC SECTION ITEM CLICK HANDLERS ---
    private void handleCategoryItemClick(CategoryItem categoryItem) {
        findCategoryAndOpenProductListSideBar(categoryItem);
    }

    private void findCategoryAndOpenProductListSideBar(CategoryItem clickedItem) {
        FirebaseDatabase.getInstance().getReference("Categories")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String categoryId = null;
                        String categoryName = null;
                        String itemId = clickedItem.getId();

                        for (DataSnapshot catSnap : snapshot.getChildren()) {
                            Category category = catSnap.getValue(Category.class);
                            if (category != null) {
                                if (category.getItems() != null && category.getItems().containsKey(itemId)) {
                                    categoryId = catSnap.getKey();
                                    categoryName = category.getName();
                                    break;
                                }

                                if (category.getSubcategories() != null) {
                                    for (Map.Entry<String, SubCategory> subEntry : category.getSubcategories().entrySet()) {
                                        SubCategory subCategory = subEntry.getValue();
                                        if (subCategory.getItems() != null && subCategory.getItems().containsKey(itemId)) {
                                            categoryId = catSnap.getKey();
                                            categoryName = category.getName();
                                            break;
                                        }
                                    }
                                }
                            }
                            if (categoryId != null) break;
                        }

                        if (categoryId != null) {
                            openProductListSideBar(categoryId, categoryName, itemId, clickedItem);
                        } else {
                            Toast.makeText(getContext(), "Category not found", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(getContext(), "Error loading category", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void openProductListSideBar(String categoryId, String categoryName, String itemId, CategoryItem clickedItem) {
        Intent intent = new Intent(getActivity(), ProductListSideBar.class);
        intent.putExtra("CAT_ID", categoryId);
        intent.putExtra("title", categoryName);
        intent.putExtra("ITEM_ID", itemId);

        FirebaseDatabase.getInstance().getReference("Categories").child(categoryId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Category category = snapshot.getValue(Category.class);
                        if (category != null) {
                            if (category.getSubcategories() != null && !category.getSubcategories().isEmpty()) {
                                intent.putExtra("mode", "CATEGORY_WITH_SUBCATEGORIES");
                                String subCategoryId = findSubCategoryId(category, itemId);
                                if (subCategoryId != null) {
                                    intent.putExtra("SUB_ID", subCategoryId);
                                }
                            } else if (category.getItems() != null && !category.getItems().isEmpty()) {
                                intent.putExtra("mode", "CATEGORY_WITH_ITEMS");
                            }
                            startActivity(intent);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(getContext(), "Error loading category details", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private String findSubCategoryId(Category category, String itemId) {
        if (category.getSubcategories() != null) {
            for (Map.Entry<String, SubCategory> entry : category.getSubcategories().entrySet()) {
                SubCategory subCategory = entry.getValue();
                if (subCategory.getItems() != null && subCategory.getItems().containsKey(itemId)) {
                    return entry.getKey();
                }
            }
        }
        return null;
    }

    // --- HORIZONTAL PRODUCT SECTIONS ---
    private void setupDynamicProductSection(String nodePath, View containerView, TextView titleView, RecyclerView rv, View viewAllBtn) {
        List<Product> productList = new ArrayList<>();

        ProductAdapter adapter = new ProductAdapter(productList, new ProductAdapter.OnProductClickListener() {
            @Override
            public void onProductClick(Product product) {
                onProductClicked(product);
            }

            @Override
            public void onAddToCartClick(Product product, ImageView sourceImage) {
                if (getActivity() != null && btnCart != null) {
                    AddToCartAnimation.animate(getActivity(), sourceImage, btnCart);
                }
            }

            @Override
            public void onCartUpdated() {}

            @Override
            public void onWishlistUpdated() {}
        });

        rv.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rv.setAdapter(adapter);

        DatabaseReference ref = FirebaseDatabase.getInstance().getReference(nodePath);
        ref.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;

                ArrayList<String> idList = new ArrayList<>();
                if (snapshot.hasChild("productList")) {
                    for (DataSnapshot idSnap : snapshot.child("productList").getChildren()) {
                        String pId = idSnap.getKey();
                        if (idSnap.getValue() instanceof String)
                            pId = idSnap.getValue(String.class);
                        if (pId != null) idList.add(pId);
                    }
                }

                if (idList.isEmpty()) {
                    containerView.setVisibility(View.GONE);
                } else {
                    containerView.setVisibility(View.VISIBLE);

                    String title = snapshot.child("title").getValue(String.class);
                    if (title != null) titleView.setText(title);

                    loadLimitedProducts(idList, productList, adapter);

                    String finalTitle = title != null ? title : "Products";
                    viewAllBtn.setOnClickListener(v -> openProductList(finalTitle, idList));
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void loadLimitedProducts(List<String> ids, List<Product> targetList, ProductAdapter adapter) {
        targetList.clear();
        adapter.notifyDataSetChanged();
        DatabaseReference productsRef = FirebaseDatabase.getInstance().getReference("Products");
        int limit = Math.min(ids.size(), 8);
        for (int i = 0; i < limit; i++) {
            productsRef.child(ids.get(i)).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Product p = snapshot.getValue(Product.class);
                    if (p != null) {
                        p.setId(snapshot.getKey());
                        targetList.add(p);
                        adapter.notifyDataSetChanged();
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    // --- DISCOUNT BANNERS ---
    private void setupDiscountBanners() {
        discountBannerAdapter = new DiscountBannerAdapter(requireContext(), discountList, banner -> {
            if (banner.getProductList() != null && !banner.getProductList().isEmpty()) {
                openProductList(banner.getTitle(), new ArrayList<>(banner.getProductList().values()));
            }
        });
        rvDiscountBanners.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvDiscountBanners.setAdapter(discountBannerAdapter);

        FirebaseDatabase.getInstance().getReference("HomeSections/DiscountBanners")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!isAdded()) return;
                        discountList.clear();

                        for (DataSnapshot ds : snapshot.getChildren()) {
                            if (ds.getKey().equals("title")) {
                                String title = ds.getValue(String.class);
                                if (title != null) tvDiscountTitle.setText(title);
                            } else {
                                DiscountBanner b = ds.getValue(DiscountBanner.class);
                                if (b != null) discountList.add(b);
                            }
                        }
                        discountBannerAdapter.notifyDataSetChanged();

                        int vis = discountList.isEmpty() ? View.GONE : View.VISIBLE;
                        rvDiscountBanners.setVisibility(vis);
                        tvDiscountTitle.setVisibility(vis);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    // --- VIDEO BANNER LOGIC ---
    private void fetchVideoBannerData() {
        FirebaseDatabase.getInstance().getReference("VideoBanners").child("banner_1")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (!isAdded()) return;

                        if (!snapshot.exists()) {
                            cardVideoBanner.setVisibility(View.GONE);
                            return;
                        }
                        cardVideoBanner.setVisibility(View.VISIBLE);

                        String title = snapshot.child("title").getValue(String.class);
                        if (title != null) tvVideoBannerTitle.setText(title);

                        String imageUrl = snapshot.child("imageUrl").getValue(String.class);
                        if (imageUrl == null)
                            imageUrl = snapshot.child("videoUrl").getValue(String.class);
                        if (imageUrl != null)
                            Glide.with(requireContext()).load(imageUrl).centerCrop().into(imgTrendingBanner);

                        videoImageList.clear();
                        for (DataSnapshot ds : snapshot.child("imagesList").getChildren()) {
                            VideoImageModel model = ds.getValue(VideoImageModel.class);
                            if (model != null) videoImageList.add(model);
                        }
                        videoImageAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });

        videoImageAdapter = new VideoImageAdapter(videoImageList, model -> {
            if (model.productList != null)
                openProductList(model.title, new ArrayList<>(model.productList.keySet()));
        });
        rvVideoImages.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        rvVideoImages.setAdapter(videoImageAdapter);
    }

    // --- HELPERS ---
    private void onProductClicked(Product product) {
        Intent intent = new Intent(getActivity(), ProductDetailsActivity.class);
        intent.putExtra("productId", product.getId());
        startActivity(intent);
    }

    private void openProductList(String title, ArrayList<String> ids) {
        Intent intent = new Intent(getActivity(), ProductListActivity.class);
        intent.putExtra("title", title);
        intent.putStringArrayListExtra("productIds", ids);
        startActivity(intent);
    }

    // --- CATEGORIES & GRID ---
    private void fetchCategories() {
        categoryAdapter = new HomeCategoryAdapter(requireContext(), categoryList);
        rvCategories.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        rvCategories.setAdapter(categoryAdapter);
        FirebaseDatabase.getInstance().getReference("Categories").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                categoryList.clear();
                categorySearchData.clear();
                allItemsMap.clear();

                for (DataSnapshot ds : snapshot.getChildren()) {
                    Category cat = ds.getValue(Category.class);
                    if (cat != null) {
                        cat.setId(ds.getKey());
                        categoryList.add(cat);

                        categorySearchData.add(new SearchResult(cat.getId(), cat.getName(), cat.getIcon(), SearchResult.TYPE_CATEGORY, cat));

                        if (cat.getSubcategories() != null) {
                            for (Map.Entry<String, SubCategory> sub : cat.getSubcategories().entrySet()) {
                                categorySearchData.add(new SearchResult(sub.getKey(), sub.getValue().getName(), sub.getValue().getIcon(), SearchResult.TYPE_SUBCATEGORY, sub.getValue()));

                                if (sub.getValue().getItems() != null) {
                                    for (Map.Entry<String, CategoryItem> item : sub.getValue().getItems().entrySet()) {
                                        CategoryItem ci = item.getValue();
                                        ci.setId(item.getKey());
                                        categorySearchData.add(new SearchResult(ci.getId(), ci.getName(), ci.getIcon(), SearchResult.TYPE_ITEM, ci));
                                        allItemsMap.put(ci.getId(), ci);
                                    }
                                }
                            }
                        }

                        if (cat.getItems() != null && !cat.getItems().isEmpty()) {
                            for (Map.Entry<String, CategoryItem> item : cat.getItems().entrySet()) {
                                CategoryItem ci = item.getValue();
                                ci.setId(item.getKey());
                                categorySearchData.add(new SearchResult(ci.getId(), ci.getName(), ci.getIcon(), SearchResult.TYPE_ITEM, ci));
                                allItemsMap.put(ci.getId(), ci);
                            }
                        }
                    }
                }
                categoryAdapter.notifyDataSetChanged();
                combineSearchData();
                rebuildDynamicSections();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void fetchDynamicStructure() {
        FirebaseDatabase.getInstance().getReference("HomeCategoryShow").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                rawSectionStructures.clear();
                for (DataSnapshot sectionSnap : snapshot.getChildren()) {
                    String title = sectionSnap.child("title").getValue(String.class);
                    List<String> ids = new ArrayList<>();
                    for (DataSnapshot idSnap : sectionSnap.child("itemIds").getChildren()) {
                        String id = idSnap.getValue(String.class);
                        if (id != null) ids.add(id);
                    }
                    if (title != null && !ids.isEmpty())
                        rawSectionStructures.add(new SectionStructure(title, ids));
                }
                rebuildDynamicSections();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void rebuildDynamicSections() {
        if (!isAdded() || (allItemsMap.isEmpty() && !rawSectionStructures.isEmpty())) return;
        dynamicSectionList.clear();
        for (SectionStructure struct : rawSectionStructures) {
            List<CategoryItem> validItems = new ArrayList<>();
            for (String id : struct.itemIds) {
                if (allItemsMap.containsKey(id)) validItems.add(allItemsMap.get(id));
            }
            if (!validItems.isEmpty())
                dynamicSectionList.add(new HomeSectionModel(struct.title, validItems));
        }
        homeSectionAdapter.notifyDataSetChanged();
    }

    private void fetchProductSections() {
        String[] sections = {"BestSelling", "NewArrivals", "SpecialOffers", "ExtraSection"};

        for (String sectionName : sections) {
            DatabaseReference sectionRef = FirebaseDatabase.getInstance()
                    .getReference("HomeSections")
                    .child(sectionName);

            sectionRef.addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (!isAdded()) return;

                    String title = snapshot.child("title").getValue(String.class);
                    List<String> productIds = new ArrayList<>();

                    if (snapshot.hasChild("productList")) {
                        for (DataSnapshot idSnap : snapshot.child("productList").getChildren()) {
                            String pId = idSnap.getKey();
                            if (idSnap.getValue() instanceof String)
                                pId = idSnap.getValue(String.class);
                            if (pId != null) productIds.add(pId);
                        }
                    }

                    if (!productIds.isEmpty() && title != null) {
                        loadSectionProducts(sectionName, title, productIds);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    private void loadSectionProducts(String sectionName, String title, List<String> productIds) {
        DatabaseReference productsRef = FirebaseDatabase.getInstance().getReference("Products");
        List<Product> sectionProducts = new ArrayList<>();

        int limit = Math.min(productIds.size(), 8);
        for (int i = 0; i < limit; i++) {
            productsRef.child(productIds.get(i)).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    if (!isAdded()) return;

                    Product p = snapshot.getValue(Product.class);
                    if (p != null) {
                        p.setId(snapshot.getKey());
                        sectionProducts.add(p);
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    // --- SEARCH ---
    private void setupSearchLogic() {
        searchResultsAdapter = new SearchResultsAdapter(filteredResults, this::handleSearchResultClick);
        rvSearchResults.setLayoutManager(new LinearLayoutManager(getContext()));
        rvSearchResults.setAdapter(searchResultsAdapter);

        etSearchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) {
                    performSearch(s.toString());
                    showSearchMode(true);
                } else {
                    showSearchMode(false);
                }
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnCloseSearch.setOnClickListener(v -> {
            etSearchInput.setText("");
            showSearchMode(false);
            etSearchInput.clearFocus();
            hideKeyboard();
        });
    }

    private void showSearchMode(boolean show) {
        homeContentLayout.setVisibility(show ? View.GONE : View.VISIBLE);
        rvSearchResults.setVisibility(show ? View.VISIBLE : View.GONE);
        btnCloseSearch.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            btnVoiceSearch.setVisibility(View.GONE);
        } else {
            btnVoiceSearch.setVisibility(View.VISIBLE);
        }
    }

    private void performSearch(String query) {
        filteredResults.clear();
        String lowerQuery = query.toLowerCase().trim();
        if (!allSearchData.isEmpty()) {
            for (SearchResult item : allSearchData) {
                if (item.getName() != null && item.getName().toLowerCase().contains(lowerQuery))
                    filteredResults.add(item);
            }
        }
        searchResultsAdapter.notifyDataSetChanged();
    }

    private void handleSearchResultClick(SearchResult result) {
        if (result.getType() == SearchResult.TYPE_PRODUCT) {
            Intent intent = new Intent(getContext(), ProductDetailsActivity.class);
            intent.putExtra("productId", result.getId());
            startActivity(intent);
        } else if (result.getType() == SearchResult.TYPE_ITEM) {
            CategoryItem item = (CategoryItem) result.getSourceObject();
            findCategoryAndOpenProductListSideBar(item);
        } else {
            Intent intent = new Intent(getContext(), ProductListActivity.class);
            intent.putExtra("title", result.getName());
            startActivity(intent);
        }
    }

    private void hideKeyboard() {
        if (getActivity() != null && getActivity().getCurrentFocus() != null) {
            InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(getActivity().getCurrentFocus().getWindowToken(), 0);
        }
    }

    private void combineSearchData() {
        allSearchData.clear();
        allSearchData.addAll(productSearchData);
        allSearchData.addAll(categorySearchData);
        if (etSearchInput.getText().length() > 0) performSearch(etSearchInput.getText().toString());
    }

    private void fetchProductsForSearch() {
        FirebaseDatabase.getInstance().getReference("Products").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                productSearchData.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Product p = ds.getValue(Product.class);
                    if (p != null) {
                        p.setId(ds.getKey());
                        productSearchData.add(new SearchResult(p.getId(), p.getName(), p.getMainImage(), SearchResult.TYPE_PRODUCT, p));
                    }
                }
                combineSearchData();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // --- MAIN BANNER ---
    private void setupMainBanner() {
        bannerAdapter = new BannerAdapter(requireContext(), bannerList, this::handleMainBannerClick);
        viewPagerBanner.setAdapter(bannerAdapter);
        viewPagerBanner.setOffscreenPageLimit(3);

        CompositePageTransformer transformer = new CompositePageTransformer();
        transformer.addTransformer(new MarginPageTransformer(24));
        transformer.addTransformer((page, position) -> {
            float r = 1 - Math.abs(position);
            page.setScaleY(0.90f + r * 0.10f);
        });
        viewPagerBanner.setPageTransformer(transformer);

        new TabLayoutMediator(tabIndicator, viewPagerBanner, (tab, position) -> {}).attach();

        FirebaseDatabase.getInstance().getReference("Banners").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                bannerList.clear();
                List<Banner> unsortedList = new ArrayList<>();

                for (DataSnapshot ds : snapshot.getChildren()) {
                    Banner b = ds.getValue(Banner.class);
                    if (b != null) {
                        b.setId(ds.getKey());
                        unsortedList.add(b);
                    }
                }

                Collections.sort(unsortedList, (b1, b2) -> {
                    Integer rank1 = b1.getRank() != null ? b1.getRank() : Integer.MAX_VALUE;
                    Integer rank2 = b2.getRank() != null ? b2.getRank() : Integer.MAX_VALUE;
                    return rank1.compareTo(rank2);
                });

                bannerList.addAll(unsortedList);
                bannerAdapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        startAutoSlide();
    }

    private void startAutoSlide() {
        sliderRunnable = () -> {
            if (viewPagerBanner != null && bannerAdapter.getItemCount() > 0) {
                viewPagerBanner.setCurrentItem((viewPagerBanner.getCurrentItem() + 1) % bannerAdapter.getItemCount(), true);
            }
            sliderHandler.postDelayed(sliderRunnable, 5000);
        };
        sliderHandler.postDelayed(sliderRunnable, 5000);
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

    // --- LOCATION ---
    private void checkUserAddressStatus() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) return;
        userAddressRef = FirebaseDatabase.getInstance().getReference("Users")
                .child(FirebaseAuth.getInstance().getCurrentUser().getUid()).child("Addresses");
        userAddressRef.limitToFirst(1).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                if (snapshot.exists()) {
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        String fullAddr = ds.child("fullAddress").getValue(String.class);
                        if (fullAddr != null) tvHeaderAddress.setText(fullAddr);
                    }
                }
                requestLocationPermission();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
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
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            return;
        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 30000)
                .setMinUpdateIntervalMillis(15000)
                .build();
        fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper());
    }

    private void setupLocationLogic() {
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                if (!isAdded() || getContext() == null) return;
                for (android.location.Location location : locationResult.getLocations()) {
                    if (location != null)
                        updateLiveLocation(location.getLatitude(), location.getLongitude());
                }
            }
        };
    }

    private void updateLiveLocation(double lat, double lng) {
        Geocoder geocoder = new Geocoder(requireContext(), Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                tvHeaderAddress.setText(addresses.get(0).getAddressLine(0));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        sliderHandler.removeCallbacks(sliderRunnable);
        if (fusedLocationClient != null)
            fusedLocationClient.removeLocationUpdates(locationCallback);
    }

    @Override
    public void onResume() {
        super.onResume();
        sliderHandler.postDelayed(sliderRunnable, 5000);
        startContinuousTracking();
    }

    // --- INNER CLASSES ---
    public static class HomeCategoryAdapter extends RecyclerView.Adapter<HomeCategoryAdapter.ViewHolder> {
        private Context context;
        private List<Category> list;

        public HomeCategoryAdapter(Context context, List<Category> list) {
            this.context = context;
            this.list = list;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(context).inflate(R.layout.item_home_category, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Category item = list.get(position);
            holder.tvName.setText(item.getName());
            Glide.with(context).load(item.getIcon()).placeholder(R.drawable.ic_category).into(holder.imgIcon);

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(context, ProductListSideBar.class);
                intent.putExtra("CAT_ID", item.getId());
                intent.putExtra("title", item.getName());

                boolean hasSubcategories = item.getSubcategories() != null && !item.getSubcategories().isEmpty();
                boolean hasDirectItems = item.getItems() != null && !item.getItems().isEmpty();

                if (hasSubcategories) {
                    intent.putExtra("mode", "CATEGORY_WITH_SUBCATEGORIES");
                } else if (hasDirectItems) {
                    intent.putExtra("mode", "CATEGORY_WITH_ITEMS");
                } else {
                    Toast.makeText(context, "No products available", Toast.LENGTH_SHORT).show();
                    return;
                }

                context.startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName;
            ImageView imgIcon;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvCategoryName);
                imgIcon = itemView.findViewById(R.id.imgCategory);
            }
        }
    }
}