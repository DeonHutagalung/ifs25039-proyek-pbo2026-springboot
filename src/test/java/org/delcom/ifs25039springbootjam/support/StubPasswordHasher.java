package org.delcom.ifs25039springbootjam.support;

import org.delcom.ifs25039springbootjam.domain.PasswordHasher;

/** Stub PasswordHasher ringan untuk unit test use case tanpa overhead BCrypt. */
public class StubPasswordHasher implements PasswordHasher {

    @Override
    public String hash(String rawPassword) {
        return "hashed:" + rawPassword;
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return ("hashed:" + rawPassword).equals(passwordHash);
    }
}
