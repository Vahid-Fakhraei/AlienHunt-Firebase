package io.github.alienhunt.auth;

/** An immutable snapshot of the signed-in account. Email may be null for other providers. */
public final class AuthUser {
    private final String uid;
    private final String email;
    private final boolean emailVerified;

    AuthUser(String uid, String email, boolean emailVerified) {
        this.uid = uid;
        this.email = email;
        this.emailVerified = emailVerified;
    }

    public String getUid() { return uid; }
    public String getEmail() { return email; }
    public boolean isEmailVerified() { return emailVerified; }
}
