package com.example.alienhunt;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class MenuActivity extends AppCompatActivity {
    private PerfilStorage storage;
    private TextView txtEstado;
    private View enter;
    private String loadedUid;
    private PerfilUsuario profile;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.configurarPantalla(this);
        setContentView(R.layout.activity_menu);
        UiUtils.aplicarInsets(findViewById(R.id.main));

        storage = new PerfilStorage(this);
        txtEstado = findViewById(R.id.txtEstado);
        enter = findViewById(R.id.btnEnter);
        enter.setOnClickListener(v -> {
            String uid = AppAuth.admittedUid(this);
            if (uid == null) {
                UiUtils.volverAlLogin(this);
            } else if (!uid.equals(loadedUid)) {
                loadProfile();
            } else {
                Class<?> destination = profile == null ? CrearPerfilActivity.class : GameActivity.class;
                startActivity(new Intent(this, destination));
            }
        });
        findViewById(R.id.btnLogout).setOnClickListener(v -> UiUtils.cerrarSesion(this));
    }

    @Override protected void onResume() {
        super.onResume();
        loadProfile();
    }

    private void loadProfile() {
        String uid = AppAuth.admittedUid(this);
        if (uid == null) {
            UiUtils.volverAlLogin(this);
            return;
        }
        loadedUid = null;
        profile = null;
        enter.setEnabled(false);
        txtEstado.setText(R.string.profile_loading);
        storage.cargarPerfil(uid).addOnCompleteListener(this, task -> {
            if (!uid.equals(AppAuth.admittedUid(this))) return;
            enter.setEnabled(true);
            if (!task.isSuccessful()) {
                txtEstado.setText(R.string.profile_retry_enter);
                return;
            }
            profile = task.getResult();
            loadedUid = uid;
            if (profile == null) txtEstado.setText(R.string.status);
            else txtEstado.setText(getString(R.string.status_bienvenida, profile.getNombre()));
        });
    }
}
