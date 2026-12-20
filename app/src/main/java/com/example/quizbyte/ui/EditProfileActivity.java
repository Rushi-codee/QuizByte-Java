package com.example.quizbyte.ui;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quizbyte.R;
import com.example.quizbyte.data.entity.User;
import com.example.quizbyte.data.repository.AuthRepository;
import com.example.quizbyte.data.repository.ProfileRepository;
import com.example.quizbyte.databinding.ActivityEditProfileBinding;
import com.example.quizbyte.util.AvatarHelper;
import com.example.quizbyte.util.ProfilePhotoHelper;
import com.example.quizbyte.util.SessionManager;
import com.example.quizbyte.util.Validator;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.Objects;

public class EditProfileActivity extends AppCompatActivity {

    private static final String STATE_POPULATED = "state_populated";
    private static final String STATE_PHOTO_PATH = "state_photo_path";
    private static final String STATE_ORIG_PHOTO_PATH = "state_orig_photo_path";

    private ActivityEditProfileBinding binding;
    private ProfileRepository profileRepository;
    private String uid;
    private User loadedUser;
    private boolean populated = false;
    private String currentPhotoPath;
    private String originalPhotoPath;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri == null) {
                    return;
                }
                binding.saveProgress.setVisibility(View.VISIBLE);
                ProfilePhotoHelper.savePhotoFromUri(this, uid, uri,
                        new ProfilePhotoHelper.PhotoCallback() {
                            @Override
                            public void onSuccess(String filePath) {
                                binding.saveProgress.setVisibility(View.GONE);
                                currentPhotoPath = filePath;
                                AvatarHelper.bindAvatar(binding.editAvatar, currentPhotoPath);
                                binding.removePhotoLink.setVisibility(View.VISIBLE);
                            }

                            @Override
                            public void onError(String message) {
                                binding.saveProgress.setVisibility(View.GONE);
                                Toast.makeText(EditProfileActivity.this, message, Toast.LENGTH_SHORT)
                                        .show();
                            }
                        });
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        binding.topAppBar.setNavigationOnClickListener(v ->
                getOnBackPressedDispatcher().onBackPressed());

        uid = new SessionManager(this).getUid();
        profileRepository = new ProfileRepository(this);

        ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                Validator.YEAR_OF_STUDY_OPTIONS);
        binding.yearDropdown.setAdapter(yearAdapter);

        ArrayAdapter<String> countryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                Validator.getCountryNames());
        binding.countryAutocomplete.setAdapter(countryAdapter);

        if (savedInstanceState != null) {
            populated = savedInstanceState.getBoolean(STATE_POPULATED, false);
            currentPhotoPath = savedInstanceState.getString(STATE_PHOTO_PATH);
            originalPhotoPath = savedInstanceState.getString(STATE_ORIG_PHOTO_PATH);
            AvatarHelper.bindAvatar(binding.editAvatar, currentPhotoPath);
            binding.removePhotoLink.setVisibility(
                    currentPhotoPath != null && !currentPhotoPath.isEmpty()
                            ? View.VISIBLE
                            : View.GONE);
        }

        View.OnClickListener pickPhoto = v -> pickPhotoLauncher.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build());
        binding.avatarPencilBadge.setOnClickListener(pickPhoto);
        binding.changePhotoLink.setOnClickListener(pickPhoto);

        binding.removePhotoLink.setOnClickListener(v -> {
            currentPhotoPath = null;
            AvatarHelper.bindAvatar(binding.editAvatar, null);
            binding.removePhotoLink.setVisibility(View.GONE);
        });

        binding.bioEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                int len = s != null ? s.length() : 0;
                binding.bioCounterText.setText(getString(R.string.edit_profile_bio_counter, len));
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        binding.bioCounterText.setText(getString(R.string.edit_profile_bio_counter,
                binding.bioEditText.getText() != null ? binding.bioEditText.getText().length() : 0));

        binding.interestsEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                renderInterestsPreview(s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        new AuthRepository(this).getUserByUid(uid).observe(this, user -> {
            if (user == null) {
                return;
            }
            loadedUser = user;
            if (!populated) {
                populated = true;
                populateFields(user);
            }
        });

        binding.saveButton.setOnClickListener(v -> attemptSave());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (hasUnsavedChanges()) {
                    new MaterialAlertDialogBuilder(EditProfileActivity.this)
                            .setTitle(R.string.edit_profile_discard_title)
                            .setMessage(R.string.edit_profile_discard_message)
                            .setNegativeButton(R.string.edit_profile_discard_negative, null)
                            .setPositiveButton(R.string.edit_profile_discard_positive,
                                    (d, w) -> finish())
                            .show();
                } else {
                    finish();
                }
            }
        });
    }

    private void populateFields(User user) {
        binding.nameEditText.setText(user.getName());
        binding.emailEditText.setText(user.getEmail());
        binding.collegeEditText.setText(user.getCollege());
        binding.branchEditText.setText(user.getBranch());
        binding.yearDropdown.setText(user.getYearOfStudy() != null ? user.getYearOfStudy() : "", false);
        binding.countryAutocomplete.setText(user.getCountry() != null ? user.getCountry() : "", false);
        binding.phoneEditText.setText(user.getPhone());
        binding.bioEditText.setText(user.getBio());
        binding.interestsEditText.setText(user.getInterests());
        binding.githubEditText.setText(user.getGithubUrl());
        binding.linkedinEditText.setText(user.getLinkedinUrl());

        originalPhotoPath = ProfilePhotoHelper.getPhotoPath(this, uid);
        currentPhotoPath = originalPhotoPath;
        AvatarHelper.bindAvatar(binding.editAvatar, currentPhotoPath);
        binding.removePhotoLink.setVisibility(
                currentPhotoPath != null && !currentPhotoPath.isEmpty()
                        ? View.VISIBLE
                        : View.GONE);
        renderInterestsPreview(user.getInterests());
    }

    private void renderInterestsPreview(String raw) {
        List<String> items = Validator.parseInterests(raw);
        binding.interestsPreviewGroup.removeAllViews();
        if (items.isEmpty()) {
            binding.interestsPreviewGroup.setVisibility(View.GONE);
            return;
        }
        binding.interestsPreviewGroup.setVisibility(View.VISIBLE);
        int bg = ContextCompat.getColor(this, R.color.qb_surface_subtle);
        int textColor = ContextCompat.getColor(this, R.color.qb_text_primary);
        for (String item : items) {
            Chip chip = new Chip(this);
            chip.setText(item);
            chip.setClickable(false);
            chip.setCheckable(false);
            chip.setChipBackgroundColor(ColorStateList.valueOf(bg));
            chip.setTextColor(textColor);
            binding.interestsPreviewGroup.addView(chip);
        }
    }

    private void attemptSave() {
        String name = textOf(binding.nameEditText.getText());
        String college = textOf(binding.collegeEditText.getText());
        String branch = textOf(binding.branchEditText.getText());
        String year = textOf(binding.yearDropdown.getText());
        String country = textOf(binding.countryAutocomplete.getText());
        String phone = textOf(binding.phoneEditText.getText());
        String bio = textOf(binding.bioEditText.getText());
        String interests = textOf(binding.interestsEditText.getText());
        String github = textOf(binding.githubEditText.getText());
        String linkedin = textOf(binding.linkedinEditText.getText());

        String nameErr = Validator.validateName(this, name);
        String collegeErr = Validator.validateCollege(this, college);
        String branchErr = Validator.validateBranch(this, branch);
        String yearErr = Validator.validateYearOfStudy(this, year);
        String countryErr = Validator.validateCountry(this, country);
        String phoneErr = Validator.validatePhone(this, phone);
        String bioErr = Validator.validateBio(this, bio);
        String interestsErr = Validator.validateInterests(this, interests);
        String githubErr = Validator.validateGithubUrl(this, github);
        String linkedinErr = Validator.validateLinkedinUrl(this, linkedin);

        binding.nameInputLayout.setError(nameErr);
        binding.collegeInputLayout.setError(collegeErr);
        binding.branchInputLayout.setError(branchErr);
        binding.yearInputLayout.setError(yearErr);
        binding.countryInputLayout.setError(countryErr);
        binding.phoneInputLayout.setError(phoneErr);
        binding.bioInputLayout.setError(bioErr);
        binding.interestsInputLayout.setError(interestsErr);
        binding.githubInputLayout.setError(githubErr);
        binding.linkedinInputLayout.setError(linkedinErr);

        if (nameErr != null || collegeErr != null || branchErr != null || yearErr != null
                || countryErr != null || phoneErr != null || bioErr != null
                || interestsErr != null || githubErr != null || linkedinErr != null) {
            return;
        }

        setSaving(true);
        if (currentPhotoPath == null && originalPhotoPath != null) {
            ProfilePhotoHelper.deletePhoto(this, uid, originalPhotoPath);
        }

        ProfileRepository.ProfileUpdate update = new ProfileRepository.ProfileUpdate(
                name, college, branch, year, country, phone,
                interests, bio, currentPhotoPath, github, linkedin
        );
        long createdAt = loadedUser != null ? loadedUser.getCreatedAt() : System.currentTimeMillis();
        profileRepository.updateProfile(uid, createdAt, update,
                new ProfileRepository.ProfileSaveCallback() {
                    @Override
                    public void onSuccess() {
                        setSaving(false);
                        Toast.makeText(EditProfileActivity.this, R.string.edit_profile_saved,
                                Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onSavedLocallySyncWarning(String message) {
                        setSaving(false);
                        Toast.makeText(EditProfileActivity.this, message, Toast.LENGTH_LONG).show();
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        setSaving(false);
                        Toast.makeText(EditProfileActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setSaving(boolean saving) {
        binding.saveButton.setEnabled(!saving);
        binding.saveProgress.setVisibility(saving ? View.VISIBLE : View.GONE);
    }

    private boolean hasUnsavedChanges() {
        if (loadedUser == null) {
            return false;
        }
        return !Objects.equals(Validator.trimToNull(textOf(binding.nameEditText.getText())),
                Validator.trimToNull(loadedUser.getName()))
                || !Objects.equals(Validator.trimToNull(textOf(binding.collegeEditText.getText())),
                Validator.trimToNull(loadedUser.getCollege()))
                || !Objects.equals(Validator.trimToNull(textOf(binding.branchEditText.getText())),
                Validator.trimToNull(loadedUser.getBranch()))
                || !Objects.equals(Validator.trimToNull(textOf(binding.yearDropdown.getText())),
                Validator.trimToNull(loadedUser.getYearOfStudy()))
                || !Objects.equals(Validator.trimToNull(textOf(binding.countryAutocomplete.getText())),
                Validator.trimToNull(loadedUser.getCountry()))
                || !Objects.equals(Validator.trimToNull(textOf(binding.phoneEditText.getText())),
                Validator.trimToNull(loadedUser.getPhone()))
                || !Objects.equals(Validator.trimToNull(textOf(binding.bioEditText.getText())),
                Validator.trimToNull(loadedUser.getBio()))
                || !Objects.equals(Validator.normalizeInterests(textOf(binding.interestsEditText.getText())),
                Validator.normalizeInterests(loadedUser.getInterests()))
                || !Objects.equals(Validator.trimToNull(textOf(binding.githubEditText.getText())),
                Validator.trimToNull(loadedUser.getGithubUrl()))
                || !Objects.equals(Validator.trimToNull(textOf(binding.linkedinEditText.getText())),
                Validator.trimToNull(loadedUser.getLinkedinUrl()))
                || !Objects.equals(currentPhotoPath, originalPhotoPath);
    }

    private static String textOf(Editable editable) {
        return editable != null ? editable.toString() : "";
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_POPULATED, populated);
        outState.putString(STATE_PHOTO_PATH, currentPhotoPath);
        outState.putString(STATE_ORIG_PHOTO_PATH, originalPhotoPath);
    }
}
