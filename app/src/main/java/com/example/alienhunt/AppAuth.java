package com.example.alienhunt;

import android.content.Context;

import com.google.firebase.FirebaseApp;

import io.github.alienhunt.auth.AuthClient;
import io.github.alienhunt.auth.AuthErrorCode;
import io.github.alienhunt.auth.AuthException;
import io.github.alienhunt.auth.AuthUser;

/** The app's verified sign-in and terms gate for the current process. */
final class AppAuth {
    private static String pendingTermsUid;
    private static String admittedUid;

    private AppAuth() {}

    static AuthClient client(Context context) {
        FirebaseApp app = FirebaseApp.initializeApp(context.getApplicationContext());
        return app == null ? null : new AuthClient(app);
    }

    static String verifiedUid(Context context) {
        AuthClient auth = client(context);
        AuthUser user = auth == null ? null : auth.getCurrentUser();
        return user != null && user.isEmailVerified() ? user.getUid() : null;
    }

    static void beginTerms(String uid) {
        admittedUid = null;
        pendingTermsUid = uid;
    }

    static boolean canAcceptTerms(Context context) {
        return pendingTermsUid != null && pendingTermsUid.equals(verifiedUid(context));
    }

    static boolean acceptTerms(Context context) {
        if (!canAcceptTerms(context)) return false;
        admittedUid = pendingTermsUid;
        pendingTermsUid = null;
        return true;
    }

    static String admittedUid(Context context) {
        return admittedUid != null && admittedUid.equals(verifiedUid(context)) ? admittedUid : null;
    }

    static void clear() {
        pendingTermsUid = null;
        admittedUid = null;
    }

    static AuthErrorCode errorCode(Exception error) {
        return error instanceof AuthException ? ((AuthException) error).getCode() : AuthErrorCode.UNKNOWN;
    }

    static int message(Exception error, int fallback) {
        switch (errorCode(error)) {
            case NETWORK: return R.string.auth_connection_error;
            case RATE_LIMITED: return R.string.auth_rate_limit;
            case INVALID_EMAIL: return R.string.auth_invalid_email;
            case REQUIRED_PASSWORD: return R.string.auth_required;
            default: return fallback;
        }
    }

    static void localize(Context context, AuthClient auth) {
        auth.setLanguageCode(context.getResources().getConfiguration().getLocales().get(0).toLanguageTag());
    }
}
