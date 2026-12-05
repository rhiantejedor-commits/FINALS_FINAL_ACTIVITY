package com.example.finals_final_activity;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "FirestoreSave";

    private EditText etTitle, etDescription;
    private Button btnSave, btnLoad;
    private ListView listViewEntries;

    private FirebaseFirestore db;
    private ListenerRegistration firestoreListener;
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

        db = FirebaseFirestore.getInstance();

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
        btnLoad.setOnClickListener(v -> Toast.makeText(this, "Real-time Firestore monitoring is active.", Toast.LENGTH_SHORT).show());

        listViewEntries.setOnItemClickListener((parent, view, position, id) -> showEntryOptionsDialog(position));

        // Start listening to Firestore real-time snapshot updates
        listenToFirestoreRealtime();
    }

    private void saveEntry() {
        String title = etTitle.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(description)) {
            Toast.makeText(this, "Please fill in both fields.", Toast.LENGTH_SHORT).show();
            return;
        }

        DataInput.saveEntryToFirestore(
                title,
                description,
                docRef -> {
                    Toast.makeText(MainActivity.this, "Entry saved to Firestore!", Toast.LENGTH_SHORT).show();
                    etTitle.setText("");
                    etDescription.setText("");
                },
                e -> Toast.makeText(MainActivity.this, "Failed to save: " + e.getMessage(), Toast.LENGTH_SHORT).show()
        );
    }

    private void listenToFirestoreRealtime() {
        firestoreListener = db.collection("entries")
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        Log.e(TAG, "Firestore snapshot listener failed", error);
                        Toast.makeText(MainActivity.this, "Firestore error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }

                    entryObjectsList.clear();
                    entryMapList.clear();

                    if (value != null && !value.isEmpty()) {
                        for (DocumentSnapshot doc : value.getDocuments()) {
                            Entry entry = doc.toObject(Entry.class);
                            if (entry != null) {
                                if (entry.getId() == null || entry.getId().isEmpty()) {
                                    entry.setId(doc.getId());
                                }
                                entryObjectsList.add(entry);

                                Map<String, String> row = new HashMap<>();
                                row.put("title", entry.getTitle());
                                row.put("description", entry.getDescription());
                                entryMapList.add(row);
                            }
                        }
                    }

                    adapter.notifyDataSetChanged();
                    Log.d(TAG, "Real-time Firestore sync updated. Total entries: " + entryObjectsList.size());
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

            DataInput.updateEntryInFirestore(
                    entry.getId(),
                    newTitle,
                    newDesc,
                    unused -> Toast.makeText(MainActivity.this, "Entry updated in Firestore!", Toast.LENGTH_SHORT).show(),
                    e -> Toast.makeText(MainActivity.this, "Failed to update: " + e.getMessage(), Toast.LENGTH_SHORT).show()
            );
        });

        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());
        builder.show();
    }

    private void deleteEntry(Entry entry) {
        DataInput.deleteEntryFromFirestore(
                entry.getId(),
                unused -> Toast.makeText(MainActivity.this, "Entry deleted from Firestore!", Toast.LENGTH_SHORT).show(),
                e -> Toast.makeText(MainActivity.this, "Failed to delete: " + e.getMessage(), Toast.LENGTH_SHORT).show()
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (firestoreListener != null) {
            firestoreListener.remove();
        }
    }
}
