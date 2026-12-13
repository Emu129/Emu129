package fr.emu129.application.port.out;

import fr.emu129.domain.account.PasswordHash;

public interface PasswordHasher {

    PasswordHash hash(String plainPassword);

    boolean matches(String plainPassword, PasswordHash hash);
}
