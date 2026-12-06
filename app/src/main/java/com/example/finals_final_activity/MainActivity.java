package com.example.finals_final_activity;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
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

    private static final String TAG = "FirebaseSync";

    private EditText etTitle, etDescription;
    private Button btnSave, btnLoad;
    private ListView listViewEntries;

    private DatabaseReference rtdbReference;
    private ValueEventListener rtdbListener;

    private List<Entry> entryObjectsList;
    private List<Map<String, String>> entryMapList;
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

        rtdbReference = FirebaseDatabase.getInstance().getReference("entries");

        entryObjectsList = new ArrayList<>();
        entryMapList = new ArrayList<>();
        adapter = new SimpleAdapter(
                this,
                entryMapList,
                android.R.layout.simple_list_item_2,
                new String[]{"title", "description"},
                new int[]{android.R.id.text1, android.R.id.text2}
        );
        listViewEntries.setAdapter(adapter);

        btnSave.setOnClickListener(v -> saveEntry());
        btnLoad.setOnClickListener(v -> loadEntriesManual());

        listViewEntries.setOnItemClickListener((parent, view, position, id) -> showEntryOptionsDialog(position));

        // Start listening to Realtime Database in real time
        listenToRealtimeDatabase();
    }

    private void saveEntry() {
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(description)) {
            Toast.makeText(this, "Please fill in both fields.", Toast.LENGTH_SHORT).show();
            return;
        }

        DataInput.saveEntry(
                title,
                description,
                unused -> {
                    Toast.makeText(MainActivity.this, "Entry saved successfully!", Toast.LENGTH_SHORT).show();
                    etTitle.setText("");
                    etDescription.setText("");
                },
                e -> Toast.makeText(MainActivity.this, "Failed to save: " + e.getMessage(), Toast.LENGTH_SHORT).show()
        );
    }

    private void listenToRealtimeDatabase() {
        rtdbListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                entryObjectsList.clear();
                entryMapList.clear();

                if (snapshot.exists() && snapshot.getChildrenCount() > 0) {
                    for (DataSnapshot itemSnapshot : snapshot.getChildren()) {
                        Entry entry = itemSnapshot.getValue(Entry.class);
                        if (entry != null) {
                            if (entry.getId() == null || entry.getId().isEmpty()) {
                                entry.setId(itemSnapshot.getKey());
                            }
                            entryObjectsList.add(entry);

                            Map<String, String> row = new HashMap<>();
                            row.put("title", entry.getTitle() != null ? entry.getTitle() : "");
                            row.put("description", entry.getDescription() != null ? entry.getDescription() : "");
                            entryMapList.add(row);
                        }
                    }
                }

                adapter.notifyDataSetChanged();
                Log.d(TAG, "Realtime Database sync updated. Total entries: " + entryObjectsList.size());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Realtime Database listener cancelled: " + error.getMessage(), error.toException());
                Toast.makeText(MainActivity.this, "Database Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };

        rtdbReference.addValueEventListener(rtdbListener);
    }

    private void loadEntriesManual() {
        rtdbReference.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                entryObjectsList.clear();
                entryMapList.clear();

                if (snapshot.exists() && snapshot.getChildrenCount() > 0) {
                    for (DataSnapshot itemSnapshot : snapshot.getChildren()) {
                        Entry entry = itemSnapshot.getValue(Entry.class);
                        if (entry != null) {
                            if (entry.getId() == null || entry.getId().isEmpty()) {
                                entry.setId(itemSnapshot.getKey());
                            }
                            entryObjectsList.add(entry);

                            Map<String, String> row = new HashMap<>();
                            row.put("title", entry.getTitle() != null ? entry.getTitle() : "");
                            row.put("description", entry.getDescription() != null ? entry.getDescription() : "");
                            entryMapList.add(row);
                        }
                    }
                    Toast.makeText(MainActivity.this, "Loaded " + entryObjectsList.size() + " entries.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(MainActivity.this, "No saved entries found.", Toast.LENGTH_SHORT).show();
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Load failed: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showEntryOptionsDialog(int position) {
        if (position < 0 || position >= entryObjectsList.size()) return;
        Entry selectedEntry = entryObjectsList.get(position);

        String[] options = {"Edit Entry", "Delete Entry"};
        new AlertDialog.Builder(this)
                .setTitle(selectedEntry.getTitle())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showEditDialog(selectedEntry);
                    } else if (which == 1) {
                        deleteEntry(selectedEntry);
                    }
                })
                .show();
    }

    private void showEditDialog(Entry entry) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Edit Entry");

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setPadding(32, 16, 32, 16);

        final EditText inputTitle = new EditText(this);
        inputTitle.setText(entry.getTitle());
        inputTitle.setHint("Title");
        layout.addView(inputTitle);

        final EditText inputDesc = new EditText(this);
        inputDesc.setText(entry.getDescription());
        inputDesc.setHint("Description");
        layout.addView(inputDesc);

        builder.setView(layout);

        builder.setPositiveButton("Update", (dialog, which) -> {
            String newTitle = inputTitle.getText().toString().trim();
            String newDesc = inputDesc.getText().toString().trim();

            if (TextUtils.isEmpty(newTitle) || TextUtils.isEmpty(newDesc)) {
                Toast.makeText(MainActivity.this, "Title and description cannot be empty.", Toast.LENGTH_SHORT).show();
                return;
            }

            DataInput.updateEntry(
                    entry.getId(),
                    newTitle,
                    newDesc,
                    unused -> Toast.makeText(MainActivity.this, "Entry updated successfully!", Toast.LENGTH_SHORT).show(),
                    e -> Toast.makeText(MainActivity.this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show()
            );
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void deleteEntry(Entry entry) {
        DataInput.deleteEntry(
                entry.getId(),
                unused -> Toast.makeText(MainActivity.this, "Entry deleted successfully!", Toast.LENGTH_SHORT).show(),
                e -> Toast.makeText(MainActivity.this, "Failed to delete: " + e.getMessage(), Toast.LENGTH_SHORT).show()
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (rtdbReference != null && rtdbListener != null) {
            rtdbReference.removeEventListener(rtdbListener);
        }
    }
}
