package com.example.alienhunt;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.LinearSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.FirebaseFirestoreException;

/**
 * Crear (o editar) el perfil: nombre de jugador + avatar elegido en un carrusel.
 */
public class CrearPerfilActivity extends AppCompatActivity {

    private static final String KEY_SELECCION = "avatar_seleccionado";
    private static final int ANCHO_ITEM_DP = 120; // debe coincidir con item_avatar.xml

    private PerfilStorage storage;
    private EditText edtNombre;
    private TextView txtSeleccionado;
    private RecyclerView recyclerAvatares;
    private LinearLayoutManager layoutManager;
    private LinearSnapHelper snapHelper;
    private AvatarAdapter adapter;

    /** true si al abrir esta pantalla ya existía un perfil (modo edición). */
    private boolean editando;
    private String uid;
    private TextView btnGuardar;
    private boolean profileLoaded;
    private boolean saving;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiUtils.configurarPantalla(this);
        setContentView(R.layout.activity_crear_perfil);
        UiUtils.aplicarInsets(findViewById(R.id.main));

        uid = AppAuth.admittedUid(this);
        if (uid == null) {
            UiUtils.volverAlLogin(this);
            return;
        }
        storage = new PerfilStorage(this);
        TextView txtTitulo = findViewById(R.id.txtTitulo);
        edtNombre = findViewById(R.id.edtNombre);
        txtSeleccionado = findViewById(R.id.txtSeleccionado);
        recyclerAvatares = findViewById(R.id.recyclerAvatares);
        btnGuardar = findViewById(R.id.btnCrear);

        boolean restoreDraft = savedInstanceState != null
                && savedInstanceState.getBoolean("profile_loaded");
        int seleccionInicial = restoreDraft ? savedInstanceState.getInt(KEY_SELECCION) : 0;
        configurarCarrusel(seleccionInicial);
        btnGuardar.setEnabled(false);
        edtNombre.setEnabled(false);
        btnGuardar.setOnClickListener(v -> guardarPerfil());
        storage.cargarPerfil(uid).addOnCompleteListener(task -> {
            if (isFinishing() || isDestroyed()) return;
            if (!uid.equals(AppAuth.admittedUid(this))) {
                UiUtils.volverAlLogin(this);
                return;
            }
            if (!task.isSuccessful()) {
                Toast.makeText(this, R.string.profile_load_failed, Toast.LENGTH_LONG).show();
                finish();
                return;
            }
            PerfilUsuario perfil = task.getResult();
            editando = perfil != null;
            if (editando && !restoreDraft) {
                edtNombre.setText(perfil.getNombre());
                edtNombre.setSelection(edtNombre.length());
                int indice = Avatares.indiceDe(perfil.getAvatar());
                seleccionar(indice);
                layoutManager.scrollToPositionWithOffset(indice, 0);
            }
            txtTitulo.setText(editando ? R.string.editar_perfil : R.string.crear_perfil);
            btnGuardar.setText(editando ? R.string.btn_guardar : R.string.btn_crear);
            profileLoaded = true;
            edtNombre.setEnabled(true);
            btnGuardar.setEnabled(true);
        });

        // Volver sin guardar: regresa a la pantalla anterior (menú o juego)
        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
    }

    private void configurarCarrusel(int seleccionInicial) {
        layoutManager = new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false);
        recyclerAvatares.setLayoutManager(layoutManager);
        recyclerAvatares.setItemAnimator(null); // evita parpadeo al cambiar la selección

        adapter = new AvatarAdapter(Avatares.RECURSOS, seleccionInicial, this::alPulsarAvatar);
        recyclerAvatares.setAdapter(adapter);
        actualizarTextoSeleccion(seleccionInicial);

        // Un elemento queda automáticamente centrado al soltar el dedo
        snapHelper = new LinearSnapHelper();
        snapHelper.attachToRecyclerView(recyclerAvatares);

        // Con padding a ambos lados, el primer y el último avatar también pueden quedar centrados
        recyclerAvatares.post(() -> {
            int padding = Math.max(0,
                    (recyclerAvatares.getWidth() - UiUtils.dp(recyclerAvatares, ANCHO_ITEM_DP)) / 2);
            recyclerAvatares.setPadding(padding, 0, padding, 0);
            layoutManager.scrollToPositionWithOffset(adapter.getSeleccionado(), 0);
        });

        // Cuando el carrusel se detiene, el avatar central pasa a ser el seleccionado
        recyclerAvatares.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    View central = snapHelper.findSnapView(layoutManager);
                    if (central != null) {
                        seleccionar(layoutManager.getPosition(central));
                    }
                }
            }
        });
    }

    /** Al tocar un avatar: se selecciona y el carrusel lo lleva al centro. */
    private void alPulsarAvatar(int posicion, View vista) {
        seleccionar(posicion);
        int[] distancia = snapHelper.calculateDistanceToFinalSnap(layoutManager, vista);
        if (distancia != null && distancia[0] != 0) {
            recyclerAvatares.smoothScrollBy(distancia[0], 0);
        }
    }

    private void seleccionar(int posicion) {
        adapter.seleccionar(posicion);
        actualizarTextoSeleccion(adapter.getSeleccionado());
    }

    private void actualizarTextoSeleccion(int posicion) {
        txtSeleccionado.setText(getString(R.string.avatar_seleccionado,
                posicion + 1, Avatares.CLAVES.length));
    }

    private void guardarPerfil() {
        String nombre = edtNombre.getText().toString().trim();
        if (nombre.isEmpty()) {
            edtNombre.setError(getString(R.string.error_nombre_vacio));
            edtNombre.requestFocus();
            return;
        }

        if (nombre.length() > PerfilStorage.MAX_NAME_LENGTH) {
            edtNombre.setError(getString(R.string.profile_name_too_long, PerfilStorage.MAX_NAME_LENGTH));
            return;
        }
        if (!uid.equals(AppAuth.admittedUid(this))) {
            UiUtils.volverAlLogin(this);
            return;
        }
        if (saving) return;
        String avatar = Avatares.CLAVES[adapter.getSeleccionado()];
        saving = true;
        btnGuardar.setEnabled(false);
        edtNombre.setEnabled(false);
        storage.guardarPerfil(uid, new PerfilUsuario(nombre, avatar), editando).addOnCompleteListener(task -> {
            if (isFinishing() || isDestroyed()) return;
            if (!uid.equals(AppAuth.admittedUid(this))) {
                UiUtils.volverAlLogin(this);
                return;
            }
            if (!task.isSuccessful()) {
                Exception error = task.getException();
                if (error instanceof FirebaseFirestoreException
                        && ((FirebaseFirestoreException) error).getCode()
                        == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                    Toast.makeText(this, R.string.profile_load_failed, Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                saving = false;
                btnGuardar.setEnabled(true);
                edtNombre.setEnabled(true);
                Toast.makeText(this, R.string.profile_save_failed, Toast.LENGTH_LONG).show();
                return;
            }
            if (!editando) startActivity(new Intent(this, GameActivity.class));
            finish();
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean("profile_loaded", profileLoaded);
        if (adapter != null) outState.putInt(KEY_SELECCION, adapter.getSeleccionado());
    }
}
