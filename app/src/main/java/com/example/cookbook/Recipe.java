package com.example.cookbook;

import java.util.ArrayList;
import java.util.List;

public class Recipe {

    private String recipeID;
    private String userID;
    private String name;
    private String description;
    private String prepTime;
    private String difficulty;
    private String instructions;
    private List<String> ingredients;
    private String image;

    // Required empty constructor for Firebase.
    public Recipe() {
        ingredients = new ArrayList<>();
    }

    // Creates a recipe with all its information.
    public Recipe(
            String recipeID,
            String userID,
            String name,
            String description,
            String prepTime,
            String difficulty,
            List<String> ingredients,
            String instructions
    ) {
        this.recipeID = recipeID;
        this.userID = userID;
        this.name = name;
        this.description = description;
        this.prepTime = prepTime;
        this.difficulty = difficulty;
        this.ingredients = ingredients == null
                ? new ArrayList<>()
                : ingredients;
        this.instructions = instructions;
    }

    // Returns the recipe ID.
    public String getRecipeID() {
        return recipeID;
    }

    // Updates the recipe ID.
    public void setRecipeID(String recipeID) {
        this.recipeID = recipeID;
    }

    // Returns the owner's user ID.
    public String getUserID() {
        return userID;
    }

    // Updates the owner's user ID.
    public void setUserID(String userID) {
        this.userID = userID;
    }

    // Returns the recipe name.
    public String getName() {
        return name;
    }

    // Updates the recipe name.
    public void setName(String name) {
        this.name = name;
    }

    // Returns the recipe description.
    public String getDescription() {
        return description;
    }

    // Updates the recipe description.
    public void setDescription(String description) {
        this.description = description;
    }

    // Returns the preparation time.
    public String getPrepTime() {
        return prepTime;
    }

    // Updates the preparation time.
    public void setPrepTime(String prepTime) {
        this.prepTime = prepTime;
    }

    // Returns the recipe difficulty.
    public String getDifficulty() {
        return difficulty;
    }

    // Updates the recipe difficulty.
    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    // Returns the cooking instructions.
    public String getInstructions() {
        return instructions;
    }

    // Updates the cooking instructions.
    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    // Returns the recipe ingredients.
    public List<String> getIngredients() {
        return ingredients;
    }

    // Updates the recipe ingredients.
    public void setIngredients(List<String> ingredients) {
        this.ingredients = ingredients;
    }

    // Returns the recipe image.
    public String getImage() {
        return image;
    }

    // Updates the recipe image.
    public void setImage(String image) {
        this.image = image;
    }
}
