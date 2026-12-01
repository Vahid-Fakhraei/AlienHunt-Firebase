package com.example.alienhunt;

import android.content.Context;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Source;

import java.util.HashMap;
import java.util.Map;

/** Server-backed profile storage scoped to the admitted Firebase account. */
final class PerfilStorage {
    static final int MAX_NAME_LENGTH = 40;

    private final Context context;

    PerfilStorage(Context context) {
        this.context = context.getApplicationContext();
    }

    Task<PerfilUsuario> cargarPerfil(String uid) {
        if (!isCurrentAccount(uid)) return unavailable();
        return profile(uid).get(Source.SERVER).continueWith(task -> {
            if (!task.isSuccessful()) throw task.getException();
            if (!isCurrentAccount(uid)) throw new IllegalStateException("Profile session changed");
            if (task.getResult().getMetadata().hasPendingWrites()) {
                throw new IllegalStateException("Profile write is still pending");
            }
            if (!task.getResult().exists()) return null;

            String nombre = task.getResult().getString("nombre");
            String avatar = task.getResult().getString("avatar");
            if (nombre == null || nombre.trim().isEmpty() || avatar == null) {
                throw new IllegalStateException("Invalid profile document");
            }
            return new PerfilUsuario(nombre, avatar);
        });
    }

    Task<Void> guardarPerfil(String uid, PerfilUsuario perfil, boolean editando) {
        if (!isCurrentAccount(uid)) return unavailable();
        Map<String, Object> data = new HashMap<>();
        data.put("nombre", perfil.getNombre());
        data.put("avatar", perfil.getAvatar());
        DocumentReference document = profile(uid);
        return document.getFirestore().runTransaction(transaction -> {
            if (transaction.get(document).exists() != editando) {
                throw new FirebaseFirestoreException("Profile changed on another device",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }
            transaction.set(document, data);
            return null;
        });
    }

    private boolean isCurrentAccount(String uid) {
        return uid != null && uid.equals(AppAuth.admittedUid(context));
    }

    private static DocumentReference profile(String uid) {
        return FirebaseFirestore.getInstance().collection("users").document(uid);
    }

    private static <T> Task<T> unavailable() {
        return Tasks.forException(new IllegalStateException("Profile session unavailable"));
    }
}
