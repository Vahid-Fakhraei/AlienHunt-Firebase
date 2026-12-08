package io.github.alienhunt.auth;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

/** Stable failure category for host applications to translate into UI messages. */
public final class AuthException extends Exception {
    private final AuthErrorCode code;

    AuthException(AuthErrorCode code, Exception cause) {
        super(code.name(), cause);
        this.code = code;
    }

    public AuthErrorCode getCode() { return code; }

    static AuthException from(Exception cause) {
        if (cause instanceof AuthException) return (AuthException) cause;
        AuthErrorCode code = AuthErrorCode.UNKNOWN;
        if (cause instanceof FirebaseNetworkException) code = AuthErrorCode.NETWORK;
        else if (cause instanceof FirebaseTooManyRequestsException) code = AuthErrorCode.RATE_LIMITED;
        else if (cause instanceof FirebaseAuthRecentLoginRequiredException) code = AuthErrorCode.RECENT_SIGN_IN_REQUIRED;
        else if (cause instanceof FirebaseAuthWeakPasswordException) code = AuthErrorCode.WEAK_PASSWORD;
        else if (cause instanceof FirebaseAuthException) {
            switch (((FirebaseAuthException) cause).getErrorCode()) {
                case "ERROR_INVALID_EMAIL": code = AuthErrorCode.INVALID_EMAIL; break;
                case "ERROR_INVALID_CREDENTIAL":
                case "ERROR_WRONG_PASSWORD":
                case "ERROR_USER_MISMATCH": code = AuthErrorCode.INVALID_CREDENTIALS; break;
                case "ERROR_INVALID_USER_TOKEN":
                case "ERROR_USER_TOKEN_EXPIRED": code = AuthErrorCode.SIGN_IN_REQUIRED; break;
                case "ERROR_USER_NOT_FOUND":
                case "ERROR_USER_DISABLED": code = AuthErrorCode.ACCOUNT_UNAVAILABLE; break;
                case "ERROR_EMAIL_ALREADY_IN_USE":
                case "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL": code = AuthErrorCode.EMAIL_IN_USE; break;
                case "ERROR_TOO_MANY_REQUESTS": code = AuthErrorCode.RATE_LIMITED; break;
                default: break;
            }
        }
        return new AuthException(code, cause);
    }
}
