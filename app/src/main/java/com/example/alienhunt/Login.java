package com.example.alienhunt;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

import io.github.alienhunt.auth.AuthClient;
import io.github.alienhunt.auth.AuthUser;

public class Login extends AppCompatActivity {
    private AuthClient auth;
    private EditText usuario;
    private TextInputEditText pass;
    private Button loginButton;
    private Button register;
    private TextView forgot;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_login);
        auth = AppAuth.client(this);
        usuario = findViewById(R.id.usuario);
        pass = findViewById(R.id.pass);
        loginButton = findViewById(R.id.btn_iniciar);
        forgot = findViewById(R.id.link_forgotPass);
        register = findViewById(R.id.btn_regsiter);
        forgot.setOnClickListener(v -> startActivity(new Intent(this, ResetPassword.class)));
        register.setOnClickListener(v -> startActivity(new Intent(this, Registerarse.class)));
        loginButton.setOnClickListener(v -> attemptLogin());
        if (auth == null) {
            setBusy(true);
            show(R.string.auth_not_configured);
        }
    }

    private void attemptLogin() {
        String email = usuario.getText().toString().trim();
        String password = pass.getText() == null ? "" : pass.getText().toString();
        if (email.isEmpty() || password.isEmpty()) {
            show(R.string.auth_required);
            return;
        }
        AppAuth.clear();
        setBusy(true);
        auth.signIn(email, password).addOnCompleteListener(login -> {
            if (isFinishing() || isDestroyed()) return;
            if (!login.isSuccessful()) {
                setBusy(false);
                show(AppAuth.message(login.getException(), R.string.auth_invalid_credentials));
                return;
            }
            AuthUser signedIn = login.getResult();
            AuthUser current = auth.getCurrentUser();
            if (signedIn == null || current == null || !signedIn.getUid().equals(current.getUid())) {
                setBusy(false);
                show(R.string.auth_operation_failed);
                return;
            }
            auth.refreshCurrentUser().addOnCompleteListener(refresh -> {
                if (isFinishing() || isDestroyed()) return;
                setBusy(false);
                if (!refresh.isSuccessful()) {
                    show(AppAuth.message(refresh.getException(), R.string.auth_operation_failed));
                    return;
                }
                AuthUser user = refresh.getResult();
                if (user.isEmailVerified()) {
                    AppAuth.beginTerms(user.getUid());
                    startActivity(new Intent(this, TerminosActivity.class));
                    finish();
                } else {
                    offerVerification(user);
                }
            });
        });
    }

    private void offerVerification(AuthUser user) {
        new AlertDialog.Builder(this)
                .setMessage(R.string.auth_pending)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.auth_resend_verification, (dialog, which) -> {
                    AuthUser current = auth.getCurrentUser();
                    if (current == null || !user.getUid().equals(current.getUid())) return;
                    AppAuth.localize(this, auth);
                    setBusy(true);
                    auth.sendEmailVerification().addOnCompleteListener(task -> {
                        if (isFinishing() || isDestroyed()) return;
                        setBusy(false);
                        show(task.isSuccessful() ? R.string.auth_check_email
                                : AppAuth.message(task.getException(), R.string.auth_send_failed));
                    });
                }).show();
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        register.setEnabled(!busy);
        forgot.setEnabled(!busy);
    }

    private void show(int resource) {
        Toast.makeText(this, resource, Toast.LENGTH_LONG).show();
    }
}
