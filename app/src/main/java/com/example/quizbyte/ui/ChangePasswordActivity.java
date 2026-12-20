package com.example.quizbyte.ui;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.quizbyte.R;
import com.example.quizbyte.data.repository.ProfileRepository;
import com.example.quizbyte.databinding.ActivityChangePasswordBinding;
import com.example.quizbyte.util.SessionManager;
import com.example.quizbyte.util.Validator;

public class ChangePasswordActivity extends AppCompatActivity {

    private ActivityChangePasswordBinding binding;
    private ProfileRepository profileRepository;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChangePasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        binding.topAppBar.setNavigationOnClickListener(v -> finish());

        userId = new SessionManager(this).getUserId();
        profileRepository = new ProfileRepository(this);

        binding.confirmPasswordEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptChange();
                return true;
            }
            return false;
        });
        binding.submitButton.setOnClickListener(v -> attemptChange());
    }

    private void attemptChange() {
        String current = binding.currentPasswordEditText.getText() != null
                ? binding.currentPasswordEditText.getText().toString()
                : "";
        String next = binding.newPasswordEditText.getText() != null
                ? binding.newPasswordEditText.getText().toString()
                : "";
        String confirm = binding.confirmPasswordEditText.getText() != null
                ? binding.confirmPasswordEditText.getText().toString()
                : "";

        String currentErr = current.isEmpty()
                ? getString(R.string.error_current_password_required)
                : null;
        String newErr = Validator.validatePassword(this, next);
        String confirmErr = Validator.passwordsMatch(this, next, confirm);

        binding.currentPasswordLayout.setError(currentErr);
        binding.newPasswordLayout.setError(newErr);
        binding.confirmPasswordLayout.setError(confirmErr);
        binding.errorText.setVisibility(View.GONE);

        if (currentErr != null || newErr != null || confirmErr != null) {
            return;
        }

        setLoading(true);
        profileRepository.changePassword(userId, current, next,
                new ProfileRepository.ActionCallback() {
                    @Override
                    public void onSuccess() {
                        setLoading(false);
                        Toast.makeText(ChangePasswordActivity.this,
                                R.string.change_password_success, Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(String message) {
                        setLoading(false);
                        binding.errorText.setText(message);
                        binding.errorText.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.submitButton.setEnabled(!loading);
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
