
package com.example.cookbook.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cookbook.PantryItem;
import com.example.cookbook.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;

public class RecipeDetailFragment extends Fragment {

    private Button addIngredientsButton;

    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore firestore;

    private static class RecipeIngredient {

        String name;
        String amount;

        RecipeIngredient(String name, String amount) {
            this.name = name;
            this.amount = amount;
        }
    }

    // Ingredients required for Lemon Basil Orzo
    private final List<RecipeIngredient> recipeIngredients =
            Arrays.asList(
                    new RecipeIngredient("Orzo", "160 g"),
                    new RecipeIngredient("Zucchini", "1 medium"),
                    new RecipeIngredient("Fresh basil", "1 handful"),
                    new RecipeIngredient("Frozen Peas", "100 g"),
                    new RecipeIngredient("Parmesan", "30 g"),
                    new RecipeIngredient("Olive Oil", "2 tbsp")
            );

    public RecipeDetailFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_recipe_detail,
                container,
                false
        );

        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        addIngredientsButton =
                view.findViewById(R.id.addIngredientsButton);

        addIngredientsButton.setOnClickListener(v ->
                checkPantry()
        );

        return view;
    }

    // Check the user's pantry against recipe ingredients
    private void checkPantry() {

        FirebaseUser user = firebaseAuth.getCurrentUser();

        if (user == null) {
            showToast("Please sign in first.");
            return;
        }

        addIngredientsButton.setEnabled(false);

        FirebaseDatabase.getInstance()
                .getReference("PantryItems")
                .orderByChild("userID")
                .equalTo(user.getUid())
                .get()
                .addOnSuccessListener(snapshot -> {

                    Set<String> pantryNames = new HashSet<>();

                    for (DataSnapshot itemSnapshot :
                            snapshot.getChildren()) {

                        PantryItem item =
                                itemSnapshot.getValue(PantryItem.class);

                        if (item != null
                                && item.getIngredientName() != null) {

                            pantryNames.add(
                                    normalizeName(
                                            item.getIngredientName()
                                    )
                            );
                        }
                    }

                    findMissingIngredients(
                            user.getUid(),
                            pantryNames
                    );
                })
                .addOnFailureListener(error -> {

                    addIngredientsButton.setEnabled(true);

                    showToast(
                            "Unable to check pantry: "
                                    + error.getMessage()
                    );
                });
    }

    // Identify recipe ingredients not found in the pantry
    private void findMissingIngredients(
            String userID,
            Set<String> pantryNames) {

        List<RecipeIngredient> missingIngredients =
                new ArrayList<>();

        for (RecipeIngredient ingredient :
                recipeIngredients) {

            String recipeName =
                    normalizeName(ingredient.name);

            if (!pantryNames.contains(recipeName)) {
                missingIngredients.add(ingredient);
            }
        }

        if (missingIngredients.isEmpty()) {

            addIngredientsButton.setEnabled(true);

            showToast(
                    "You already have all the recipe ingredients!"
            );

            return;
        }

        addMissingIngredientsToGroceries(
                userID,
                missingIngredients
        );
    }

    // Add missing ingredients to the user's Firestore grocery list
    private void addMissingIngredientsToGroceries(
            String userID,
            List<RecipeIngredient> missingIngredients) {

        firestore.collection("users")
                .document(userID)
                .collection("groceries")
                .get()
                .addOnSuccessListener(snapshot -> {

                    Set<String> existingGroceries =
                            new HashSet<>();

                    for (DocumentSnapshot document :
                            snapshot.getDocuments()) {

                        String name = document.getString("name");

                        if (name != null) {
                            existingGroceries.add(
                                    normalizeName(name)
                            );
                        }
                    }

                    WriteBatch batch = firestore.batch();

                    int addedCount = 0;

                    for (RecipeIngredient ingredient :
                            missingIngredients) {

                        String groceryName =
                                ingredient.name
                                        + " - "
                                        + ingredient.amount;

                        String normalized =
                                normalizeName(ingredient.name);

                        // Avoid adding an ingredient already on the list
                        if (existingGroceries.contains(normalized)) {
                            continue;
                        }

                        String itemID = firestore
                                .collection("users")
                                .document(userID)
                                .collection("groceries")
                                .document()
                                .getId();

                        Map<String, Object> grocery =
                                new HashMap<>();

                        grocery.put("id", itemID);
                        grocery.put("name", groceryName);
                        grocery.put("checked", false);
                        grocery.put(
                                "createdAt",
                                FieldValue.serverTimestamp()
                        );

                        batch.set(
                                firestore.collection("users")
                                        .document(userID)
                                        .collection("groceries")
                                        .document(itemID),
                                grocery
                        );

                        existingGroceries.add(normalized);
                        addedCount++;
                    }

                    final int totalAdded = addedCount;

                    if (totalAdded == 0) {

                        addIngredientsButton.setEnabled(true);

                        showToast(
                                "Missing ingredients are already on your grocery list."
                        );

                        return;
                    }

                    batch.commit()
                            .addOnSuccessListener(unused -> {

                                addIngredientsButton.setEnabled(true);

                                showToast(
                                        totalAdded
                                                + " ingredients added to Groceries!"
                                );
                            })
                            .addOnFailureListener(error -> {

                                addIngredientsButton.setEnabled(true);

                                showToast(
                                        "Unable to update groceries: "
                                                + error.getMessage()
                                );
                            });
                })
                .addOnFailureListener(error -> {

                    addIngredientsButton.setEnabled(true);

                    showToast(
                            "Unable to load grocery list: "
                                    + error.getMessage()
                    );
                });
    }

    // Normalize ingredient names for comparison
    private String normalizeName(String name) {

        return name.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }

    // Display feedback
    private void showToast(String message) {

        if (getContext() != null) {

            Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
