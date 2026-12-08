package com.example.alienhunt;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** Player lobby and entry point for a match. */
public class GameActivity extends AppCompatActivity {
    private PerfilStorage storage;
    private ImageView imgAvatar;
    private TextView txtJugador;
    private View play;
    private View edit;
    private PerfilUsuario profile;
    private String loadedUid;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.configurarPantalla(this);
        setContentView(R.layout.activity_game);
        UiUtils.aplicarInsets(findViewById(R.id.main));

        storage = new PerfilStorage(this);
        imgAvatar = findViewById(R.id.imgAvatar);
        txtJugador = findViewById(R.id.txtJugador);
        play = findViewById(R.id.btnJugar);
        edit = findViewById(R.id.btnCambiarPerfil);
        play.setOnClickListener(v -> {
            String uid = AppAuth.admittedUid(this);
            if (uid == null) {
                UiUtils.volverAlLogin(this);
            } else if (!uid.equals(loadedUid)) {
                loadProfile();
            } else {
                startActivity(new Intent(this, MapaActivity.class)
                        .putExtra(MapaActivity.EXTRA_PLAYER_NAME, profile.getNombre())
                        .putExtra(MapaActivity.EXTRA_PLAYER_UID, uid));
            }
        });
        edit.setOnClickListener(v -> startActivity(new Intent(this, CrearPerfilActivity.class)));
        findViewById(R.id.btnVolverMenu).setOnClickListener(v -> UiUtils.irAlMenu(this));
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
        profile = null;
        loadedUid = null;
        play.setEnabled(false);
        edit.setEnabled(false);
        imgAvatar.setVisibility(View.INVISIBLE);
        txtJugador.setText(R.string.profile_loading);
        storage.cargarPerfil(uid).addOnCompleteListener(this, task -> {
            if (!uid.equals(AppAuth.admittedUid(this))) return;
            if (!task.isSuccessful()) {
                txtJugador.setText(R.string.profile_retry_play);
                play.setEnabled(true);
                return;
            }
            profile = task.getResult();
            if (profile == null) {
                startActivity(new Intent(this, CrearPerfilActivity.class));
                finish();
                return;
            }
            loadedUid = uid;
            txtJugador.setText(profile.getNombre());
            imgAvatar.setImageResource(Avatares.recursoDe(profile.getAvatar()));
            imgAvatar.setVisibility(View.VISIBLE);
            play.setEnabled(true);
            edit.setEnabled(true);
        });
    }
}
