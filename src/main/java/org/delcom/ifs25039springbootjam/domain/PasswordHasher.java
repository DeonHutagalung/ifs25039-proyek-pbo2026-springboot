package org.delcom.ifs25039springbootjam.domain;

/** Port domain untuk hashing dan verifikasi password tanpa bergantung pada library tertentu. */
public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);
}
