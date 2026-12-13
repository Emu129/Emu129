package fr.emu129.infrastructure.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.domain.account.PasswordHash;

public final class BcryptPasswordHasher implements PasswordHasher {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public PasswordHash hash(String plainPassword) {
        return new PasswordHash(encoder.encode(plainPassword));
    }

    @Override
    public boolean matches(String plainPassword, PasswordHash hash) {
        return plainPassword != null && encoder.matches(plainPassword, hash.value());
    }
}
