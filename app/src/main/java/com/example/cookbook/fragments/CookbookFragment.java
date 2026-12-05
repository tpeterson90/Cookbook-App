package com.example.cookbook.fragments;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cookbook.R;
import com.example.cookbook.Recipe;
import com.example.cookbook.RecipeGroceryHelper;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CookbookFragment extends Fragment {

    private DatabaseReference recipesRef;
    private String userId;

    private LinearLayout recipeList;
    private EditText searchInput;
    private TextView emptyMessage;

    private final List<Recipe> recipes = new ArrayList<>();
    private ValueEventListener listener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_cookbook,
                container,
                false
        );

        recipeList = view.findViewById(R.id.recipeList);
        searchInput = view.findViewById(R.id.recipeSearch);
        emptyMessage = view.findViewById(R.id.emptyRecipesMessage);

        Button addButton = view.findViewById(R.id.addRecipeButton);

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            addButton.setEnabled(false);
            emptyMessage.setText("Please log in to view your recipes.");
            return view;
        }

        userId = FirebaseAuth.getInstance()
                .getCurrentUser()
                .getUid();

        recipesRef = FirebaseDatabase.getInstance()
                .getReference("CookbookRecipes");

        addButton.setOnClickListener(v -> showRecipeDialog(null));

        searchInput.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {
                renderRecipes(s.toString());
            }

            @Override
            public void afterTextChanged(Editable e) {
            }
        });

        loadRecipes();

        return view;
    }

    // Loads recipes belonging to the signed-in user
    private void loadRecipes() {

        listener = new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                recipes.clear();

                for (DataSnapshot child : snapshot.getChildren()) {

                    Recipe recipe = child.getValue(Recipe.class);

                    if (recipe != null && userId.equals(recipe.getUserID())) {

                        if (recipe.getRecipeID() == null) {
                            recipe.setRecipeID(child.getKey());
                        }

                        recipes.add(recipe);
                    }
                }

                renderRecipes(searchInput.getText().toString());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

                if (getContext() != null) {
                    Toast.makeText(
                            getContext(),
                            "Could not load recipes: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }
        };

        recipesRef.orderByChild("userID")
                .equalTo(userId)
                .addValueEventListener(listener);
    }

    // Displays recipes and filters search results
    private void renderRecipes(String query) {

        if (!isAdded()) return;

        recipeList.removeAllViews();

        int shown = 0;

        for (Recipe recipe : recipes) {

            String name = recipe.getName() == null
                    ? ""
                    : recipe.getName();

            if (!name.toLowerCase(Locale.ROOT)
                    .contains(query.toLowerCase(Locale.ROOT))) {
                continue;
            }

            shown++;

            LinearLayout card = new LinearLayout(requireContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(28, 22, 28, 22);
            card.setBackgroundResource(
                    android.R.drawable.dialog_holo_light_frame
            );

            TextView title = new TextView(requireContext());
            title.setText(name);
            title.setTextSize(19);
            title.setTextColor(0xFF29332C);
            title.setTypeface(null, android.graphics.Typeface.BOLD);

            TextView meta = new TextView(requireContext());

            String time = recipe.getPrepTime() == null
                    ? "Time not set"
                    : recipe.getPrepTime() + " min";

            String level = recipe.getDifficulty() == null
                    ? ""
                    : " • " + recipe.getDifficulty();

            meta.setText(time + level);
            meta.setTextColor(0xFF858B82);

            card.addView(title);
            card.addView(meta);

            if (recipe.getDescription() != null
                    && !recipe.getDescription().trim().isEmpty()) {

                TextView description = new TextView(requireContext());
                description.setText(recipe.getDescription());
                description.setPadding(0, 8, 0, 0);

                card.addView(description);
            }

            card.setOnClickListener(v -> {

                RecipeDetailFragment detailFragment =
                        RecipeDetailFragment.newInstance(recipe);

                requireActivity()
                        .getSupportFragmentManager()
                        .beginTransaction()
                        .replace(
                                R.id.fragmentContainer,
                                detailFragment,
                                "recipe_detail"
                        )
                        .addToBackStack("recipe_detail")
                        .commit();
            });

            card.setOnLongClickListener(v -> {

                new AlertDialog.Builder(requireContext())
                        .setTitle(name)
                        .setItems(
                                new String[]{"Edit recipe", "Delete recipe"},
                                (dialog, which) -> {

                                    if (which == 0) {
                                        showRecipeDialog(recipe);
                                    } else {
                                        confirmDelete(recipe);
                                    }
                                }
                        )
                        .show();

                return true;
            });

            LinearLayout.LayoutParams params =
                    new LinearLayout.LayoutParams(-1, -2);

            params.setMargins(0, 8, 0, 12);

            recipeList.addView(card, params);
        }

        emptyMessage.setVisibility(
                shown == 0 ? View.VISIBLE : View.GONE
        );

        emptyMessage.setText(
                query.isEmpty()
                        ? "Your cookbook is empty. Add your first recipe!"
                        : "No recipes match your search."
        );
    }

    // Opens the create or edit recipe form
    private void showRecipeDialog(@Nullable Recipe existing) {

        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);

        int pad = (int) (20 *
                getResources().getDisplayMetrics().density);

        form.setPadding(pad, 0, pad, 0);

        EditText name = field(
                "Recipe name",
                existing == null ? "" : existing.getName()
        );

        EditText description = field(
                "Short description",
                existing == null ? "" : existing.getDescription()
        );

        EditText time = field(
                "Preparation time (minutes)",
                existing == null ? "" : existing.getPrepTime()
        );

        time.setInputType(
                android.text.InputType.TYPE_CLASS_NUMBER
        );

        EditText difficulty = field(
                "Difficulty (Easy, Medium, Hard)",
                existing == null ? "" : existing.getDifficulty()
        );

        EditText ingredients = field(
                "Ingredients (one per line, e.g. 200 g flour)",
                existing == null ? "" : join(existing.getIngredients())
        );

        ingredients.setMinLines(4);
        ingredients.setGravity(android.view.Gravity.TOP);

        EditText instructions = field(
                "Cooking instructions (one step per line)",
                existing == null ? "" : existing.getInstructions()
        );

        instructions.setMinLines(5);
        instructions.setGravity(android.view.Gravity.TOP);

        form.addView(name);
        form.addView(description);
        form.addView(time);
        form.addView(difficulty);
        form.addView(ingredients);
        form.addView(instructions);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(existing == null ? "Create Recipe" : "Edit Recipe")
                .setView(form)
                .setPositiveButton(existing == null ? "Save" : "Update", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(v -> {

                            String recipeName =
                                    name.getText().toString().trim();

                            String prep =
                                    time.getText().toString().trim();

                            List<String> ingredientLines =
                                    splitLines(ingredients.getText().toString());

                            String steps =
                                    instructions.getText().toString().trim();

                            if (recipeName.isEmpty()
                                    || ingredientLines.isEmpty()
                                    || steps.isEmpty()) {

                                Toast.makeText(
                                        requireContext(),
                                        "Add a recipe name, ingredients, and instructions.",
                                        Toast.LENGTH_LONG
                                ).show();

                                return;
                            }

                            if (!prep.isEmpty()) {
                                try {
                                    if (Integer.parseInt(prep) <= 0) {
                                        throw new NumberFormatException();
                                    }
                                } catch (NumberFormatException ex) {
                                    time.setError("Enter a positive number of minutes");
                                    return;
                                }
                            }

                            String id = existing == null
                                    ? recipesRef.push().getKey()
                                    : existing.getRecipeID();

                            if (id == null) return;

                            Recipe recipe = new Recipe(
                                    id,
                                    userId,
                                    recipeName,
                                    description.getText().toString().trim(),
                                    prep,
                                    difficulty.getText().toString().trim(),
                                    ingredientLines,
                                    steps
                            );
                            if (existing != null) {
                                recipe.setImage(existing.getImage());
                            }

                            recipesRef.child(id)
                                    .setValue(recipe)
                                    .addOnSuccessListener(unused -> {

                                        if (getContext() != null) {
                                            Toast.makeText(
                                                    getContext(),
                                                    "Recipe saved",
                                                    Toast.LENGTH_SHORT
                                            ).show();
                                        }
                                    })
                                    .addOnFailureListener(e -> {

                                        if (getContext() != null) {
                                            Toast.makeText(
                                                    getContext(),
                                                    "Save failed: " + e.getMessage(),
                                                    Toast.LENGTH_LONG
                                            ).show();
                                        }
                                    });

                            dialog.dismiss();
                        })
        );

        dialog.show();
    }

    // Creates a text input field
    private EditText field(String hint, String value) {

        EditText edit = new EditText(requireContext());
        edit.setHint(hint);

        if (value != null) {
            edit.setText(value);
        }

        return edit;
    }

    // Splits multiline text into individual entries
    private List<String> splitLines(String value) {

        List<String> lines = new ArrayList<>();

        for (String line : value.split("\\r?\\n")) {
            if (!line.trim().isEmpty()) {
                lines.add(line.trim());
            }
        }

        return lines;
    }

    // Joins ingredient entries for editing
    private String join(List<String> values) {

        if (values == null) return "";

        StringBuilder result = new StringBuilder();

        for (String value : values) {

            if (result.length() > 0) {
                result.append("\n");
            }

            result.append(value);
        }

        return result.toString();
    }

    // Displays recipe details and grocery action
    private void showRecipeDetails(Recipe recipe) {

        StringBuilder body = new StringBuilder();

        body.append(
                recipe.getDescription() == null
                        ? ""
                        : recipe.getDescription() + "\n\n"
        );

        body.append("Preparation: ")
                .append(
                        recipe.getPrepTime() == null
                                || recipe.getPrepTime().isEmpty()
                                ? "Not set"
                                : recipe.getPrepTime() + " minutes"
                )
                .append("\n");

        body.append("Difficulty: ")
                .append(
                        recipe.getDifficulty() == null
                                || recipe.getDifficulty().isEmpty()
                                ? "Not set"
                                : recipe.getDifficulty()
                )
                .append("\n\nIngredients\n");

        if (recipe.getIngredients() != null) {
            for (String ingredient : recipe.getIngredients()) {
                body.append("• ")
                        .append(ingredient)
                        .append("\n");
            }
        }

        body.append("\nInstructions\n")
                .append(
                        recipe.getInstructions() == null
                                ? ""
                                : recipe.getInstructions()
                );

        new AlertDialog.Builder(requireContext())
                .setTitle(recipe.getName())
                .setMessage(body.toString())
                .setPositiveButton(
                        "Add Missing Ingredients",
                        (dialog, which) -> addMissingIngredients(recipe)
                )
                .setNeutralButton(
                        "Edit",
                        (dialog, which) -> showRecipeDialog(recipe)
                )
                .setNegativeButton("Close", null)
                .show();
    }

    // Sends the selected recipe to the Pantry-aware grocery helper
    private void addMissingIngredients(Recipe recipe) {

        if (!isAdded() || userId == null) return;

        List<Recipe> selectedRecipes = new ArrayList<>();
        selectedRecipes.add(recipe);

        RecipeGroceryHelper.addRecipesToGroceries(
                requireContext(),
                userId,
                selectedRecipes
        );
    }

    // Confirms recipe deletion
    private void confirmDelete(Recipe recipe) {

        new AlertDialog.Builder(requireContext())
                .setTitle("Delete recipe?")
                .setMessage(
                        "This will permanently remove "
                                + recipe.getName()
                                + " from your cookbook."
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {

                    if (recipe.getRecipeID() != null) {

                        recipesRef.child(recipe.getRecipeID())
                                .removeValue()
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
                })
                .show();
    }

    @Override
    public void onDestroyView() {

        if (recipesRef != null && listener != null) {
            recipesRef.removeEventListener(listener);
        }

        super.onDestroyView();
    }
}
