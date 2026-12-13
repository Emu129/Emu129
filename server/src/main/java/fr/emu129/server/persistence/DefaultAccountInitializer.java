package fr.emu129.server.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import fr.emu129.core.account.AccountRepository;
import fr.emu129.server.config.EmuProperties;

/** Crée le compte par défaut au premier lancement, pour ne jamais rester bloqué à l'écran de connexion. */
@Component
public class DefaultAccountInitializer implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(DefaultAccountInitializer.class);

    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final EmuProperties props;

    public DefaultAccountInitializer(AccountRepository accounts, PasswordEncoder encoder, EmuProperties props) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.props = props;
    }

    @Override
    public void afterSingletonsInstantiated() {
        if (accounts.count() > 0) {
            return;
        }
        EmuProperties.DefaultAccount d = props.defaultAccount();
        accounts.create(d.username(), encoder.encode(d.password()), d.nickname(),
                d.secretQuestion(), d.secretAnswer(), d.gmLevel());
        log.info("Compte créé : {} / {} (modifiable dans application.yml avant le premier lancement)",
                d.username(), d.password());
    }
}
