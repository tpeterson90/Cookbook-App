package com.example.cookbook.fragments;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.ImageButton;
import android.widget.ScrollView;
import android.widget.Spinner;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cookbook.R;
import com.example.cookbook.Recipe;
import com.example.cookbook.RecipeGroceryHelper;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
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
    private static final String ARG_IMAGE = "recipe_image";

    private Recipe recipe;
    private ActivityResultLauncher<String> imagePicker;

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
        args.putString(ARG_IMAGE, recipe.getImage());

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


//Find by ID for first dialog
        TextView editDescription = view.findViewById(R.id.edit_description);
        TextView recipeTitle = view.findViewById(R.id.detailRecipeName);
        TextView recipeDescription = view.findViewById(R.id.detailRecipeDescription);
        TextView recipeTiming = view.findViewById(R.id.detailPrepTime);
        TextView recipeDifficulty = view.findViewById(R.id.detailDifficulty);
        TextView recipeDiet = view.findViewById(R.id.dietary);
        TextView editIngredients = view.findViewById(R.id.edit_ingredients);
        TextView editInstructions = view.findViewById(R.id.edit_instructions);
        TextView editNotes = view.findViewById(R.id.edit_tips);

//Ingredient List with individual Names, Amounts, and Units
        ArrayList<String> ingredientNames = new ArrayList<>();
        ArrayList<Double> ingredientAmounts = new ArrayList<>();
        ArrayList<String> ingredientUnits = new ArrayList<>();
        ArrayList<String> instructionTitles = new ArrayList<>();
        ArrayList<String> instructionDescriptions = new ArrayList<>();
        LinearLayout ingredientRows = view.findViewById(R.id.ingredientRows);
        LinearLayout instructionRows = view.findViewById(R.id.instructionRows);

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
        recipe.setImage(args.getString(ARG_IMAGE));

        // Load ingredients from the selected recipe
        if (recipe.getIngredients() != null) {
            for (String ingredient : recipe.getIngredients()) {
                ingredientNames.add(ingredient);
                ingredientAmounts.add(0.0);
                ingredientUnits.add("");
            }
        }
        // Load instructions from the selected recipe
        if (recipe.getInstructions() != null
                && !recipe.getInstructions().trim().isEmpty()) {

            String[] steps = recipe.getInstructions().split("\\r?\\n");

            for (int i = 0; i < steps.length; i++) {
                if (!steps[i].trim().isEmpty()) {
                    instructionTitles.add("Step " + (i + 1));
                    instructionDescriptions.add(steps[i].trim());
                }
            }
        }

        TextView title = view.findViewById(R.id.detailRecipeName);
        TextView description = view.findViewById(R.id.detailRecipeDescription);
        TextView prepTime = view.findViewById(R.id.detailPrepTime);
        TextView difficulty = view.findViewById(R.id.detailDifficulty);
        //Opens image picker
        ImageView recipeImage =
                view.findViewById(R.id.detailRecipeImage);
        if (recipe.getImage() != null && !recipe.getImage().isEmpty()) {

            byte[] imageBytes = Base64.decode(
                    recipe.getImage(),
                    Base64.DEFAULT
            );

            Bitmap bitmap = BitmapFactory.decodeByteArray(
                    imageBytes, 0, imageBytes.length
            );

            recipeImage.setImageBitmap(bitmap);
        }

        recipeImage.setOnClickListener(v ->
                imagePicker.launch("image/*")
        );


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


        Button addIngredients =
                view.findViewById(R.id.addIngredientsButton);

        Button addMeal =
                view.findViewById(R.id.addMealButton);

        addIngredients.setOnClickListener(v -> addMissingIngredients());

        addMeal.setOnClickListener(v -> showMealDatePicker());


        // Display ingredients loops through ingredients in list and
        // creates horizontal row with correct spacing
        int rowHeight = (int) (45 * getResources().getDisplayMetrics().density);
        int padding = (int) (8 * getResources().getDisplayMetrics().density);
        int dividerHeight = (int) getResources().getDisplayMetrics().density;
        int dividerMargin = (int) (20 * getResources().getDisplayMetrics().density);
        //Creates ingredients rows on recipe page
        Runnable refreshIngredients = () -> {
            ingredientRows.removeAllViews();

            for (int i = 0; i < ingredientNames.size(); i++) {

                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setPadding(padding, 0, padding, 0);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, rowHeight
                ));

                // Ingredient name
                TextView name = new TextView(requireContext());
                name.setText(ingredientNames.get(i));
                name.setTextSize(15);
                name.setTextColor(getResources().getColor(R.color.black));
                name.setLayoutParams(new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1
                ));

                // Ingredient amount and unit
                TextView amount = new TextView(requireContext());
                //Displays whole numbers without unnecessary decimals
                amount.setText(
                        String.format(java.util.Locale.US, "%s %s",
                                ingredientAmounts.get(i) % 1 == 0
                                        ? String.valueOf(ingredientAmounts.get(i).intValue())
                                        : String.valueOf(ingredientAmounts.get(i)),
                                ingredientUnits.get(i))
                );
                amount.setTextSize(15);
                amount.setTextColor(getResources().getColor(R.color.nav_gray));

                row.addView(name);

                if (ingredientAmounts.get(i) > 0
                        || !ingredientUnits.get(i).isEmpty()) {
                    row.addView(amount);
                }

                ingredientRows.addView(row);

                // Divider
                if (i < ingredientNames.size() - 1) {
                    View divider = new View(requireContext());
                    divider.setBackgroundColor(
                            getResources().getColor(R.color.colorSecondary)
                    );

                    LinearLayout.LayoutParams dividerParams =
                            new LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT, dividerHeight
                            );

                    dividerParams.setMargins(dividerMargin, 0, dividerMargin, 0);

                    ingredientRows.addView(divider, dividerParams);
                }
            }
        };
        refreshIngredients.run();


        //Opens dialog popup for user to edit title, description, timing, difficulty, and diet
        editDescription.setOnClickListener(v -> {
            LinearLayout layout = new LinearLayout(requireContext());
            layout.setOrientation(LinearLayout.VERTICAL);

            int padding1 = (int) (54 * getResources().getDisplayMetrics().density);
            layout.setPadding(padding1, padding1, padding1, padding1);

            //Recipe Title
            EditText titleInput = new EditText(requireContext());
            titleInput.setText(recipeTitle.getText().toString());

            //Recipe Description
            EditText descriptionInput = new EditText(requireContext());
            descriptionInput.setHint("Recipe Description");
            descriptionInput.setText(recipeDescription.getText().toString());

            //Timing Dropdown spinner
            Spinner timing = new Spinner(requireContext());
            String[] timingOptions = {
                    "15 min", "30 min", "45 min", "1 hour", "1 hour 30 min", "2 hours", "2 hour 30 min", "3 hours"
            };
            ArrayAdapter<String> timingAdapter = new ArrayAdapter<>(
                    requireContext(),
                    android.R.layout.simple_spinner_item,
                    timingOptions
            );
            timingAdapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
            );
            timing.setAdapter(timingAdapter);

            //Difficulty Dropdown spinner
            Spinner difficultySpinner = new Spinner(requireContext());
            String[] difficultyOptions = {
                    "Easy", "Medium", "Hard"
            };
            ArrayAdapter<String> difficultyAdapter = new ArrayAdapter<>(
                    requireContext(),
                    android.R.layout.simple_spinner_item,
                    difficultyOptions
            );
            difficultyAdapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
            );
            difficultySpinner.setAdapter(difficultyAdapter);

            //Difficulty Dropdown spinner
            Spinner diet = new Spinner(requireContext());
            String[] dietOptions = {
                    "Vegan", "Vegetarian", "Italian", "Mediterranean", "Mexican", "Greek"
            };
            ArrayAdapter<String> dietAdapter = new ArrayAdapter<>(
                    requireContext(),
                    android.R.layout.simple_spinner_item,
                    dietOptions
            );
            dietAdapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
            );
            diet.setAdapter(dietAdapter);

            // Add fields to dialog
            layout.addView(titleInput);
            layout.addView(descriptionInput);
            layout.addView(timing);
            layout.addView(difficultySpinner);
            layout.addView(diet);

            //Creates dialog(popup) with save or cancel options
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Edit Header")
                    .setView(layout)
                    .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                    //Updates profile information when user saves changes
                    .setPositiveButton("Save", (dialog, which) -> {


                        recipeTitle.setText(titleInput.getText().toString().trim());
                        recipeDescription.setText(descriptionInput.getText().toString().trim());

                        // Update timing, difficulty, and dietary preference
                        recipeTiming.setText(timing.getSelectedItem().toString());
                        recipeDifficulty.setText(difficultySpinner.getSelectedItem().toString());
                        recipeDiet.setText(diet.getSelectedItem().toString());
                    })
                    .show();
        });

        //Opens dialog popup for user to edit ingredients
        editIngredients.setOnClickListener(v -> {
            LinearLayout layout = new LinearLayout(requireContext());
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(padding, padding, padding, padding);
            //Makes dialog scrollable
            ScrollView scrollView = new ScrollView(requireContext());
            scrollView.addView(layout);

            ArrayList<EditText> nameInputs = new ArrayList<>();
            ArrayList<EditText> amountInputs = new ArrayList<>();
            ArrayList<EditText> unitInputs = new ArrayList<>();

            //Creates three editable fields for ingredient name, amount, and unit
            for (int i = 0; i < ingredientNames.size(); i++) {
                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                //Set text values
                EditText name = new EditText(requireContext());
                EditText amount = new EditText(requireContext());
                EditText unit = new EditText(requireContext());

                //Delete Button
                ImageButton delete = new ImageButton(requireContext());
                delete.setImageResource(R.drawable.ic_delete);
                delete.setBackgroundColor(android.graphics.Color.TRANSPARENT);

                nameInputs.add(name);
                amountInputs.add(amount);
                unitInputs.add(unit);

                name.setText(ingredientNames.get(i));
                amount.setText(String.valueOf(ingredientAmounts.get(i)));
                unit.setText(ingredientUnits.get(i));

                // Add fields to the horizontal row
                row.addView(name, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f));

                row.addView(amount, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                row.addView(unit, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                row.addView(delete);
                delete.setOnClickListener(deleteView -> {
                    int index = nameInputs.indexOf(name);

                    nameInputs.remove(index);
                    amountInputs.remove(index);
                    unitInputs.remove(index);

                    layout.removeView(row);
                });
                // Add completed row to the horizontal layout
                layout.addView(row);
            }

            // Button to add another ingredient
            Button addIngredient = new Button(requireContext());
            addIngredient.setText("+ Add Ingredient");

            addIngredient.setOnClickListener(addView -> {

                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);

                EditText name = new EditText(requireContext());
                name.setHint("Ingredient");

                EditText amount = new EditText(requireContext());
                amount.setHint("Amount");

                EditText unit = new EditText(requireContext());
                unit.setHint("Unit");

                ImageButton delete = new ImageButton(requireContext());
                delete.setImageResource(R.drawable.ic_delete);
                delete.setBackgroundColor(android.graphics.Color.TRANSPARENT);

                nameInputs.add(name);
                amountInputs.add(amount);
                unitInputs.add(unit);

                row.addView(name, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 2f));

                row.addView(amount, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                row.addView(unit, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                row.addView(delete);

                delete.setOnClickListener(deleteView -> {
                    int index = nameInputs.indexOf(name);

                    nameInputs.remove(index);
                    amountInputs.remove(index);
                    unitInputs.remove(index);

                    layout.removeView(row);
                });

                layout.addView(row, layout.indexOfChild(addIngredient));
            });

            layout.addView(addIngredient);

            //Creates dialog(popup) with save or cancel options
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Edit Ingredients")
                    .setView(scrollView)
                    .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                    //Updates ingredients information when user saves changes

                    .setPositiveButton("Save", (dialog, which) -> {

                        ingredientNames.clear();
                        ingredientAmounts.clear();
                        ingredientUnits.clear();

                        ArrayList<String> savedIngredients = new ArrayList<>();

                        for (int i = 0; i < nameInputs.size(); i++) {

                            String name = nameInputs.get(i).getText().toString().trim();
                            String amountText = amountInputs.get(i).getText().toString().trim();
                            String unit = unitInputs.get(i).getText().toString().trim();

                            double amount = 0.0;

                            if (!amountText.isEmpty()) {
                                try {
                                    amount = Double.parseDouble(amountText);
                                } catch (NumberFormatException e) {
                                    Toast.makeText(requireContext(),
                                            "Please enter a valid ingredient amount.",
                                            Toast.LENGTH_SHORT).show();
                                    return;
                                }
                            }

                            ingredientNames.add(name);
                            ingredientAmounts.add(amount);
                            ingredientUnits.add(unit);

                            // Build the ingredient string for Firebase
                            String ingredientText = name;

                            if (amount > 0) {
                                String formattedAmount = amount % 1 == 0
                                        ? String.valueOf((int) amount)
                                        : String.valueOf(amount);

                                ingredientText = formattedAmount + " " + unit
                                        + " of " + name;
                            }

                            savedIngredients.add(ingredientText);
                        }

                        // Save updated ingredients to Firebase
                        FirebaseDatabase.getInstance()
                                .getReference("CookbookRecipes")
                                .child(recipe.getRecipeID())
                                .child("ingredients")
                                .setValue(savedIngredients)
                                .addOnSuccessListener(unused -> {
                                    refreshIngredients.run();
                                    Toast.makeText(requireContext(),
                                            "Ingredients saved!",
                                            Toast.LENGTH_SHORT).show();
                                })
                                .addOnFailureListener(error -> {
                                    Toast.makeText(requireContext(),
                                            "Could not save ingredients: "
                                                    + error.getMessage(),
                                            Toast.LENGTH_LONG).show();
                                });
                    })


                    .show();
        });

        // Displays instructions on recipe page
        Runnable refreshInstructions = () -> {
            instructionRows.removeAllViews();

            for (int i = 0; i < instructionTitles.size(); i++) {

                // Main horizontal row
                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(android.view.Gravity.TOP);
                row.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                ));

                // Step number
                TextView number = new TextView(requireContext());
                number.setText(String.valueOf(i + 1));
                number.setGravity(android.view.Gravity.CENTER);
                number.setTextColor(getResources().getColor(R.color.primary_green));
                number.setBackgroundResource(R.drawable.step_circle);
                number.setLayoutParams(new LinearLayout.LayoutParams(
                        (int) (32 * getResources().getDisplayMetrics().density),
                        (int) (32 * getResources().getDisplayMetrics().density)
                ));

                // Vertical layout for title and description
                LinearLayout content = new LinearLayout(requireContext());
                content.setOrientation(LinearLayout.VERTICAL);

                LinearLayout.LayoutParams contentParams =
                        new LinearLayout.LayoutParams(
                                0,
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                1f
                        );
                contentParams.setMargins(padding + (int) (4 * getResources().getDisplayMetrics().density), 0, 0, 0);
                content.setLayoutParams(contentParams);

                // Instruction title
                TextView stepTitle = new TextView(requireContext());
                stepTitle.setText(instructionTitles.get(i));
                stepTitle.setTextSize(16);
                stepTitle.setTextColor(getResources().getColor(R.color.black));
                stepTitle.setTypeface(null, android.graphics.Typeface.BOLD);
                // Instruction Description
                TextView stepDescription = new TextView(requireContext());
                stepDescription.setText(instructionDescriptions.get(i));
                stepDescription.setTextSize(14);
                stepDescription.setTextColor(getResources().getColor(R.color.black));

                // Add title and description to vertical layout
                content.addView(stepTitle);
                content.addView(stepDescription);

                // Add number and content to horizontal row
                row.addView(number);
                row.addView(content);

                // Add completed row to instruction container
                LinearLayout.LayoutParams rowParams =
                        new LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                        );
                rowParams.bottomMargin = (int) (18 * getResources().getDisplayMetrics().density);

                instructionRows.addView(row, rowParams);
            }
        };
        refreshInstructions.run();

        //Opens dialog popup for user to edit instruction title and description
        editInstructions.setOnClickListener(v -> {
            LinearLayout layout = new LinearLayout(requireContext());
            layout.setOrientation(LinearLayout.VERTICAL);
            ScrollView scrollView = new ScrollView(requireContext());
            scrollView.addView(layout);

            int padding1 = (int) (54 * getResources().getDisplayMetrics().density);
            layout.setPadding(padding1, padding1, padding1, padding1);

            //Set text values
            ArrayList<EditText> titleInputs = new ArrayList<>();
            ArrayList<EditText> descriptionInputs = new ArrayList<>();


            //Creates three editable fields for instruction title and descriptions

            for (int i = 0; i < instructionTitles.size(); i++) {

                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.VERTICAL);

                EditText instructTitle = new EditText(requireContext());
                EditText instructDescription = new EditText(requireContext());

                instructTitle.setText(instructionTitles.get(i));
                instructDescription.setText(instructionDescriptions.get(i));

                titleInputs.add(instructTitle);
                descriptionInputs.add(instructDescription);

                // Add fields to the row
                row.addView(instructTitle);
                row.addView(instructDescription);

                // Delete Button
                ImageButton delete = new ImageButton(requireContext());
                delete.setImageResource(R.drawable.ic_delete);
                delete.setBackgroundColor(android.graphics.Color.TRANSPARENT);

                row.addView(delete);

                delete.setOnClickListener(deleteView -> {
                    int index = titleInputs.indexOf(instructTitle);

                    titleInputs.remove(index);
                    descriptionInputs.remove(index);

                    layout.removeView(row);
                });

                layout.addView(row);
            }
            //Button to add additional instructions
            Button addStep = new Button(requireContext());
            addStep.setText("+ Add Step");

            addStep.setOnClickListener(addView -> {

                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.VERTICAL);

                EditText instructTitle = new EditText(requireContext());
                instructTitle.setHint("Step Title");

                EditText instructDescription = new EditText(requireContext());
                instructDescription.setHint("Step Description");

                ImageButton delete = new ImageButton(requireContext());
                delete.setImageResource(R.drawable.ic_delete);
                delete.setBackgroundColor(android.graphics.Color.TRANSPARENT);

                titleInputs.add(instructTitle);
                descriptionInputs.add(instructDescription);

                row.addView(instructTitle);
                row.addView(instructDescription);
                row.addView(delete);

                delete.setOnClickListener(deleteView -> {
                    int index = titleInputs.indexOf(instructTitle);

                    titleInputs.remove(index);
                    descriptionInputs.remove(index);

                    layout.removeView(row);
                });

                layout.addView(row, layout.indexOfChild(addStep));
            });

            layout.addView(addStep);

            //Creates dialog(popup) with title, save, and cancel options for instructions
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Edit Instructions")
                    .setView(scrollView)
                    .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                    //Updates profile information when user saves changes
                    .setPositiveButton("Save", (dialog, which) -> {

                        instructionTitles.clear();
                        instructionDescriptions.clear();

                        for (int i = 0; i < titleInputs.size(); i++) {
                            instructionTitles.add(titleInputs.get(i).getText().toString());

                            instructionDescriptions.add(
                                    descriptionInputs.get(i).getText().toString()
                            );
                        }
                        refreshInstructions.run();
                    })
                    .show();
        });

        //Opens dialog popup for user to edit notes or tips
        editNotes.setOnClickListener(v -> {
            LinearLayout layout = new LinearLayout(requireContext());
            layout.setOrientation(LinearLayout.VERTICAL);

            int padding1 = (int) (54 * getResources().getDisplayMetrics().density);
            layout.setPadding(padding1, padding1, padding1, padding1);

            //Recipe Description
            EditText tips = new EditText(requireContext());
            tips.setHint("Recipe Notes, Tips, or Tricks");
            tips.setText(tips.getText().toString());

            // Add fields to dialog
            layout.addView(tips);

            //Creates dialog(popup) with title, save, and cancel options for instructions
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Edit Notes")
                    .setView(layout)
                    .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                    //Updates profile information when user saves changes
                    .setPositiveButton("Save", (dialog, which) -> {

                        editNotes.setText(tips.getText().toString().trim());
                    })
                    .show();
        });

        return view;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState){
        super.onCreate(savedInstanceState);
        imagePicker = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null){
                        saveRecipeImage(uri);
                    }
                }
        );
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

    // Converts the selected photo to Base64 and saves it.
    private void saveRecipeImage(Uri uri) {

        try {
            Bitmap bitmap = BitmapFactory.decodeStream(
                    requireContext().getContentResolver()
                            .openInputStream(uri)
            );

            if (bitmap == null) {
                showToast("Could not load image.");
                return;
            }

            // Resize large images to save database space.
            int maxSize = 1024;

            float scale = Math.min(
                    (float) maxSize / bitmap.getWidth(),
                    (float) maxSize / bitmap.getHeight()
            );

            if (scale < 1) {
                bitmap = Bitmap.createScaledBitmap(
                        bitmap,
                        Math.round(bitmap.getWidth() * scale),
                        Math.round(bitmap.getHeight() * scale),
                        true
                );
            }

            // Compress image.
            ByteArrayOutputStream output = new ByteArrayOutputStream();

            bitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    70,
                    output
            );

            // Convert image to Base64.
            String imageString = Base64.encodeToString(
                    output.toByteArray(),
                    Base64.DEFAULT
            );

            final Bitmap selectedBitmap = bitmap;
            // Save image to the existing recipe in Firebase.
            FirebaseDatabase.getInstance()
                    .getReference("CookbookRecipes")
                    .child(recipe.getRecipeID())
                    .child("image")
                    .setValue(imageString)
                    .addOnSuccessListener(unused -> {

                        recipe.setImage(imageString);

                        ImageView imageView =
                                requireView().findViewById(R.id.detailRecipeImage);

                        imageView.setImageBitmap(selectedBitmap);

                        showToast("Recipe photo updated!");

                    })
                    .addOnFailureListener(error ->
                            showToast("Could not save photo: "
                                    + error.getMessage())
                    );

        } catch (IOException e) {
            showToast("Could not read selected image.");
        }
    }
}
