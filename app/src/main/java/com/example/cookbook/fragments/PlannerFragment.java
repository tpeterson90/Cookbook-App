package com.example.cookbook.fragments;

import android.app.AlertDialog;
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
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class PlannerFragment extends Fragment {

    private String userId;
    private DatabaseReference recipesRef;
    private DatabaseReference plansRef;

    private final List<Recipe> recipes = new ArrayList<>();

    private Calendar selectedWeek = Calendar.getInstance();
    private Calendar selectedDay = Calendar.getInstance();

    private TextView selectedDayTitle;
    private TextView breakfastMeal;
    private TextView lunchMeal;
    private TextView dinnerMeal;

    private final String[] dayNames = {
            "Monday", "Tuesday", "Wednesday",
            "Thursday", "Friday", "Saturday", "Sunday"
    };

    private final int[] dayIds = {
            R.id.dayMonday,
            R.id.dayTuesday,
            R.id.dayWednesday,
            R.id.dayThursday,
            R.id.dayFriday,
            R.id.daySaturday,
            R.id.daySunday
    };

    private final Map<String, Recipe> plannedMeals = new HashMap<>();

    public PlannerFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_planner,
                container,
                false
        );

        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(requireContext(),
                    "Please sign in to use Meal Planner.",
                    Toast.LENGTH_LONG).show();
            return view;
        }

        userId = FirebaseAuth.getInstance()
                .getCurrentUser().getUid();

        recipesRef = FirebaseDatabase.getInstance()
                .getReference("CookbookRecipes");

        plansRef = FirebaseDatabase.getInstance()
                .getReference("MealPlans")
                .child(userId);

        selectedDayTitle = view.findViewById(R.id.selectedDayTitle);
        breakfastMeal = view.findViewById(R.id.breakfastMeal);
        lunchMeal = view.findViewById(R.id.lunchMeal);
        dinnerMeal = view.findViewById(R.id.dinnerMeal);

        // Allows users to remove a planned meal by tapping it
        breakfastMeal.setOnClickListener(v -> showMealOptions("breakfast"));
        lunchMeal.setOnClickListener(v -> showMealOptions("lunch"));
        dinnerMeal.setOnClickListener(v -> showMealOptions("dinner"));

        Button addMeal = view.findViewById(R.id.addMealButton);
        Button previous = view.findViewById(R.id.previousWeekButton);
        Button next = view.findViewById(R.id.nextWeekButton);

        addMeal.setOnClickListener(v -> showAddMealDialog());

        previous.setOnClickListener(v -> {
            selectedWeek.add(Calendar.WEEK_OF_YEAR, -1);
            selectMonday();
            loadSelectedDay();
        });

        next.setOnClickListener(v -> {
            selectedWeek.add(Calendar.WEEK_OF_YEAR, 1);
            selectMonday();
            loadSelectedDay();
        });

        for (int i = 0; i < dayIds.length; i++) {
            final int dayIndex = i;

            TextView day = view.findViewById(dayIds[i]);

            day.setOnClickListener(v -> {
                selectedDay = (Calendar) selectedWeek.clone();
                selectedDay.add(Calendar.DAY_OF_MONTH, dayIndex);
                loadSelectedDay();
            });
        }

        Button generate = new Button(requireContext());
        generate.setText("Generate Weekly Grocery List");
        generate.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF426B50)
        );
        generate.setTextColor(0xFFFFFFFF);

        LinearLayout root = (LinearLayout) ((android.widget.ScrollView) view)
                .getChildAt(0);

        root.addView(generate);

        generate.setOnClickListener(v -> generateWeeklyGroceries());

        selectMonday();
        loadRecipes();
        loadSelectedDay();

        return view;
    }

    // Sets the selected week to Monday
    private void selectMonday() {
        selectedWeek.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        selectedWeek.set(Calendar.HOUR_OF_DAY, 0);
        selectedWeek.set(Calendar.MINUTE, 0);
        selectedWeek.set(Calendar.SECOND, 0);
        selectedWeek.set(Calendar.MILLISECOND, 0);

        selectedDay = (Calendar) selectedWeek.clone();
    }

    // Loads the user's cookbook recipes
    private void loadRecipes() {
        recipesRef.orderByChild("userID")
                .equalTo(userId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    recipes.clear();

                    for (DataSnapshot child : snapshot.getChildren()) {
                        Recipe recipe = child.getValue(Recipe.class);

                        if (recipe != null) {
                            if (recipe.getRecipeID() == null) {
                                recipe.setRecipeID(child.getKey());
                            }

                            recipes.add(recipe);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(),
                                "Could not load recipes: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    // Displays the meals planned for the selected date
    private void loadSelectedDay() {

        String date = dateKey(selectedDay);

        selectedDayTitle.setText(
                new SimpleDateFormat("EEEE, MMM d", Locale.getDefault())
                        .format(selectedDay.getTime()) + "'s Meals"
        );

        plansRef.child(date).get()
                .addOnSuccessListener(snapshot -> {

                    plannedMeals.clear();

                    breakfastMeal.setText("No breakfast planned");
                    lunchMeal.setText("No lunch planned");
                    dinnerMeal.setText("No dinner planned");

                    for (DataSnapshot child : snapshot.getChildren()) {

                        String mealType = child.getKey();
                        String recipeId = child.child("recipeID").getValue(String.class);
                        String recipeName = child.child("recipeName").getValue(String.class);

                        if (mealType == null || recipeId == null) continue;

                        Recipe recipe = findRecipe(recipeId);

                        if (recipe != null) {
                            plannedMeals.put(mealType, recipe);
                        }

                        TextView target = getMealTextView(mealType);

                        if (target != null && recipeName != null) {
                            target.setText(recipeName);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(),
                                "Could not load meal plan: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    // Opens recipe and meal-type selection
    private void showAddMealDialog() {

        if (recipes.isEmpty()) {
            Toast.makeText(requireContext(),
                    "Add recipes to your Cookbook first.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        String[] names = new String[recipes.size()];

        for (int i = 0; i < recipes.size(); i++) {
            names[i] = recipes.get(i).getName();
        }

        new AlertDialog.Builder(requireContext())
                .setTitle("Choose a recipe")
                .setItems(names, (dialog, which) ->
                        chooseMealType(recipes.get(which)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Selects breakfast, lunch, or dinner
    private void chooseMealType(Recipe recipe) {

        String[] types = {"breakfast", "lunch", "dinner"};

        new AlertDialog.Builder(requireContext())
                .setTitle("Choose meal")
                .setItems(new String[]{"Breakfast", "Lunch", "Dinner"},
                        (dialog, which) -> saveMeal(types[which], recipe))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Saves the selected recipe for the selected date
    private void saveMeal(String type, Recipe recipe) {

        Map<String, Object> meal = new HashMap<>();

        meal.put("recipeID", recipe.getRecipeID());
        meal.put("recipeName", recipe.getName());

        plansRef.child(dateKey(selectedDay))
                .child(type)
                .setValue(meal)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(requireContext(),
                            "Meal saved!",
                            Toast.LENGTH_SHORT).show();

                    loadSelectedDay();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(),
                                "Could not save meal: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    // Displays options for a planned meal
    private void showMealOptions(String type) {

        TextView mealView = getMealTextView(type);

        if (mealView == null) return;

        String mealName = mealView.getText().toString();

        if (mealName.startsWith("No ")) {
            Toast.makeText(requireContext(),
                    "No meal planned for this slot.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(requireContext())
                .setTitle(mealName)
                .setMessage("Would you like to remove this meal?")
                .setPositiveButton("Remove Meal",
                        (dialog, which) -> removeMeal(type))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Removes a planned meal from Firebase
    private void removeMeal(String type) {

        String date = dateKey(selectedDay);

        plansRef.child(date)
                .child(type)
                .removeValue()
                .addOnSuccessListener(unused -> {
                    Toast.makeText(requireContext(),
                            "Meal removed!",
                            Toast.LENGTH_SHORT).show();

                    loadSelectedDay();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(),
                                "Could not remove meal: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    // Generates one combined grocery list for all planned meals in the displayed week
    private void generateWeeklyGroceries() {

        List<Recipe> weeklyRecipes = new ArrayList<>();

        plansRef.get().addOnSuccessListener(snapshot -> {

            Calendar day = (Calendar) selectedWeek.clone();

            for (int i = 0; i < 7; i++) {

                DataSnapshot dateSnapshot =
                        snapshot.child(dateKey(day));

                for (DataSnapshot meal : dateSnapshot.getChildren()) {

                    String recipeId =
                            meal.child("recipeID").getValue(String.class);

                    Recipe recipe = findRecipe(recipeId);

                    if (recipe != null) {
                        weeklyRecipes.add(recipe);
                    }
                }

                day.add(Calendar.DAY_OF_MONTH, 1);
            }

            if (weeklyRecipes.isEmpty()) {
                Toast.makeText(requireContext(),
                        "No meals planned for this week.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            RecipeGroceryHelper.addRecipesToGroceries(
                    requireContext(),
                    userId,
                    weeklyRecipes
            );

        }).addOnFailureListener(e ->
                Toast.makeText(requireContext(),
                        "Could not load weekly plan: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
    }

    private Recipe findRecipe(String id) {

        if (id == null) return null;

        for (Recipe recipe : recipes) {
            if (id.equals(recipe.getRecipeID())) {
                return recipe;
            }
        }

        return null;
    }

    private TextView getMealTextView(String type) {

        switch (type) {
            case "breakfast":
                return breakfastMeal;
            case "lunch":
                return lunchMeal;
            case "dinner":
                return dinnerMeal;
            default:
                return null;
        }
    }

    private String dateKey(Calendar calendar) {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }
}
