package com.example.quizbyte.ui.main;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.quizbyte.R;
import com.example.quizbyte.data.repository.AuthRepository;
import com.example.quizbyte.data.repository.ProfileRepository;
import com.example.quizbyte.databinding.FragmentSettingsBinding;
import com.example.quizbyte.ui.ChangePasswordActivity;
import com.example.quizbyte.ui.LoginActivity;
import com.example.quizbyte.ui.MainActivity;
import com.example.quizbyte.util.SessionManager;
import com.example.quizbyte.util.ThemePreference;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String savedMode = ThemePreference.getSavedMode(requireContext());
        if (ThemePreference.MODE_LIGHT.equals(savedMode)) {
            binding.themeLightRadio.setChecked(true);
        } else if (ThemePreference.MODE_DARK.equals(savedMode)) {
            binding.themeDarkRadio.setChecked(true);
        } else {
            binding.themeSystemRadio.setChecked(true);
        }

        binding.themeRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.themeLightRadio) {
                ThemePreference.saveAndApplyMode(requireContext(), ThemePreference.MODE_LIGHT);
            } else if (checkedId == R.id.themeDarkRadio) {
                ThemePreference.saveAndApplyMode(requireContext(), ThemePreference.MODE_DARK);
            } else {
                ThemePreference.saveAndApplyMode(requireContext(), ThemePreference.MODE_SYSTEM);
            }
        });

        int userId = new SessionManager(requireContext()).getUserId();
        new AuthRepository(requireContext()).getUserById(userId).observe(getViewLifecycleOwner(), user -> {
            if (binding != null && user != null) {
                binding.settingsAccountName.setText(user.getName());
                binding.settingsAccountEmail.setText(user.getEmail());
            }
        });

        binding.settingsChangePasswordBtn.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ChangePasswordActivity.class)));

        binding.settingsLogoutBtn.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).performLogout();
            }
        });

        binding.settingsDeleteAccountBtn.setOnClickListener(v -> showDeleteAccountDialog(userId));

        binding.settingsVersionText.setText(
                getString(R.string.settings_version_format, resolveVersionName()));
    }

    private void showDeleteAccountDialog(int userId) {
        TextInputLayout inputLayout = new TextInputLayout(requireContext());
        inputLayout.setHint(getString(R.string.settings_delete_password_hint));
        inputLayout.setEndIconMode(TextInputLayout.END_ICON_PASSWORD_TOGGLE);

        TextInputEditText passwordInput = new TextInputEditText(requireContext());
        passwordInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        inputLayout.addView(passwordInput);

        FrameLayout container = new FrameLayout(requireContext());
        int pad = getResources().getDimensionPixelSize(R.dimen.space_md);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(inputLayout);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_delete_title)
                .setMessage(R.string.settings_delete_message)
                .setView(container)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.settings_delete_confirm, (dialog, which) -> {
                    String password = passwordInput.getText() != null
                            ? passwordInput.getText().toString()
                            : "";
                    new ProfileRepository(requireContext()).deleteAccount(userId, password,
                            new ProfileRepository.ActionCallback() {
                                @Override
                                public void onSuccess() {
                                    if (!isAdded()) {
                                        return;
                                    }
                                    Toast.makeText(requireContext(),
                                            R.string.settings_delete_success,
                                            Toast.LENGTH_SHORT).show();
                                    Intent intent = new Intent(requireContext(), LoginActivity.class);
                                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                            | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(intent);
                                }

                                @Override
                                public void onError(String message) {
                                    if (!isAdded()) {
                                        return;
                                    }
                                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG)
                                            .show();
                                }
                            });
                })
                .show();
    }

    private String resolveVersionName() {
        try {
            PackageInfo info = requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0);
            return info.versionName != null ? info.versionName : "1.0";
        } catch (PackageManager.NameNotFoundException e) {
            return "1.0";
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
