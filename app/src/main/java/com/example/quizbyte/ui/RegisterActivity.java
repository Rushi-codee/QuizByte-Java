package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.quizbyte.R;
import com.example.quizbyte.databinding.ActivityRegisterBinding;
import com.example.quizbyte.ui.auth.AuthViewModel;
import com.example.quizbyte.util.SessionManager;
import com.example.quizbyte.util.Validator;

public class RegisterActivity extends AppCompatActivity {

    private ActivityRegisterBinding binding;
    private AuthViewModel viewModel;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        sessionManager = new SessionManager(this);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.yearDropdown.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                Validator.YEAR_OF_STUDY_OPTIONS));
        binding.countryAutocomplete.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                Validator.getCountryNames()));

        binding.registerButton.setOnClickListener(v -> attemptRegister());
        binding.backToLoginButton.setOnClickListener(v -> finish());

        binding.countryAutocomplete.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister();
                return true;
            }
            return false;
        });

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(this, isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            binding.registerButton.setEnabled(!loading);
            binding.registerButton.setText(loading ? "" : getString(R.string.action_register));
            binding.backToLoginButton.setEnabled(!loading);
            binding.loadingIndicator.setVisibility(loading ? View.VISIBLE : View.GONE);
        });

        viewModel.getAuthResult().observe(this, event -> {
            if (event == null) {
                return;
            }
            AuthViewModel.AuthResult result = event.getContentIfNotHandled();
            if (result == null) {
                return;
            }
            if (result.isSuccess()) {
                sessionManager.saveUserId(result.getUserId());
                Intent intent = new Intent(this, MainActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            } else {
                binding.errorText.setText(result.getErrorMessage());
                binding.errorText.setVisibility(View.VISIBLE);
            }
        });
    }

    private void attemptRegister() {
        binding.nameInputLayout.setError(null);
        binding.emailInputLayout.setError(null);
        binding.passwordInputLayout.setError(null);
        binding.confirmPasswordInputLayout.setError(null);
        binding.collegeInputLayout.setError(null);
        binding.yearInputLayout.setError(null);
        binding.countryInputLayout.setError(null);
        binding.errorText.setVisibility(View.GONE);

        String name = binding.nameEditText.getText() != null
                ? binding.nameEditText.getText().toString()
                : "";
        String email = binding.emailEditText.getText() != null
                ? binding.emailEditText.getText().toString()
                : "";
        String password = binding.passwordEditText.getText() != null
                ? binding.passwordEditText.getText().toString()
                : "";
        String confirmPassword = binding.confirmPasswordEditText.getText() != null
                ? binding.confirmPasswordEditText.getText().toString()
                : "";
        String college = binding.collegeEditText.getText() != null
                ? binding.collegeEditText.getText().toString()
                : "";
        String year = binding.yearDropdown.getText() != null
                ? binding.yearDropdown.getText().toString()
                : "";
        String country = binding.countryAutocomplete.getText() != null
                ? binding.countryAutocomplete.getText().toString()
                : "";

        String nameError = Validator.validateName(this, name);
        if (nameError != null) {
            binding.nameInputLayout.setError(nameError);
            binding.nameEditText.requestFocus();
            return;
        }

        String emailError = Validator.validateEmail(this, email);
        if (emailError != null) {
            binding.emailInputLayout.setError(emailError);
            binding.emailEditText.requestFocus();
            return;
        }

        String passwordError = Validator.validatePassword(this, password);
        if (passwordError != null) {
            binding.passwordInputLayout.setError(passwordError);
            binding.passwordEditText.requestFocus();
            return;
        }

        String matchError = Validator.passwordsMatch(this, password, confirmPassword);
        if (matchError != null) {
            binding.confirmPasswordInputLayout.setError(matchError);
            binding.confirmPasswordEditText.requestFocus();
            return;
        }

        String collegeError = Validator.validateCollege(this, college);
        if (collegeError != null) {
            binding.collegeInputLayout.setError(collegeError);
            binding.collegeEditText.requestFocus();
            return;
        }

        String yearError = Validator.validateYearOfStudy(this, year);
        if (yearError != null) {
            binding.yearInputLayout.setError(yearError);
            binding.yearDropdown.requestFocus();
            return;
        }

        String countryError = Validator.validateCountry(this, country);
        if (countryError != null) {
            binding.countryInputLayout.setError(countryError);
            binding.countryAutocomplete.requestFocus();
            return;
        }

        viewModel.register(name, email, password, college, year, country);
    }
}
