package com.example.deempledot.SupportActivity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class SupportActivity extends AppCompatActivity {

    private String supportPhone = "";
    private String supportEmail = "";

    private RecyclerView rvFaqs;
    private FaqAdapter faqAdapter;
    private List<FaqModel> faqList;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_support);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        progressBar = findViewById(R.id.progressBarFaq);
        rvFaqs = findViewById(R.id.rv_faqs);
        rvFaqs.setLayoutManager(new LinearLayoutManager(this));
        faqList = new ArrayList<>();
        faqAdapter = new FaqAdapter(faqList);
        rvFaqs.setAdapter(faqAdapter);

        // Fetch Data from Firebase
        fetchSupportInfo();
        fetchFaqs();

        // Click Listeners
        findViewById(R.id.card_call).setOnClickListener(v -> {
            if (!supportPhone.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + supportPhone));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Phone number loading...", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.card_email).setOnClickListener(v -> {
            if (!supportEmail.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_SENDTO);
                intent.setData(Uri.parse("mailto:" + supportEmail));
                intent.putExtra(Intent.EXTRA_SUBJECT, "Support Request");
                startActivity(intent);
            } else {
                Toast.makeText(this, "Email loading...", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_raise_ticket).setOnClickListener(v ->
                startActivity(new Intent(this, RaiseTicketActivity.class))
        );
    }

    // --- FIX IS HERE ---
    private void fetchSupportInfo() {
        DatabaseReference infoRef = FirebaseDatabase.getInstance().getReference("SupportInfo");
        infoRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // ERROR FIX: Get value as Object first, then convert to String
                    Object phoneObj = snapshot.child("contactNumber").getValue();
                    Object emailObj = snapshot.child("contactEmail").getValue();

                    // String.valueOf() handles both Numbers (Long) and Strings safely
                    supportPhone = phoneObj != null ? String.valueOf(phoneObj) : "";
                    supportEmail = emailObj != null ? String.valueOf(emailObj) : "";
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void fetchFaqs() {
        progressBar.setVisibility(View.VISIBLE);
        DatabaseReference faqRef = FirebaseDatabase.getInstance().getReference("FAQs");
        faqRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                faqList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    FaqModel model = ds.getValue(FaqModel.class);
                    if (model != null) {
                        faqList.add(model);
                    }
                }
                faqAdapter.notifyDataSetChanged();
                progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                progressBar.setVisibility(View.GONE);
            }
        });
    }

    // --- FAQ Adapter ---
    private static class FaqAdapter extends RecyclerView.Adapter<FaqAdapter.FaqViewHolder> {
        private final List<FaqModel> list;

        FaqAdapter(List<FaqModel> list) { this.list = list; }

        @NonNull @Override
        public FaqViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_faq, parent, false);
            return new FaqViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull FaqViewHolder holder, int position) {
            FaqModel item = list.get(position);
            holder.tvQuestion.setText(item.getQuestion());
            holder.tvAnswer.setText(item.getAnswer());

            boolean isExpanded = item.isExpanded();
            holder.tvAnswer.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
            holder.imgExpand.setRotation(isExpanded ? 180f : 0f);

            holder.itemView.setOnClickListener(v -> {
                item.setExpanded(!item.isExpanded());
                notifyItemChanged(position);
            });
        }

        @Override public int getItemCount() { return list.size(); }

        static class FaqViewHolder extends RecyclerView.ViewHolder {
            TextView tvQuestion, tvAnswer;
            ImageView imgExpand;
            FaqViewHolder(View itemView) {
                super(itemView);
                tvQuestion = itemView.findViewById(R.id.tv_question);
                tvAnswer = itemView.findViewById(R.id.tv_answer);
                imgExpand = itemView.findViewById(R.id.img_expand);
            }
        }
    }
}