package fr.emu129.bootstrap.startup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import fr.emu129.application.port.in.account.NewAccountCommand;
import fr.emu129.application.port.in.account.ProvisionDefaultAccountUseCase;
import fr.emu129.bootstrap.config.EmuProperties;

/** Crée le compte par défaut au premier lancement, pour ne jamais rester bloqué à l'écran de connexion. */
@Component
class DefaultAccountProvisioner implements SmartInitializingSingleton {

    private static final Logger LOGGER = LoggerFactory.getLogger(DefaultAccountProvisioner.class);

    private final ProvisionDefaultAccountUseCase provisionDefaultAccount;
    private final EmuProperties.DefaultAccount account;

    DefaultAccountProvisioner(ProvisionDefaultAccountUseCase provisionDefaultAccount, EmuProperties properties) {
        this.provisionDefaultAccount = provisionDefaultAccount;
        this.account = properties.defaultAccount();
    }

    @Override
    public void afterSingletonsInstantiated() {
        boolean created = provisionDefaultAccount.provisionIfEmpty(new NewAccountCommand(account.username(),
                account.password(), account.nickname(), account.secretQuestion(), account.secretAnswer(),
                account.gameMasterLevel()));
        if (created) {
            LOGGER.info("Default account created: {} / {}", account.username(), account.password());
        }
    }
}
