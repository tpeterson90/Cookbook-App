package com.example.cookbook.fragments;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.InputType;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.cookbook.R;
import com.example.cookbook.SignIn;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/**
 * Displays the user's profile, account information,
 * profile settings, and sign-out option.
 */
public class ProfileFragment extends Fragment {

    private TextView textName;
    private TextView textEmail;
    private TextView textInitials;

    private ImageView imageProfile;

    private FirebaseAuth firebaseAuth;
    private FirebaseFirestore database;

    private String currentFirstName = "";
    private String currentLastName = "";

    public ProfileFragment() {
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_profile,
                container,
                false
        );

        firebaseAuth =
                FirebaseAuth.getInstance();

        database =
                FirebaseFirestore.getInstance();

        textName =
                view.findViewById(
                        R.id.textProfileName
                );

        textEmail =
                view.findViewById(
                        R.id.textProfileEmail
                );

        textInitials =
                view.findViewById(
                        R.id.textAddImage
                );

        imageProfile =
                view.findViewById(
                        R.id.imageProfile
                );

        TextView editButton =
                view.findViewById(
                        R.id.edit_button
                );
        ImageView helpFeedback =
                view.findViewById(R.id.openFeedback);

        Button peopleButton =
                view.findViewById(
                        R.id.people_menu
                );

        Button dietButton =
                view.findViewById(
                        R.id.dietary_menu
                );

        Button metricButton =
                view.findViewById(
                        R.id.metric_menu
                );

        MaterialButton signOutButton =
                view.findViewById(
                        R.id.buttonSignOut
                );

        editButton.setOnClickListener(
                clickedView -> openEditProfileDialog()
        );

        helpFeedback.setOnClickListener(v -> {
            new AlertDialog.Builder(requireContext())
                    .setTitle("Help & Feedback")
                    .setMessage("Have questions or need assistance?\n\n" +
                            "Call: 1-800-HELP-ME\n\n" +
                            "Have feedback or suggestions?\n\n" +
                            "Email: yourKitchen@gmail.com")
                    .setPositiveButton("Close", (dialog, which) -> dialog.dismiss())
                    .show();
        });

        peopleButton.setOnClickListener(
                clickedView -> showPeopleMenu(
                        peopleButton
                )
        );

        dietButton.setOnClickListener(
                clickedView -> showDietMenu(
                        dietButton
                )
        );

        metricButton.setOnClickListener(
                clickedView -> showMetricMenu(
                        metricButton
                )
        );

        signOutButton.setOnClickListener(
                clickedView -> signOut()
        );

        loadProfile();

        return view;
    }

    /**
     * Loads the signed-in user's information from Firestore.
     */
    private void loadProfile() {

        FirebaseUser user =
                firebaseAuth.getCurrentUser();

        if (user == null) {
            return;
        }

        database
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    String firstName =
                            document.getString(
                                    "firstName"
                            );

                    String lastName =
                            document.getString(
                                    "lastName"
                            );

                    String email =
                            document.getString(
                                    "email"
                            );

                    String profileImage =
                            document.getString(
                                    "profileImage"
                            );

                    currentFirstName =
                            firstName == null
                                    ? ""
                                    : firstName;

                    currentLastName =
                            lastName == null
                                    ? ""
                                    : lastName;

                    String fullName =
                            (currentFirstName
                                    + " "
                                    + currentLastName)
                                    .trim();

                    textName.setText(
                            fullName.isEmpty()
                                    ? "CookBook User"
                                    : fullName
                    );

                    if (email == null
                            || email.isEmpty()) {

                        textEmail.setText(
                                user.getEmail()
                        );

                    } else {

                        textEmail.setText(
                                email
                        );
                    }

                    updateInitials(
                            currentFirstName,
                            currentLastName
                    );

                    if (profileImage != null
                            && !profileImage.isEmpty()) {

                        try {

                            byte[] bytes =
                                    Base64.decode(
                                            profileImage,
                                            Base64.DEFAULT
                                    );

                            Bitmap bitmap =
                                    BitmapFactory.decodeByteArray(
                                            bytes,
                                            0,
                                            bytes.length
                                    );

                            if (bitmap != null) {

                                imageProfile.setImageBitmap(
                                        bitmap
                                );

                                textInitials.setVisibility(
                                        View.GONE
                                );
                            }

                        } catch (Exception ignored) {

                            textInitials.setVisibility(
                                    View.VISIBLE
                            );
                        }
                    }
                })
                .addOnFailureListener(error ->

                        Toast.makeText(
                                requireContext(),
                                "Unable to load profile.",
                                Toast.LENGTH_SHORT
                        ).show()
                );
    }

    /**
     * Opens Tasha's profile-editing dialog and saves
     * the updated profile information to Firestore.
     */
    private void openEditProfileDialog() {

        FirebaseUser user =
                firebaseAuth.getCurrentUser();

        if (user == null) {
            return;
        }

        LinearLayout layout =
                new LinearLayout(
                        requireContext()
                );

        layout.setOrientation(
                LinearLayout.VERTICAL
        );

        int padding =
                (int) (
                        24
                                * getResources()
                                .getDisplayMetrics()
                                .density
                );

        layout.setPadding(
                padding,
                padding,
                padding,
                0
        );

        EditText firstName =
                new EditText(
                        requireContext()
                );

        firstName.setHint(
                "First Name"
        );

        firstName.setText(
                currentFirstName
        );

        EditText lastName =
                new EditText(
                        requireContext()
                );

        lastName.setHint(
                "Last Name"
        );

        lastName.setText(
                currentLastName
        );

        EditText email =
                new EditText(
                        requireContext()
                );

        email.setHint(
                "Email"
        );

        email.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        );

        email.setText(
                textEmail
                        .getText()
                        .toString()
        );

        layout.addView(
                firstName
        );

        layout.addView(
                lastName
        );

        layout.addView(
                email
        );

        new AlertDialog.Builder(
                requireContext()
        )
                .setTitle(
                        "Edit Profile"
                )
                .setView(
                        layout
                )
                .setNegativeButton(
                        "Cancel",
                        (dialog, which) ->
                                dialog.dismiss()
                )
                .setPositiveButton(
                        "Save",
                        (dialog, which) -> {

                            String first =
                                    firstName
                                            .getText()
                                            .toString()
                                            .trim();

                            String last =
                                    lastName
                                            .getText()
                                            .toString()
                                            .trim();

                            String emailAddress =
                                    email
                                            .getText()
                                            .toString()
                                            .trim();

                            saveProfileChanges(
                                    user.getUid(),
                                    first,
                                    last,
                                    emailAddress
                            );
                        }
                )
                .show();
    }

    /**
     * Saves edited profile information to Firestore.
     */
    private void saveProfileChanges(
            String userId,
            String firstName,
            String lastName,
            String email) {

        Map<String, Object> updates =
                new HashMap<>();

        updates.put(
                "firstName",
                firstName
        );

        updates.put(
                "lastName",
                lastName
        );

        updates.put(
                "email",
                email
        );

        database
                .collection("users")
                .document(userId)
                .update(updates)
                .addOnSuccessListener(unused -> {

                    currentFirstName =
                            firstName;

                    currentLastName =
                            lastName;

                    String fullName =
                            (firstName
                                    + " "
                                    + lastName)
                                    .trim();

                    textName.setText(
                            fullName.isEmpty()
                                    ? "CookBook User"
                                    : fullName
                    );

                    textEmail.setText(
                            email
                    );

                    updateInitials(
                            firstName,
                            lastName
                    );

                    Toast.makeText(
                            requireContext(),
                            "Profile updated.",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .addOnFailureListener(error ->

                        Toast.makeText(
                                requireContext(),
                                "Unable to update profile.",
                                Toast.LENGTH_SHORT
                        ).show()
                );
    }

    /**
     * Creates profile initials from first and last name.
     */
    private void updateInitials(
            String firstName,
            String lastName) {

        String initials = "";

        if (firstName != null
                && !firstName.isEmpty()) {

            initials +=
                    firstName
                            .substring(0, 1)
                            .toUpperCase();
        }

        if (lastName != null
                && !lastName.isEmpty()) {

            initials +=
                    lastName
                            .substring(0, 1)
                            .toUpperCase();
        }

        if (initials.isEmpty()) {
            initials = "CB";
        }

        textInitials.setText(
                initials
        );
    }

    /**
     * Opens the cooking-for dropdown.
     */
    private void showPeopleMenu(
            Button peopleButton) {

        PopupMenu popup =
                new PopupMenu(
                        requireContext(),
                        peopleButton
                );

        popup.getMenuInflater()
                .inflate(
                        R.menu.menu_people,
                        popup.getMenu()
                );

        popup.setOnMenuItemClickListener(
                item -> {

                    peopleButton.setText(
                            item.getTitle()
                    );

                    return true;
                }
        );

        popup.show();
    }

    /**
     * Opens the dietary preferences dropdown.
     */
    private void showDietMenu(
            Button dietButton) {

        PopupMenu popup =
                new PopupMenu(
                        requireContext(),
                        dietButton
                );

        popup.getMenuInflater()
                .inflate(
                        R.menu.menu_dietary,
                        popup.getMenu()
                );

        popup.setOnMenuItemClickListener(
                item -> {

                    dietButton.setText(
                            item.getTitle()
                    );

                    return true;
                }
        );

        popup.show();
    }

    /**
     * Opens the measurement-unit dropdown.
     */
    private void showMetricMenu(
            Button metricButton) {

        PopupMenu popup =
                new PopupMenu(
                        requireContext(),
                        metricButton
                );

        popup.getMenuInflater()
                .inflate(
                        R.menu.menu_metric,
                        popup.getMenu()
                );

        popup.setOnMenuItemClickListener(
                item -> {

                    metricButton.setText(
                            item.getTitle()
                    );

                    return true;
                }
        );

        popup.show();
    }

    /**
     * Signs the current user out and returns to Sign In.
     */
    private void signOut() {

        firebaseAuth.signOut();

        Intent intent =
                new Intent(
                        requireContext(),
                        SignIn.class
                );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(
                intent
        );

        requireActivity()
                .finish();
    }

}