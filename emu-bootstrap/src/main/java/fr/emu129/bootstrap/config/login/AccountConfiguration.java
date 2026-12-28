package fr.emu129.bootstrap.config.login;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.out.AccountDisconnector;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.GameTicketIssuer;
import fr.emu129.application.port.out.LoginTokenStore;
import fr.emu129.application.port.out.PasswordHasher;
import fr.emu129.application.port.out.RememberedLoginStore;
import fr.emu129.application.service.account.AdministerAccountsService;
import fr.emu129.application.service.account.AuthenticateAccountService;
import fr.emu129.application.service.account.IssueGameTicketService;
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
    ManageOwnAccountService manageOwnAccountService(AccountRepository accounts, CharacterRepository characters,
                                                    PasswordHasher hasher, RememberedLoginStore rememberedLogins) {
        return new ManageOwnAccountService(accounts, characters, hasher, rememberedLogins);
    }

    @Bean
    AdministerAccountsService administerAccountsService(AccountRepository accounts, CharacterRepository characters,
                                                        PasswordHasher hasher, AccountDisconnector disconnector,
                                                        RememberedLoginStore rememberedLogins) {
        return new AdministerAccountsService(accounts, characters, hasher, disconnector, rememberedLogins);
    }

    @Bean
    IssueGameTicketService issueGameTicketService(GameTicketIssuer tickets) {
        return new IssueGameTicketService(tickets);
    }

    @Bean
    LoginTokenService loginTokenService(LoginTokenStore tokens, AccountRepository accounts,
                                        DomainEventPublisher events) {
        return new LoginTokenService(tokens, accounts, events);
    }

    @Bean
    RememberedLoginService rememberedLoginService(LoginTokenService loginTokens, RememberedLoginStore logins,
                                                  AccountRepository accounts, Clock clock) {
        return new RememberedLoginService(loginTokens, logins, accounts, clock);
    }
}
