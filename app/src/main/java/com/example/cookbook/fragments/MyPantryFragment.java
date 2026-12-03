
package com.example.cookbook.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cookbook.PantryItem;
import com.example.cookbook.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;

public class MyPantryFragment extends Fragment {

    private DatabaseReference pantryRef;

    private Button addIngredientButton;
    private EditText searchPantry;
    private LinearLayout ingredientList;
    private TextView emptyPantryMessage;
    private TextView pantryItemCount;

    private ArrayList<PantryItem> pantryItems = new ArrayList<>();

    private String currentUserID;
    private ValueEventListener pantryListener;

    private final String[] units = {
            "Pieces",
            "Cups",
            "Tablespoons",
            "Teaspoons",
            "Grams (g)",
            "Kilograms (kg)",
            "Milliliters (ml)",
            "Liters (L)",
            "Ounces (oz)",
            "Pounds (lbs)",
            "Cans",
            "Bottles"
    };

    // Create Pantry screen
    @Nullable
    @Override
    public View onCreateView(
            LayoutInflater inflater,
            ViewGroup container,
            Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.my_pantry,
                container,
                false
        );

        // Connect XML elements
        addIngredientButton =
                view.findViewById(R.id.addIngredientButton);

        searchPantry =
                view.findViewById(R.id.searchPantry);

        ingredientList =
                view.findViewById(R.id.ingredientList);

        emptyPantryMessage =
                view.findViewById(R.id.emptyPantryMessage);

        pantryItemCount =
                view.findViewById(R.id.pantryItemCount);

        // Check Firebase Authentication
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {

            Toast.makeText(
                    requireContext(),
                    "Please log in first",
                    Toast.LENGTH_SHORT
            ).show();

            addIngredientButton.setEnabled(false);
            return view;
        }

        // Get current user
        currentUserID = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        // Initialize Firebase
        pantryRef = FirebaseDatabase.getInstance()
                .getReference("PantryItems");

        // Add ingredient button
        addIngredientButton.setOnClickListener(v ->
                showAddIngredientDialog()
        );

        // Load pantry items
        loadPantryItems();

        // Search ingredients
        searchPantry.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s,
                    int start,
                    int count,
                    int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s,
                    int start,
                    int before,
                    int count) {

                displayPantryItems(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        return view;
    }

    // Create measurement unit dropdown
    private Spinner createUnitSpinner(String selectedUnit) {

        Spinner spinner = new Spinner(requireContext());

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                units
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);

        int position = adapter.getPosition(selectedUnit);

        if (position >= 0) {
            spinner.setSelection(position);
        }

        return spinner;
    }

    // Create dialog layout
    private LinearLayout createDialogLayout() {

        LinearLayout layout =
                new LinearLayout(requireContext());

        layout.setOrientation(LinearLayout.VERTICAL);

        int padding = (int) (
                20 * getResources()
                        .getDisplayMetrics().density
        );

        layout.setPadding(
                padding,
                padding,
                padding,
                padding
        );

        return layout;
    }

    // Open Add Ingredient dialog
    private void showAddIngredientDialog() {

        LinearLayout layout = createDialogLayout();

        EditText ingredientInput =
                new EditText(requireContext());

        ingredientInput.setHint("Ingredient name");

        EditText quantityInput =
                new EditText(requireContext());

        quantityInput.setHint("Quantity");

        quantityInput.setInputType(
                android.text.InputType.TYPE_CLASS_NUMBER
        );

        TextView unitLabel =
                new TextView(requireContext());

        unitLabel.setText("Measurement Unit");
        unitLabel.setTextSize(14);
        unitLabel.setPadding(0, 16, 0, 4);

        Spinner unitSpinner = createUnitSpinner("Pieces");

        layout.addView(ingredientInput);
        layout.addView(quantityInput);
        layout.addView(unitLabel);
        layout.addView(unitSpinner);

        AlertDialog dialog =
                new AlertDialog.Builder(requireContext())
                        .setTitle("Add Ingredient")
                        .setView(layout)
                        .setPositiveButton("Add", null)
                        .setNegativeButton("Cancel", null)
                        .create();

        // Show dialog before attaching button listener
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String name = ingredientInput
                            .getText().toString().trim();

                    String quantityText = quantityInput
                            .getText().toString().trim();

                    String unit = unitSpinner
                            .getSelectedItem().toString();

                    if (name.isEmpty() || quantityText.isEmpty()) {

                        Toast.makeText(
                                requireContext(),
                                "Please fill in all fields",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    int quantity;

                    try {
                        quantity = Integer.parseInt(quantityText);

                    } catch (NumberFormatException e) {

                        Toast.makeText(
                                requireContext(),
                                "Enter a valid quantity",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    if (quantity <= 0) {

                        Toast.makeText(
                                requireContext(),
                                "Quantity must be greater than zero",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    addIngredient(name, quantity, unit);
                    dialog.dismiss();
                });
    }

    // Save new ingredient to Firebase
    private void addIngredient(
            String name,
            int quantity,
            String unit) {

        android.util.Log.d(
                "PANTRY_DEBUG",
                "Add button triggered"
        );

        if (currentUserID == null || pantryRef == null) {

            Toast.makeText(
                    requireContext(),
                    "Unable to connect to Firebase",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String itemID = pantryRef.push().getKey();

        if (itemID == null) {

            Toast.makeText(
                    requireContext(),
                    "Unable to create ingredient",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        PantryItem item = new PantryItem(
                itemID,
                currentUserID,
                name,
                quantity,
                unit
        );

        pantryRef.child(itemID)
                .setValue(item)

                .addOnSuccessListener(unused -> {

                    android.util.Log.d(
                            "PANTRY_DEBUG",
                            "Firebase save successful"
                    );

                    if (getContext() != null) {

                        Toast.makeText(
                                getContext(),
                                "Ingredient added!",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })

                .addOnFailureListener(e -> {

                    android.util.Log.e(
                            "PANTRY_DEBUG",
                            "Firebase save failed",
                            e
                    );

                    if (getContext() != null) {

                        Toast.makeText(
                                getContext(),
                                "Failed to add: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // Open Edit Ingredient dialog
    private void showEditIngredientDialog(PantryItem item) {

        LinearLayout layout = createDialogLayout();

        EditText nameInput =
                new EditText(requireContext());

        nameInput.setHint("Ingredient name");
        nameInput.setText(item.getIngredientName());

        EditText quantityInput =
                new EditText(requireContext());

        quantityInput.setHint("Quantity");

        quantityInput.setInputType(
                android.text.InputType.TYPE_CLASS_NUMBER
        );

        quantityInput.setText(
                String.valueOf(item.getQuantity())
        );

        TextView unitLabel =
                new TextView(requireContext());

        unitLabel.setText("Measurement Unit");
        unitLabel.setPadding(0, 16, 0, 4);

        Spinner unitSpinner =
                createUnitSpinner(item.getUnit());

        layout.addView(nameInput);
        layout.addView(quantityInput);
        layout.addView(unitLabel);
        layout.addView(unitSpinner);

        AlertDialog dialog =
                new AlertDialog.Builder(requireContext())
                        .setTitle("Edit Ingredient")
                        .setView(layout)
                        .setPositiveButton("Save", null)
                        .setNegativeButton("Cancel", null)
                        .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String name = nameInput
                            .getText().toString().trim();

                    String quantityText = quantityInput
                            .getText().toString().trim();

                    if (name.isEmpty() || quantityText.isEmpty()) {

                        Toast.makeText(
                                requireContext(),
                                "Please fill in all fields",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    int quantity;

                    try {
                        quantity = Integer.parseInt(quantityText);

                    } catch (NumberFormatException e) {

                        Toast.makeText(
                                requireContext(),
                                "Enter a valid quantity",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    if (quantity <= 0) {

                        Toast.makeText(
                                requireContext(),
                                "Quantity must be greater than zero",
                                Toast.LENGTH_SHORT
                        ).show();

                        return;
                    }

                    item.setIngredientName(name);
                    item.setQuantity(quantity);
                    item.setUnit(
                            unitSpinner.getSelectedItem().toString()
                    );

                    updateIngredient(item);
                    dialog.dismiss();
                });
    }

    // Update ingredient in Firebase
    private void updateIngredient(PantryItem item) {

        String itemID = item.getPantryItemID();

        if (itemID == null || pantryRef == null) {

            Toast.makeText(
                    requireContext(),
                    "Ingredient ID is missing",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        pantryRef.child(itemID)
                .setValue(item)

                .addOnSuccessListener(unused -> {

                    if (getContext() != null) {

                        Toast.makeText(
                                getContext(),
                                "Ingredient updated!",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })

                .addOnFailureListener(e -> {

                    if (getContext() != null) {

                        Toast.makeText(
                                getContext(),
                                "Update failed: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // Show delete confirmation
    private void showDeleteConfirmation(PantryItem item) {

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Ingredient")
                .setMessage(
                        "Delete " + item.getIngredientName()
                                + " from your pantry?"
                )
                .setPositiveButton("Delete", (dialog, which) -> {

                    String itemID = item.getPantryItemID();

                    if (itemID == null || pantryRef == null) {
                        return;
                    }

                    deleteIngredient(itemID);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Delete ingredient from Firebase
    private void deleteIngredient(String itemID) {

        pantryRef.child(itemID)
                .removeValue()

                .addOnSuccessListener(unused -> {

                    if (getContext() != null) {

                        Toast.makeText(
                                getContext(),
                                "Ingredient deleted!",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })

                .addOnFailureListener(e -> {

                    if (getContext() != null) {

                        Toast.makeText(
                                getContext(),
                                "Delete failed: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    // Retrieve current user's ingredients from Firebase
    private void loadPantryItems() {

        pantryListener = new ValueEventListener() {

            @Override
            public void onDataChange(
                    @NonNull DataSnapshot snapshot) {

                pantryItems.clear();

                for (DataSnapshot itemSnapshot :
                        snapshot.getChildren()) {

                    PantryItem item =
                            itemSnapshot.getValue(PantryItem.class);

                    if (item != null) {

                        if (item.getPantryItemID() == null) {

                            item.setPantryItemID(
                                    itemSnapshot.getKey()
                            );
                        }

                        pantryItems.add(item);
                    }
                }

                if (getView() != null) {

                    displayPantryItems(
                            searchPantry.getText().toString()
                    );
                }
            }

            @Override
            public void onCancelled(
                    @NonNull DatabaseError error) {

                if (getContext() != null) {

                    Toast.makeText(
                            getContext(),
                            "Firebase error: "
                                    + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }
        };

        pantryRef.orderByChild("userID")
                .equalTo(currentUserID)
                .addValueEventListener(pantryListener);
    }

    // Display pantry ingredients
    private void displayPantryItems(String search) {

        if (getContext() == null) {
            return;
        }

        ingredientList.removeAllViews();

        int count = 0;

        for (PantryItem item : pantryItems) {

            if (item.getIngredientName() == null) {
                continue;
            }

            if (!item.getIngredientName()
                    .toLowerCase()
                    .contains(search.toLowerCase())) {

                continue;
            }

            count++;

            // Create ingredient row
            LinearLayout row =
                    new LinearLayout(requireContext());

            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 16, 0, 16);

            // Ingredient name
            TextView ingredientName =
                    new TextView(requireContext());

            ingredientName.setText(
                    item.getIngredientName()
            );

            ingredientName.setTextSize(16);

            ingredientName.setTextColor(
                    android.graphics.Color.rgb(41, 51, 44)
            );

            LinearLayout.LayoutParams nameParams =
                    new LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.WRAP_CONTENT,
                            1
                    );

            ingredientName.setLayoutParams(nameParams);

            // Quantity and unit
            TextView quantityView =
                    new TextView(requireContext());

            quantityView.setText(
                    item.getQuantity() + " " + item.getUnit()
            );

            quantityView.setTextSize(14);

            quantityView.setTextColor(
                    android.graphics.Color.rgb(133, 139, 130)
            );

            row.addView(ingredientName);
            row.addView(quantityView);

            // Tap to edit ingredient
            row.setOnClickListener(v ->
                    showEditIngredientDialog(item)
            );

            // Long press to delete ingredient
            row.setOnLongClickListener(v -> {

                showDeleteConfirmation(item);
                return true;
            });

            ingredientList.addView(row);

            // Add divider
            View divider = new View(requireContext());

            divider.setBackgroundColor(
                    android.graphics.Color.rgb(230, 230, 223)
            );

            LinearLayout.LayoutParams dividerParams =
                    new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            1
                    );

            divider.setLayoutParams(dividerParams);

            ingredientList.addView(divider);
        }

        // Update item count
        pantryItemCount.setText(
                count + (count == 1 ? " item" : " items")
        );

        // Show empty state
        if (count == 0) {

            emptyPantryMessage.setVisibility(View.VISIBLE);

            if (search.isEmpty()) {

                emptyPantryMessage.setText(
                        "Your pantry is empty.\n"
                                + "Add ingredients to get started!"
                );

            } else {

                emptyPantryMessage.setText(
                        "No matching ingredients found."
                );
            }

        } else {

            emptyPantryMessage.setVisibility(View.GONE);
        }
    }

    // Remove Firebase listener when leaving screen
    @Override
    public void onDestroyView() {

        if (pantryRef != null && pantryListener != null) {

            pantryRef.removeEventListener(pantryListener);
            pantryListener = null;
        }

        super.onDestroyView();
    }
}
