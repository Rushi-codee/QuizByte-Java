package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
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
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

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
        binding.forgotPasswordButton.setOnClickListener(v -> showForgotPasswordDialog());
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

        viewModel.getPasswordResetSent().observe(this, event -> {
            if (event != null && Boolean.TRUE.equals(event.getContentIfNotHandled())) {
                Toast.makeText(this, R.string.forgot_password_sent, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showForgotPasswordDialog() {
        TextInputLayout inputLayout = new TextInputLayout(this);
        inputLayout.setHint(getString(R.string.hint_email));
        TextInputEditText emailInput = new TextInputEditText(this);
        emailInput.setInputType(
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        if (binding.emailEditText.getText() != null) {
            emailInput.setText(binding.emailEditText.getText().toString().trim());
        }
        inputLayout.addView(emailInput);

        FrameLayout container = new FrameLayout(this);
        int pad = getResources().getDimensionPixelSize(R.dimen.space_md);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(inputLayout);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.forgot_password_title)
                .setMessage(R.string.forgot_password_message)
                .setView(container)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.forgot_password_send, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String email = emailInput.getText() != null
                            ? emailInput.getText().toString()
                            : "";
                    String error = Validator.validateEmail(this, email);
                    if (error != null) {
                        inputLayout.setError(error);
                        return;
                    }
                    inputLayout.setError(null);
                    viewModel.sendPasswordReset(email);
                    dialog.dismiss();
                }));
        dialog.show();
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
