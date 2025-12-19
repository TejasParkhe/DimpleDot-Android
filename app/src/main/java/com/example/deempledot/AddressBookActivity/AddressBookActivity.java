package com.example.deempledot.AddressBookActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AddressBookActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private View layoutEmpty;
    private AddressAdapter adapter;
    private List<AddressModel> list;
    private DatabaseReference ref;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_address_book);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvAddresses);
        layoutEmpty = findViewById(R.id.layoutEmpty);

        findViewById(R.id.fabAddAddress).setOnClickListener(v ->
                startActivity(new Intent(this, AddAddressActivity.class))
        );

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        list = new ArrayList<>();
        adapter = new AddressAdapter(list);
        recyclerView.setAdapter(adapter);

        loadAddresses();
    }

    private void loadAddresses() {
        FirebaseAuth auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() == null) return;

        ref = FirebaseDatabase.getInstance().getReference("Users")
                .child(auth.getCurrentUser().getUid()).child("Addresses");

        ref.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                list.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    AddressModel model = ds.getValue(AddressModel.class);
                    if (model != null) list.add(model);
                }
                adapter.notifyDataSetChanged();

                layoutEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
                recyclerView.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    // --- Inner Adapter ---
    private class AddressAdapter extends RecyclerView.Adapter<AddressAdapter.Holder> {
        List<AddressModel> data;
        AddressAdapter(List<AddressModel> data) { this.data = data; }

        @NonNull @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_address_card, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            AddressModel item = data.get(position);
            holder.tvType.setText(item.getType());
            holder.tvDetails.setText(item.getHouseNo() + ", " + item.getRoadName());
            holder.tvCity.setText(item.getCity() + " - " + item.getPincode());

            // Icon logic
            int icon = R.drawable.ic_address;
            if ("Work".equalsIgnoreCase(item.getType())) icon = R.drawable.ic_orders; // Or work icon if you have one
            // Add more icons as needed

            holder.imgIcon.setImageResource(icon);

            // --- EDIT CLICK LISTENER ---
            // ... inside AddressAdapter onBindViewHolder ...
            holder.btnEdit.setOnClickListener(v -> {
                Intent intent = new Intent(AddressBookActivity.this, AddAddressActivity.class);
                // Pass all current details to the edit screen
                intent.putExtra("addressId", item.getId());
                intent.putExtra("house", item.getHouseNo());
                intent.putExtra("road", item.getRoadName());
                intent.putExtra("city", item.getCity());
                intent.putExtra("pincode", item.getPincode());
                intent.putExtra("type", item.getType());
                intent.putExtra("fullAddress", item.getFullAddress());

                // COORDINATES NOW ACTIVE
                intent.putExtra("lat", item.getLatitude());
                intent.putExtra("lng", item.getLongitude());

                startActivity(intent);
            });

            // --- DELETE CLICK LISTENER ---
            holder.btnDelete.setOnClickListener(v -> {
                new AlertDialog.Builder(AddressBookActivity.this)
                        .setTitle("Delete Address")
                        .setMessage("Are you sure you want to delete this address?")
                        .setPositiveButton("Delete", (dialog, which) -> {
                            ref.child(item.getId()).removeValue();
                            Toast.makeText(AddressBookActivity.this, "Address Deleted", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        }

        @Override public int getItemCount() { return data.size(); }

        class Holder extends RecyclerView.ViewHolder {
            TextView tvType, tvDetails, tvCity, btnEdit, btnDelete;
            ImageView imgIcon;

            Holder(View v) {
                super(v);
                tvType = v.findViewById(R.id.tv_type);
                tvDetails = v.findViewById(R.id.tv_address_details);
                tvCity = v.findViewById(R.id.tv_city_pin);

                // FIX: Initialize edit button
                btnEdit = v.findViewById(R.id.btn_edit);
                btnDelete = v.findViewById(R.id.btn_delete);
                imgIcon = v.findViewById(R.id.img_type_icon);
            }
        }
    }
}