package com.example.cookbook;

import android.content.Context;
import android.widget.Toast;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RecipeGroceryHelper {

    private static class Ingredient {
        String name;
        double amount;
        String unit;
        String dimension;

        Ingredient(String name, double amount, String unit, String dimension) {
            this.name = name;
            this.amount = amount;
            this.unit = unit;
            this.dimension = dimension;
        }
    }

    private static class Total {
        Ingredient ingredient;
        double amount;

        Total(Ingredient ingredient) {
            this.ingredient = ingredient;
            this.amount = ingredient.amount;
        }
    }

    // Adds shortages for one or more recipes to the signed-in user's grocery list
    public static void addRecipesToGroceries(
            Context context,
            String userId,
            List<Recipe> recipes) {

        if (recipes == null || recipes.isEmpty()) {
            Toast.makeText(context, "No recipes selected.", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseDatabase.getInstance()
                .getReference("PantryItems")
                .orderByChild("userID")
                .equalTo(userId)
                .get()
                .addOnSuccessListener(snapshot -> {

                    Map<String, Double> pantry = new HashMap<>();
                    Map<String, String> pantryDimensions = new HashMap<>();

                    for (DataSnapshot child : snapshot.getChildren()) {
                        PantryItem item = child.getValue(PantryItem.class);

                        if (item == null || item.getIngredientName() == null) continue;

                        String key = normalize(item.getIngredientName());
                        String dimension = dimension(item.getUnit());

                        pantry.put(key, pantry.getOrDefault(key, 0.0)
                                + toBase(item.getQuantity(), item.getUnit()));

                        pantryDimensions.put(key, dimension);
                    }

                    Map<String, Total> required = new HashMap<>();

                    for (Recipe recipe : recipes) {
                        if (recipe.getIngredients() == null) continue;

                        for (String line : recipe.getIngredients()) {
                            Ingredient ingredient = parse(line);

                            if (ingredient == null) continue;

                            String key = normalize(ingredient.name);

                            if (required.containsKey(key)) {
                                Total total = required.get(key);

                                if (total.ingredient.dimension.equals(ingredient.dimension)
                                        && !ingredient.dimension.equals("unknown")) {
                                    total.amount += toBase(
                                            ingredient.amount,
                                            ingredient.unit
                                    );
                                } else {
                                    total.amount += ingredient.amount;
                                }
                            } else {
                                Total total = new Total(ingredient);
                                total.amount = toBase(ingredient.amount, ingredient.unit);
                                required.put(key, total);
                            }
                        }
                    }

                    List<String> shortages = new ArrayList<>();

                    for (Map.Entry<String, Total> entry : required.entrySet()) {
                        String key = entry.getKey();
                        Total total = entry.getValue();

                        double needed = total.amount;
                        double available = pantry.getOrDefault(key, 0.0);

                        String pantryDimension = pantryDimensions.get(key);

                        if (pantryDimension != null
                                && !pantryDimension.equals(total.ingredient.dimension)) {
                            available = 0;
                        }

                        double shortage = Math.max(0, needed - available);

                        if (shortage > 0) {
                            Ingredient ingredient = total.ingredient;

                            if (ingredient.dimension.equals("unknown")) {
                                shortages.add(ingredient.name);
                            } else {
                                shortages.add(
                                        formatAmount(shortage, ingredient)
                                );
                            }
                        }
                    }

                    addToFirestore(context, userId, shortages);
                })
                .addOnFailureListener(error ->
                        Toast.makeText(context,
                                "Pantry check failed: " + error.getMessage(),
                                Toast.LENGTH_LONG).show()
                );
    }

    // Parses common recipe ingredient formats
    private static Ingredient parse(String line) {

        if (line == null) return null;

        Pattern pattern = Pattern.compile(
                "^\\s*(\\d+(?:\\.\\d+)?|\\d+/\\d+)\\s*"
                        + "(g|kg|mg|ml|l|cups?|tbsp|tsp|oz|lbs?|pieces?|cans?|bottles?)?\\s+(.+)$",
                Pattern.CASE_INSENSITIVE
        );

        Matcher matcher = pattern.matcher(line);

        if (!matcher.matches()) {
            return new Ingredient(line.trim(), 1, "", "unknown");
        }

        double amount;

        try {
            String number = matcher.group(1);

            if (number.contains("/")) {
                String[] parts = number.split("/");
                amount = Double.parseDouble(parts[0])
                        / Double.parseDouble(parts[1]);
            } else {
                amount = Double.parseDouble(number);
            }
        } catch (Exception e) {
            return new Ingredient(line.trim(), 1, "", "unknown");
        }

        String unit = matcher.group(2) == null
                ? ""
                : matcher.group(2).toLowerCase(Locale.ROOT);

        String name = matcher.group(3).trim();

        if (unit.isEmpty()) {
            return new Ingredient(name, amount, "", "unknown");
        }

        return new Ingredient(name, amount, unit, dimension(unit));
    }

    // Identifies compatible measurement dimensions
    private static String dimension(String unit) {

        if (unit == null) return "unknown";

        String u = unit.toLowerCase(Locale.ROOT);

        if (u.contains("gram") || u.equals("g")
                || u.equals("kg") || u.equals("mg")
                || u.equals("kilogram")) return "weight";

        if (u.contains("liter") || u.equals("l")
                || u.equals("ml") || u.contains("milliliter")
                || u.contains("cup") || u.contains("tablespoon")
                || u.contains("teaspoon") || u.equals("tbsp")
                || u.equals("tsp")) return "volume";

        if (u.contains("piece") || u.contains("can")
                || u.contains("bottle")) return "count";

        if (u.equals("oz") || u.contains("ounce")
                || u.equals("lb") || u.contains("pound")) return "weight";

        return "unknown";
    }

    // Converts measurements to grams, milliliters, or pieces
    private static double toBase(double amount, String unit) {

        if (unit == null) return amount;

        String u = unit.toLowerCase(Locale.ROOT);

        switch (u) {
            case "kg":
            case "kilograms (kg)":
                return amount * 1000;

            case "mg":
                return amount / 1000;

            case "g":
            case "grams (g)":
                return amount;

            case "l":
            case "liters (l)":
                return amount * 1000;

            case "ml":
            case "milliliters (ml)":
                return amount;

            case "cup":
            case "cups":
                return amount * 240;

            case "tbsp":
            case "tablespoon":
            case "tablespoons":
                return amount * 15;

            case "tsp":
            case "teaspoon":
            case "teaspoons":
                return amount * 5;

            case "oz":
            case "ounces (oz)":
                return amount * 28.3495;

            case "lb":
            case "lbs":
            case "pounds (lbs)":
                return amount * 453.592;

            default:
                return amount;
        }
    }

    // Formats a shortage using the recipe's original unit
    private static String formatAmount(double baseAmount, Ingredient ingredient) {

        double amount = baseAmount;

        switch (ingredient.unit) {
            case "kg":
                amount /= 1000;
                break;
            case "mg":
                amount *= 1000;
                break;
            case "l":
                amount /= 1000;
                break;
            case "cup":
            case "cups":
                amount /= 240;
                break;
            case "tbsp":
                amount /= 15;
                break;
            case "tsp":
                amount /= 5;
                break;
            case "oz":
                amount /= 28.3495;
                break;
            case "lb":
            case "lbs":
                amount /= 453.592;
                break;
        }

        String number = String.format(Locale.US, "%.2f", amount);
        number = number.replaceAll("\\.?0+$", "");

        return number + " " + ingredient.unit + " " + ingredient.name;
    }

    // Normalizes names for comparisons
    private static String normalize(String value) {
        return value.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ");
    }

    // Adds missing ingredients without duplicating existing grocery entries
    private static void addToFirestore(
            Context context,
            String userId,
            List<String> shortages) {

        if (shortages.isEmpty()) {
            Toast.makeText(context,
                    "Your Pantry already covers these recipes!",
                    Toast.LENGTH_LONG).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        CollectionReference ref = db.collection("users")
                .document(userId)
                .collection("groceries");

        ref.get().addOnSuccessListener(snapshot -> {

            Set<String> existing = new HashSet<>();

            for (DocumentSnapshot document : snapshot.getDocuments()) {
                String name = document.getString("name");

                if (name != null) {
                    existing.add(normalize(name));
                }
            }

            WriteBatch batch = db.batch();
            int added = 0;

            for (String shortage : shortages) {
                if (existing.contains(normalize(shortage))) continue;

                String id = ref.document().getId();

                Map<String, Object> item = new HashMap<>();
                item.put("id", id);
                item.put("name", shortage);
                item.put("checked", false);
                item.put("createdAt", FieldValue.serverTimestamp());

                batch.set(ref.document(id), item);
                added++;
            }

            if (added == 0) {
                Toast.makeText(context,
                        "All shortages are already on your grocery list.",
                        Toast.LENGTH_LONG).show();
                return;
            }

            int finalAdded = added;

            batch.commit()
                    .addOnSuccessListener(unused ->
                            Toast.makeText(context,
                                    finalAdded + " missing ingredients added!",
                                    Toast.LENGTH_LONG).show())
                    .addOnFailureListener(error ->
                            Toast.makeText(context,
                                    "Could not add groceries: " + error.getMessage(),
                                    Toast.LENGTH_LONG).show());
        });
    }
}
