package io.github.alienhunt.auth;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Objects;

/** Email/password authentication for a host-configured Firebase project. */
public final class AuthClient {
    public interface SessionListener {
        void onSessionChanged(AuthUser user);
    }

    public interface Subscription {
        void remove();
    }

    private final FirebaseAuth auth;

    public AuthClient(FirebaseApp app) {
        auth = FirebaseAuth.getInstance(Objects.requireNonNull(app));
    }

    public void setLanguageCode(String languageCode) {
        auth.setLanguageCode(languageCode);
    }

    public Task<AuthUser> register(String email, String password) {
        if (!AuthValidation.validEmail(email)) return AuthValidation.failure(AuthErrorCode.INVALID_EMAIL);
        if (!AuthValidation.hasPassword(password)) return AuthValidation.failure(AuthErrorCode.REQUIRED_PASSWORD);
        return auth.createUserWithEmailAndPassword(email.trim(), password)
                .continueWith(task -> snapshot(result(task).getUser()));
    }

    public Task<AuthUser> signIn(String email, String password) {
        if (!AuthValidation.validEmail(email)) return AuthValidation.failure(AuthErrorCode.INVALID_EMAIL);
        if (!AuthValidation.hasPassword(password)) return AuthValidation.failure(AuthErrorCode.REQUIRED_PASSWORD);
        return auth.signInWithEmailAndPassword(email.trim(), password)
                .continueWith(task -> snapshot(result(task).getUser()));
    }

    public void signOut() {
        auth.signOut();
    }

    public AuthUser getCurrentUser() {
        return snapshot(auth.getCurrentUser());
    }

    public Subscription addSessionListener(SessionListener listener) {
        Objects.requireNonNull(listener);
        FirebaseAuth.AuthStateListener firebaseListener =
                firebaseAuth -> listener.onSessionChanged(snapshot(firebaseAuth.getCurrentUser()));
        auth.addAuthStateListener(firebaseListener);
        return () -> auth.removeAuthStateListener(firebaseListener);
    }

    public Task<Void> sendEmailVerification() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? AuthValidation.failure(AuthErrorCode.SIGN_IN_REQUIRED)
                : checked(user.sendEmailVerification());
    }

    public Task<AuthUser> refreshCurrentUser() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return AuthValidation.failure(AuthErrorCode.SIGN_IN_REQUIRED);
        return checked(user.reload()).onSuccessTask(ignored -> {
            FirebaseUser refreshed = auth.getCurrentUser();
            if (refreshed == null || !user.getUid().equals(refreshed.getUid())) {
                return AuthValidation.failure(AuthErrorCode.SIGN_IN_REQUIRED);
            }
            if (!refreshed.isEmailVerified()) return Tasks.forResult(snapshot(refreshed));
            return refreshed.getIdToken(true).continueWith(token -> {
                result(token);
                FirebaseUser current = auth.getCurrentUser();
                if (current == null || !refreshed.getUid().equals(current.getUid())) {
                    throw new AuthException(AuthErrorCode.SIGN_IN_REQUIRED, null);
                }
                return snapshot(current);
            });
        });
    }

    public Task<Void> sendPasswordResetEmail(String email) {
        if (!AuthValidation.validEmail(email)) return AuthValidation.failure(AuthErrorCode.INVALID_EMAIL);
        return checked(auth.sendPasswordResetEmail(email.trim()));
    }

    public Task<Void> changePassword(String password) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return AuthValidation.failure(AuthErrorCode.SIGN_IN_REQUIRED);
        if (!AuthValidation.hasPassword(password)) return AuthValidation.failure(AuthErrorCode.REQUIRED_PASSWORD);
        return checked(user.updatePassword(password));
    }

    public Task<Void> changeEmail(String email) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return AuthValidation.failure(AuthErrorCode.SIGN_IN_REQUIRED);
        if (!AuthValidation.validEmail(email)) return AuthValidation.failure(AuthErrorCode.INVALID_EMAIL);
        return checked(user.verifyBeforeUpdateEmail(email.trim()));
    }

    public Task<Void> reauthenticate(String password) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) return AuthValidation.failure(AuthErrorCode.SIGN_IN_REQUIRED);
        String email = user.getEmail();
        if (!AuthValidation.validEmail(email)) return AuthValidation.failure(AuthErrorCode.INVALID_EMAIL);
        if (!AuthValidation.hasPassword(password)) return AuthValidation.failure(AuthErrorCode.REQUIRED_PASSWORD);
        return checked(user.reauthenticate(EmailAuthProvider.getCredential(email, password)));
    }

    public Task<Void> deleteAccount() {
        FirebaseUser user = auth.getCurrentUser();
        return user == null ? AuthValidation.failure(AuthErrorCode.SIGN_IN_REQUIRED) : checked(user.delete());
    }

    private static AuthUser snapshot(FirebaseUser user) {
        return user == null ? null : new AuthUser(user.getUid(), user.getEmail(), user.isEmailVerified());
    }

    private static <T> Task<T> checked(Task<T> task) {
        return task.continueWith(AuthClient::result);
    }

    private static <T> T result(Task<T> task) throws AuthException {
        if (!task.isSuccessful()) throw AuthException.from(task.getException());
        return task.getResult();
    }
}
