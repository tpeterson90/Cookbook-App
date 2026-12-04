package com.example.cookbook.fragments;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class RecipeDetailFragment extends Fragment {

    private static final String ARG_ID = "recipe_id";
    private static final String ARG_NAME = "recipe_name";
    private static final String ARG_DESCRIPTION = "recipe_description";
    private static final String ARG_TIME = "recipe_time";
    private static final String ARG_DIFFICULTY = "recipe_difficulty";
    private static final String ARG_INGREDIENTS = "recipe_ingredients";
    private static final String ARG_INSTRUCTIONS = "recipe_instructions";

    private Recipe recipe;

    public RecipeDetailFragment() {
    }

    public static RecipeDetailFragment newInstance(Recipe recipe) {

        RecipeDetailFragment fragment = new RecipeDetailFragment();

        Bundle args = new Bundle();

        args.putString(ARG_ID, recipe.getRecipeID());
        args.putString(ARG_NAME, recipe.getName());
        args.putString(ARG_DESCRIPTION, recipe.getDescription());
        args.putString(ARG_TIME, recipe.getPrepTime());
        args.putString(ARG_DIFFICULTY, recipe.getDifficulty());
        args.putString(ARG_INSTRUCTIONS, recipe.getInstructions());

        ArrayList<String> ingredients = recipe.getIngredients() == null
                ? new ArrayList<>()
                : new ArrayList<>(recipe.getIngredients());

        args.putStringArrayList(ARG_INGREDIENTS, ingredients);

        fragment.setArguments(args);

        return fragment;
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

        Bundle args = getArguments();

        if (args == null) {
            return view;
        }

        String userId = FirebaseAuth.getInstance()
                .getCurrentUser() == null
                ? null
                : FirebaseAuth.getInstance().getCurrentUser().getUid();

        recipe = new Recipe(
                args.getString(ARG_ID),
                userId,
                args.getString(ARG_NAME),
                args.getString(ARG_DESCRIPTION),
                args.getString(ARG_TIME),
                args.getString(ARG_DIFFICULTY),
                args.getStringArrayList(ARG_INGREDIENTS),
                args.getString(ARG_INSTRUCTIONS)
        );

        TextView title = view.findViewById(R.id.detailRecipeName);
        TextView description = view.findViewById(R.id.detailRecipeDescription);
        TextView prepTime = view.findViewById(R.id.detailPrepTime);
        TextView difficulty = view.findViewById(R.id.detailDifficulty);

        LinearLayout ingredientsContainer =
                view.findViewById(R.id.detailIngredientsContainer);

        LinearLayout instructionsContainer =
                view.findViewById(R.id.detailInstructionsContainer);

        title.setText(recipe.getName());
        description.setText(
                emptyValue(recipe.getDescription(), "No description provided.")
        );

        prepTime.setText(
                recipe.getPrepTime() == null || recipe.getPrepTime().isEmpty()
                        ? "Preparation time not set"
                        : recipe.getPrepTime() + " minutes"
        );

        difficulty.setText(
                emptyValue(recipe.getDifficulty(), "Difficulty not set")
        );

        displayIngredients(ingredientsContainer);
        displayInstructions(instructionsContainer);

        Button addIngredients =
                view.findViewById(R.id.addIngredientsButton);

        Button addMeal =
                view.findViewById(R.id.addMealButton);

        addIngredients.setOnClickListener(v -> addMissingIngredients());

        addMeal.setOnClickListener(v -> showMealDatePicker());

        return view;
    }

    // Displays the recipe ingredients
    private void displayIngredients(LinearLayout container) {

        container.removeAllViews();

        List<String> ingredients = recipe.getIngredients();

        if (ingredients == null || ingredients.isEmpty()) {
            addText(container, "No ingredients listed.");
            return;
        }

        for (String ingredient : ingredients) {
            addText(container, "• " + ingredient);
            addDivider(container);
        }
    }

    // Displays the cooking instructions
    private void displayInstructions(LinearLayout container) {

        container.removeAllViews();

        String instructions = recipe.getInstructions();

        if (instructions == null || instructions.trim().isEmpty()) {
            addText(container, "No instructions provided.");
            return;
        }

        String[] steps = instructions.split("\\r?\\n");

        int stepNumber = 1;

        for (String step : steps) {

            if (step.trim().isEmpty()) continue;

            addText(container, stepNumber + ". " + step.trim());
            stepNumber++;
        }
    }

    // Creates a styled text element
    private void addText(LinearLayout container, String value) {

        TextView text = new TextView(requireContext());

        text.setText(value);
        text.setTextSize(15);
        text.setTextColor(0xFF29332C);
        text.setPadding(8, 14, 8, 14);

        container.addView(text);
    }

    // Adds a divider between ingredients
    private void addDivider(LinearLayout container) {

        View divider = new View(requireContext());

        divider.setBackgroundColor(0xFFD8D8D0);

        container.addView(divider,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        1
                ));
    }

    // Adds recipe shortages to the grocery list
    private void addMissingIngredients() {

        if (recipe == null) return;

        String userId = FirebaseAuth.getInstance()
                .getCurrentUser() == null
                ? null
                : FirebaseAuth.getInstance().getCurrentUser().getUid();

        if (userId == null) {
            showToast("Please sign in first.");
            return;
        }

        List<Recipe> selectedRecipes = new ArrayList<>();
        selectedRecipes.add(recipe);

        RecipeGroceryHelper.addRecipesToGroceries(
                requireContext(),
                userId,
                selectedRecipes
        );
    }

    // Opens a date picker for meal planning
    private void showMealDatePicker() {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog picker = new DatePickerDialog(
                requireContext(),
                (datePicker, year, month, day) -> {

                    Calendar selectedDate = Calendar.getInstance();

                    selectedDate.set(year, month, day);

                    chooseMealType(selectedDate);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.setTitle("Choose meal date");
        picker.show();
    }

    // Selects breakfast, lunch, or dinner
    private void chooseMealType(Calendar date) {

        String[] types = {"breakfast", "lunch", "dinner"};

        new AlertDialog.Builder(requireContext())
                .setTitle("Choose meal")
                .setItems(
                        new String[]{"Breakfast", "Lunch", "Dinner"},
                        (dialog, which) -> saveMeal(types[which], date)
                )
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Saves the recipe to the selected meal slot
    private void saveMeal(String type, Calendar date) {

        String userId = FirebaseAuth.getInstance()
                .getCurrentUser() == null
                ? null
                : FirebaseAuth.getInstance().getCurrentUser().getUid();

        if (userId == null) {
            showToast("Please sign in first.");
            return;
        }

        String dateKey = new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(date.getTime());

        Map<String, Object> meal = new HashMap<>();

        meal.put("recipeID", recipe.getRecipeID());
        meal.put("recipeName", recipe.getName());

        FirebaseDatabase.getInstance()
                .getReference("MealPlans")
                .child(userId)
                .child(dateKey)
                .child(type)
                .setValue(meal)
                .addOnSuccessListener(unused ->
                        showToast("Recipe added to Meal Planner!")
                )
                .addOnFailureListener(error ->
                        showToast("Could not save meal: " + error.getMessage())
                );
    }

    // Returns a fallback when text is empty
    private String emptyValue(String value, String fallback) {

        return value == null || value.trim().isEmpty()
                ? fallback
                : value;
    }

    // Displays feedback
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
