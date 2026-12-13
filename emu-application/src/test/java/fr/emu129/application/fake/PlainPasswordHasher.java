package fr.emu129.application.fake;

import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.domain.account.PasswordHash;

/** Pour les tests seulement : « l'empreinte » est le mot de passe préfixé. */
public final class PlainPasswordHasher implements PasswordHasher {

    @Override
    public PasswordHash hash(String plainPassword) {
        return new PasswordHash("plain:" + plainPassword);
    }

    @Override
    public boolean matches(String plainPassword, PasswordHash hash) {
        return hash.value().equals("plain:" + plainPassword);
    }
}
