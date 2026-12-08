package com.example.alienhunt;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import io.github.alienhunt.auth.AuthClient;
import io.github.alienhunt.auth.AuthErrorCode;

public class ResetPassword extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_reset_password);
        EditText email = findViewById(R.id.userEmail);
        Button send = findViewById(R.id.btn_resetPass);
        AuthClient auth = AppAuth.client(this);
        if (auth == null) {
            send.setEnabled(false);
            show(R.string.auth_not_configured);
            return;
        }
        send.setOnClickListener(v -> {
            send.setEnabled(false);
            AppAuth.localize(this, auth);
            auth.sendPasswordResetEmail(email.getText().toString()).addOnCompleteListener(task -> {
                if (isFinishing() || isDestroyed()) return;
                send.setEnabled(true);
                if (task.isSuccessful() || AppAuth.errorCode(task.getException()) == AuthErrorCode.ACCOUNT_UNAVAILABLE) {
                    show(R.string.auth_reset_link_sent);
                    finish();
                } else {
                    show(AppAuth.message(task.getException(), R.string.auth_send_failed));
                }
            });
        });
    }

    private void show(int message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
