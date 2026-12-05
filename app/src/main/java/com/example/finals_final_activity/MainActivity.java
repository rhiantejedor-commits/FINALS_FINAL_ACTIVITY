package com.example.finals_final_activity;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private EditText etTitle, etDescription;
    private Button btnSave, btnLoad;
    private ListView listViewEntries;

    private DatabaseReference databaseReference;
    private ValueEventListener valueEventListener;
    private List<Map<String, String>> entryList;
    private SimpleAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etTitle = findViewById(R.id.etTitle);
        etDescription = findViewById(R.id.etDescription);
        btnSave = findViewById(R.id.btnSave);
        btnLoad = findViewById(R.id.btnLoad);
        listViewEntries = findViewById(R.id.listViewEntries);

        databaseReference = FirebaseDatabase.getInstance().getReference("entries");

        entryList = new ArrayList<>();
        adapter = new SimpleAdapter(
                this,
                entryList,
                android.R.layout.simple_list_item_2,
                new String[]{"title", "description"},
                new int[]{android.R.id.text1, android.R.id.text2}
        );
        listViewEntries.setAdapter(adapter);

        btnSave.setOnClickListener(v -> saveEntryToFirebase());
        btnLoad.setOnClickListener(v -> Toast.makeText(this, "Real-time sync is active.", Toast.LENGTH_SHORT).show());

        // Start listening for real-time changes automatically
        listenForRealtimeUpdates();
    }

    private void saveEntryToFirebase() {
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(description)) {
            Toast.makeText(this, "Please fill in both fields.", Toast.LENGTH_SHORT).show();
            return;
        }

        String entryId = databaseReference.push().getKey();

        if (entryId != null) {
            Entry entry = new Entry(entryId, title, description);

            databaseReference.child(entryId).setValue(entry)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(MainActivity.this, "Entry saved successfully!", Toast.LENGTH_SHORT).show();
                        etTitle.setText("");
                        etDescription.setText("");
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(MainActivity.this, "Failed to save: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
        }
    }

    private void listenForRealtimeUpdates() {
        valueEventListener = databaseReference.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                entryList.clear();

                if (snapshot.exists() && snapshot.getChildrenCount() > 0) {
                    for (DataSnapshot itemSnapshot : snapshot.getChildren()) {
                        Entry entry = itemSnapshot.getValue(Entry.class);
                        if (entry != null) {
                            Map<String, String> row = new HashMap<>();
                            row.put("title", entry.getTitle());
                            row.put("description", entry.getDescription());
                            entryList.add(row);
                        }
                    }
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Real-time error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (databaseReference != null && valueEventListener != null) {
            databaseReference.removeEventListener(valueEventListener);
        }
    }
}