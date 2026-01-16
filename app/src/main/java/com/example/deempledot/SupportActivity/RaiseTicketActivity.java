package com.example.deempledot.SupportActivity;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.deempledot.R;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class RaiseTicketActivity extends AppCompatActivity {

    private TextInputEditText etSubject, etDescription;
    private MaterialButton btnSubmit;
    private DatabaseReference ticketsRef;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_raise_ticket);

        MaterialToolbar toolbar = findViewById(R.id.toolbarTicket);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        etSubject = findViewById(R.id.etSubject);
        etDescription = findViewById(R.id.etDescription);
        btnSubmit = findViewById(R.id.btnSubmitTicket);

        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            ticketsRef = FirebaseDatabase.getInstance().getReference("Users")
                    .child(auth.getCurrentUser().getUid())
                    .child("Tickets");
        }

        btnSubmit.setOnClickListener(v -> submitTicket());
    }

    private void submitTicket() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        String subject = etSubject.getText().toString().trim();
        String desc = etDescription.getText().toString().trim();

        if (TextUtils.isEmpty(subject)) {
            etSubject.setError("Subject required");
            return;
        }
        if (TextUtils.isEmpty(desc)) {
            etDescription.setError("Description required");
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setText("Submitting...");

        String ticketId = ticketsRef.push().getKey();
        Ticket ticket = new Ticket(ticketId, subject, desc);

        if (ticketId != null) {
            ticketsRef.child(ticketId).setValue(ticket).addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    Toast.makeText(this, "Ticket Raised Successfully!", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    Toast.makeText(this, "Failed to raise ticket", Toast.LENGTH_SHORT).show();
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit Ticket");
                }
            });
        }
    }
}