package io.github.alienhunt.auth;

import android.util.Patterns;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

final class AuthValidation {
    private AuthValidation() {}

    static boolean validEmail(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    static boolean hasPassword(String password) {
        return password != null && !password.isEmpty();
    }

    static <T> Task<T> failure(AuthErrorCode code) {
        return Tasks.forException(new AuthException(code, null));
    }
}
