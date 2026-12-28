package fr.emu129.bootstrap.config.login;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AccountDisconnector;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.GameServers;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.LoginTokenStore;
import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.application.port.out.RememberedLoginStore;
import fr.emu129.application.service.account.AdministerAccountsService;
import fr.emu129.application.service.account.AuthenticateAccountService;
import fr.emu129.application.service.account.LoginTokenService;
import fr.emu129.application.service.account.ManageOwnAccountService;
import fr.emu129.application.service.account.ProvisionDefaultAccountService;
import fr.emu129.application.service.account.RememberedLoginService;

/** Les comptes : tout ce dont le serveur de connexion et le site ont besoin. */
@Configuration(proxyBeanMethods = false)
class AccountConfiguration {

    @Bean
    AuthenticateAccountService authenticateAccountService(AccountRepository accounts, PasswordHasher hasher,
                                                          DomainEventPublisher events) {
        return new AuthenticateAccountService(accounts, hasher, events);
    }

    @Bean
    ProvisionDefaultAccountService provisionDefaultAccountService(AccountRepository accounts, PasswordHasher hasher) {
        return new ProvisionDefaultAccountService(accounts, hasher);
    }

    @Bean
    ManageOwnAccountService manageOwnAccountService(AccountRepository accounts, GameServers gameServers,
                                                    PasswordHasher hasher, RememberedLoginStore rememberedLogins) {
        return new ManageOwnAccountService(accounts, gameServers, hasher, rememberedLogins);
    }

    @Bean
    AdministerAccountsService administerAccountsService(AccountRepository accounts, GameServers gameServers,
                                                        PasswordHasher hasher, AccountDisconnector disconnector,
                                                        RememberedLoginStore rememberedLogins) {
        return new AdministerAccountsService(accounts, gameServers, hasher, disconnector, rememberedLogins);
    }

    @Bean
    LoginTokenService loginTokenService(LoginTokenStore tokens, AccountRepository accounts,
                                        DomainEventPublisher events, RememberedLoginStore logins, Clock clock) {
        return new LoginTokenService(tokens, accounts, events, logins, clock);
    }

    @Bean
    RememberedLoginService rememberedLoginService(LoginTokenService loginTokens, RememberedLoginStore logins,
                                                  AccountRepository accounts, Clock clock) {
        return new RememberedLoginService(loginTokens, logins, accounts, clock);
    }
}
