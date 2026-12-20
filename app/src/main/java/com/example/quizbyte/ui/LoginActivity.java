package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.quizbyte.R;
import com.example.quizbyte.databinding.ActivityLoginBinding;
import com.example.quizbyte.ui.auth.AuthViewModel;
import com.example.quizbyte.util.SessionManager;
import com.example.quizbyte.util.Validator;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private AuthViewModel viewModel;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.rootLayout, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        sessionManager = new SessionManager(this);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        binding.loginButton.setOnClickListener(v -> attemptLogin());
        binding.createAccountButton.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        binding.passwordEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getLoading().observe(this, isLoading -> {
            boolean loading = Boolean.TRUE.equals(isLoading);
            binding.loginButton.setEnabled(!loading);
            binding.loginButton.setText(loading ? "" : getString(R.string.action_login));
            binding.createAccountButton.setEnabled(!loading);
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

    private void attemptLogin() {
        binding.emailInputLayout.setError(null);
        binding.passwordInputLayout.setError(null);
        binding.errorText.setVisibility(View.GONE);

        String email = binding.emailEditText.getText() != null
                ? binding.emailEditText.getText().toString()
                : "";
        String password = binding.passwordEditText.getText() != null
                ? binding.passwordEditText.getText().toString()
                : "";

        String emailError = Validator.validateEmail(this, email);
        if (emailError != null) {
            binding.emailInputLayout.setError(emailError);
            binding.emailEditText.requestFocus();
            return;
        }

        if (password.isEmpty()) {
            binding.passwordInputLayout.setError(getString(R.string.error_password_required));
            binding.passwordEditText.requestFocus();
            return;
        }

        viewModel.login(email, password);
    }
}
