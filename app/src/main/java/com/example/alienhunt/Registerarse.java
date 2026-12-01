package com.example.alienhunt;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;
import io.github.alienhunt.auth.AuthClient;
import io.github.alienhunt.auth.AuthErrorCode;
import io.github.alienhunt.auth.AuthUser;

public class Registerarse extends AppCompatActivity {
    private EditText emailView;
    private TextInputEditText passwordView, repeatView;
    private Button registerButton;
    private CheckBox conditions;
    private AuthClient auth;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_registerarse);
        emailView = findViewById(R.id.txt_user);
        passwordView = findViewById(R.id.txt_password);
        repeatView = findViewById(R.id.txt_repeat_password);
        registerButton = findViewById(R.id.btn_reg);
        conditions = findViewById(R.id.checkBox1);
        auth = AppAuth.client(this);
        if (auth == null) {
            registerButton.setEnabled(false);
            show(R.string.auth_not_configured);
        }
        registerButton.setOnClickListener(v -> register());
    }
    private void show(int message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
    private void register() {
        String email = emailView.getText().toString().trim();
        String password = passwordView.getText() == null ? "" : passwordView.getText().toString();
        String repeat = repeatView.getText() == null ? "" : repeatView.getText().toString();
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            show(R.string.auth_invalid_email);
            return;
        }
        if (password.length() < 8) {
            show(R.string.auth_password_short);
            return;
        }
        if (!password.equals(repeat)) {
            show(R.string.auth_password_mismatch);
            return;
        }
        if (!conditions.isChecked()) {
            show(R.string.auth_accept_conditions);
            return;
        }
        registerButton.setEnabled(false);
        auth.register(email, password).addOnCompleteListener(registration -> {
            if (isFinishing() || isDestroyed()) return;
            if (!registration.isSuccessful()) {
                registerButton.setEnabled(true);
                int fallback = AppAuth.errorCode(registration.getException()) == AuthErrorCode.WEAK_PASSWORD
                        ? R.string.auth_weak_password : R.string.auth_registration_failed;
                show(AppAuth.message(registration.getException(), fallback));
                return;
            }

            AuthUser created = registration.getResult();
            AuthUser current = auth.getCurrentUser();
            if (created == null || current == null || !created.getUid().equals(current.getUid())) {
                show(R.string.auth_registered_resend);
                finish();
                return;
            }
            AppAuth.localize(this, auth);
            auth.sendEmailVerification().addOnCompleteListener(verification -> {
                if (isFinishing() || isDestroyed()) return;
                show(verification.isSuccessful() ? R.string.auth_check_email
                        : R.string.auth_registered_resend);
                finish();
            });
        });
    }
}
