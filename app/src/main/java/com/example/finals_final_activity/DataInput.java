package com.example.finals_final_activity;

import android.util.Log;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class DataInput {
    public static final String TAG = "FirestoreSave";

    public String id;
    public String title;
    public String description;

    public DataInput() {}

    public DataInput(String id, String title, String description) {
        this.id = id;
        this.title = title;
        this.description = description;
    }

    public static void saveEntryToFirestore(String title, String description, OnSuccessListener<DocumentReference> onSuccess, OnFailureListener onFailure) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference docRef = db.collection("entries").document();
        String docId = docRef.getId();

        Entry entry = new Entry(docId, title, description);

        docRef.set(entry)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Entry successfully saved to Firestore with ID: " + docId);
                    if (onSuccess != null) {
                        onSuccess.onSuccess(docRef);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save entry to Firestore: " + e.getMessage(), e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });
    }

    public static void updateEntryInFirestore(String docId, String newTitle, String newDescription, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        Entry entry = new Entry(docId, newTitle, newDescription);

        db.collection("entries").document(docId).set(entry)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Entry successfully updated in Firestore for ID: " + docId);
                    if (onSuccess != null) {
                        onSuccess.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to update entry in Firestore: " + e.getMessage(), e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });
    }

    public static void deleteEntryFromFirestore(String docId, OnSuccessListener<Void> onSuccess, OnFailureListener onFailure) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("entries").document(docId).delete()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Entry successfully deleted from Firestore with ID: " + docId);
                    if (onSuccess != null) {
                        onSuccess.onSuccess(null);
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete entry from Firestore: " + e.getMessage(), e);
                    if (onFailure != null) {
                        onFailure.onFailure(e);
                    }
                });
    }
}
