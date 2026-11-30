package com.example.cookbook.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import java.util.ArrayList;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cookbook.R;

public class RecipeDetailFragment extends Fragment {
    public RecipeDetailFragment(){

    }
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, //Creates screen and loads XML layout
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState){
        View view = inflater.inflate(R.layout.fragment_recipe_detail, container, false);

        //Find by ID for first dialog
        TextView editDescription = view.findViewById(R.id.edit_description);
        TextView recipeTitle = view.findViewById(R.id.recipeTitle);
        TextView recipeDescription = view.findViewById(R.id.recipeDescription);
        TextView recipeTiming = view.findViewById(R.id.recipeTime);
        TextView recipeDifficulty = view.findViewById(R.id.recipeDif);
        TextView recipeDiet = view.findViewById(R.id.dietary);
        TextView editIngredients = view.findViewById(R.id.edit_ingredients);

//Ingredient List with individual Names, Amounts, and Units
        ArrayList<String> ingredientNames = new ArrayList<>();
        ArrayList<Double> ingredientAmounts = new ArrayList<>();
        ArrayList<String> ingredientUnits = new ArrayList<>();
        LinearLayout ingredientRows = view.findViewById(R.id.ingredientRows);

        //Place Holder information
        ingredientNames.add("Orzo");
        ingredientAmounts.add(160.0);
        ingredientUnits.add("g");
        ingredientNames.add("Zucchini");
        ingredientAmounts.add(1.0);
        ingredientUnits.add("medium");
        ingredientNames.add("Fresh basil");
        ingredientAmounts.add(1.0);
        ingredientUnits.add("handful");
        ingredientNames.add("Frozen Peas");
        ingredientAmounts.add(100.0);
        ingredientUnits.add("g");
        ingredientNames.add("Parmesan");
        ingredientAmounts.add(30.0);
        ingredientUnits.add("g");
        ingredientNames.add("Olive Oil");
        ingredientAmounts.add(2.0);
        ingredientUnits.add("tbsp");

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
                row.addView(amount);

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
            EditText title = new EditText(requireContext());
            title.setText(recipeTitle.getText().toString());

            //Recipe Description
            //TO DO Replace hints with titles for each section
            EditText description = new EditText(requireContext());
            description.setHint("Recipe Description");
            description.setText(recipeDescription.getText().toString());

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
            Spinner difficulty = new Spinner(requireContext());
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
            difficulty.setAdapter(difficultyAdapter);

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
            layout.addView(title);
            layout.addView(description);
            layout.addView(timing);
            layout.addView(difficulty);
            layout.addView(diet);

            //Creates dialog(popup) with save or cancel options
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Edit Header")
                    .setView(layout)
                    .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                    //Updates profile information when user saves changes
                    .setPositiveButton("Save", (dialog, which) -> {


                        recipeTitle.setText(title.getText().toString().trim());
                        recipeDescription.setText(description.getText().toString().trim());

                        // Update timing, difficulty, and dietary preference
                        recipeTiming.setText(timing.getSelectedItem().toString());
                        recipeDifficulty.setText(difficulty.getSelectedItem().toString());
                        recipeDiet.setText(diet.getSelectedItem().toString());
                    })
                    .show();
        });

        //Opens dialog popup for user to edit ingredients
        editIngredients.setOnClickListener( v ->{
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
            for (int i = 0; i < ingredientNames.size(); i++){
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



            //Creates dialog(popup) with save or cancel options
            new androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("Edit Ingredients")
                    .setView(scrollView)
                    .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                    //Updates profile information when user saves changes
                    .setPositiveButton("Save", (dialog, which) -> {
                        //Clear original ingredients list
                        ingredientNames.clear();
                        ingredientAmounts.clear();
                        ingredientUnits.clear();

                        //Loop through inputs and updates original ingredients list
                        for (int i = 0; i < nameInputs.size(); i++) {
                            ingredientNames.add(nameInputs.get(i).getText().toString());
                            ingredientAmounts.add(i, Double.parseDouble(amountInputs.get(i).getText().toString()));
                            ingredientUnits.add(i, unitInputs.get(i).getText().toString());
                        }
                        refreshIngredients.run();

                    })
                    .show();
        });

        return view;
    }

}
