package com.example.alienhunt;

import android.content.Context;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Private profile persistence for the admitted Firebase account. */
final class PerfilStorage {
    static final int MAX_NAME_LENGTH = 40;

    static final class ProfileAlreadyExistsException extends Exception {}

    private final Context context;

    PerfilStorage(Context context) {
        this.context = context.getApplicationContext();
    }

    Task<PerfilUsuario> cargarPerfil(String uid) {
        if (!isCurrentAccount(uid)) return unavailable();
        try {
            return profile(uid).get().continueWith(task -> {
                if (!task.isSuccessful()) throw task.getException();
                if (!isCurrentAccount(uid)) throw new IllegalStateException("Profile session changed");
                DataSnapshot snapshot = task.getResult();
                if (!snapshot.exists()) return null;

                String nombre = snapshot.child("nombre").getValue(String.class);
                String avatar = snapshot.child("avatar").getValue(String.class);
                if (nombre == null || nombre.trim().isEmpty() || nombre.length() > MAX_NAME_LENGTH
                        || !Arrays.asList(Avatares.CLAVES).contains(avatar)) {
                    throw new IllegalStateException("Invalid profile data");
                }
                return new PerfilUsuario(nombre, avatar);
            });
        } catch (DatabaseException error) {
            return Tasks.forException(error);
        }
    }

    Task<Void> guardarPerfil(String uid, PerfilUsuario perfil, boolean editando) {
        if (!isCurrentAccount(uid)) return unavailable();
        Map<String, Object> data = new HashMap<>();
        data.put("nombre", perfil.getNombre());
        data.put("avatar", perfil.getAvatar());

        try {
            DatabaseReference reference = profile(uid);
            if (editando) return reference.updateChildren(data);

            TaskCompletionSource<Void> completion = new TaskCompletionSource<>();
            reference.runTransaction(new Transaction.Handler() {
                @Override public Transaction.Result doTransaction(MutableData current) {
                    if (current.getValue() != null) return Transaction.abort();
                    current.setValue(data);
                    return Transaction.success(current);
                }

                @Override public void onComplete(DatabaseError error, boolean committed,
                                                 DataSnapshot snapshot) {
                    if (error != null) completion.setException(error.toException());
                    else if (!committed) completion.setException(new ProfileAlreadyExistsException());
                    else completion.setResult(null);
                }
            }, false);
            return completion.getTask();
        } catch (DatabaseException error) {
            return Tasks.forException(error);
        }
    }

    private boolean isCurrentAccount(String uid) {
        return uid != null && uid.equals(AppAuth.admittedUid(context));
    }

    private static DatabaseReference profile(String uid) {
        return FirebaseDatabase.getInstance().getReference("users").child(uid);
    }

    private static <T> Task<T> unavailable() {
        return Tasks.forException(new IllegalStateException("Profile session unavailable"));
    }
}
