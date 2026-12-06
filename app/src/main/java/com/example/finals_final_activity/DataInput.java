package com.example.finals_final_activity;

import android.util.Log;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.FirebaseFirestore;

public class DataInput {
    public static final String TAG = "FirebaseSync";

    public String id;
    public String title;
    public String description;

    public DataInput() {}

    public DataInput(String id, String title, String description) {
        this.id = id;
        this.title = title;
        this.description = description;
    }

    public static void saveEntry(String title, String description, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        DatabaseReference rtdb = FirebaseDatabase.getInstance().getReference("entries");
        String entryId = rtdb.push().getKey();

        if (entryId == null) {
            entryId = String.valueOf(System.currentTimeMillis());
        }

        Entry entry = new Entry(entryId, title, description);
        String finalEntryId = entryId;

        rtdb.child(entryId).setValue(entry)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Entry saved to Realtime Database with ID: " + finalEntryId);
                    if (onSuccess != null) {
                        onSuccess.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save to Realtime Database: " + e.getMessage(), e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });

        try {
            FirebaseFirestore.getInstance().collection("entries").document(entryId).set(entry)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Entry also saved to Firestore with ID: " + finalEntryId))
                    .addOnFailureListener(e -> Log.w(TAG, "Firestore write warning: " + e.getMessage()));
        } catch (Exception e) {
            Log.w(TAG, "Firestore not available: " + e.getMessage());
        }
    }

    public static void updateEntry(String entryId, String newTitle, String newDescription, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        DatabaseReference rtdb = FirebaseDatabase.getInstance().getReference("entries");
        Entry entry = new Entry(entryId, newTitle, newDescription);

        rtdb.child(entryId).setValue(entry)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Entry updated in Realtime Database with ID: " + entryId);
                    if (onSuccess != null) {
                        onSuccess.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update in Realtime Database: " + e.getMessage(), e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });

        try {
            FirebaseFirestore.getInstance().collection("entries").document(entryId).set(entry)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Entry updated in Firestore with ID: " + entryId))
                    .addOnFailureListener(e -> Log.w(TAG, "Firestore update warning: " + e.getMessage()));
        } catch (Exception e) {
            Log.w(TAG, "Firestore not available: " + e.getMessage());
        }
    }

    public static void deleteEntry(String entryId, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        DatabaseReference rtdb = FirebaseDatabase.getInstance().getReference("entries");

        rtdb.child(entryId).removeValue()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Entry deleted from Realtime Database with ID: " + entryId);
                    if (onSuccess != null) {
                        onSuccess.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete from Realtime Database: " + e.getMessage(), e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });

        try {
            FirebaseFirestore.getInstance().collection("entries").document(entryId).delete()
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Entry deleted from Firestore with ID: " + entryId))
                    .addOnFailureListener(e -> Log.w(TAG, "Firestore delete warning: " + e.getMessage()));
        } catch (Exception e) {
            Log.w(TAG, "Firestore not available: " + e.getMessage());
        }
    }
}
