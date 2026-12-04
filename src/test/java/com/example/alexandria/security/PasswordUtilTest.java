package com.example.alexandria.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordUtilTest {
    private static final String PASSWORD = "correct horse";

    private final String hash = PasswordUtil.hashPassword(PASSWORD);

    @Test
    void hashPasswordDoesNotReturnPlainPassword() {
        assertThat(hash).isNotEqualTo(PASSWORD);
    }

    @Test
    void checkPasswordAcceptsMatchingPassword() {
        assertThat(PasswordUtil.checkPassword(PASSWORD, hash)).isTrue();
    }

    @Test
    void checkPasswordRejectsWrongPassword() {
        assertThat(PasswordUtil.checkPassword("wrong", hash)).isFalse();
    }
}
