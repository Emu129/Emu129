package fr.emu129.bootstrap.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.OgrineLedger;
import fr.emu129.application.port.out.VipMembershipStore;
import fr.emu129.application.service.account.VipMemberships;
import fr.emu129.application.service.account.ogrine.OgrineAdministration;
import fr.emu129.infrastructure.event.InMemoryEventBus;
import fr.emu129.infrastructure.persistence.JdbcAccountConnectionStore;
import fr.emu129.infrastructure.persistence.JdbcAccountRepository;
import fr.emu129.infrastructure.persistence.JdbcCharacterCountStore;
import fr.emu129.infrastructure.persistence.JdbcItemTemplateRepository;
import fr.emu129.infrastructure.persistence.JdbcOgrineLedger;
import fr.emu129.infrastructure.persistence.JdbcVipMembershipStore;
import fr.emu129.infrastructure.persistence.TransactionalUnitOfWork;

/** Adaptateurs de sortie communs aux deux serveurs. La source de données et Flyway viennent de Spring Boot. */
@Configuration(proxyBeanMethods = false)
class InfrastructureConfiguration {

    @Bean
    TransactionalUnitOfWork unitOfWork(PlatformTransactionManager transactions) {
        return new TransactionalUnitOfWork(new TransactionTemplate(transactions));
    }

    @Bean
    JdbcCharacterCountStore characterCountStore(LoginDatabase login) {
        return new JdbcCharacterCountStore(login.jdbc());
    }

    @Bean
    JdbcAccountConnectionStore accountConnectionStore(LoginDatabase login) {
        return new JdbcAccountConnectionStore(login.jdbc());
    }

    @Bean
    JdbcVipMembershipStore vipMembershipStore(LoginDatabase login) {
        return new JdbcVipMembershipStore(login.jdbc());
    }

    @Bean
    VipMemberships vipMemberships(VipMembershipStore store, AccountRepository accounts, Clock clock) {
        return new VipMemberships(store, accounts, clock);
    }

    @Bean
    JdbcOgrineLedger ogrineLedger(LoginDatabase login) {
        return new JdbcOgrineLedger(login.jdbc());
    }

    /** Les maîtres du jeu donnent des ogrines depuis le site et depuis la console du jeu. */
    @Bean
    OgrineAdministration ogrineAdministration(OgrineLedger ledger, AccountRepository accounts, LoginDatabase login,
                                              Clock clock) {
        return new OgrineAdministration(ledger, accounts, login.unitOfWork(), clock);
    }

    @Bean
    JdbcAccountRepository accountRepository(LoginDatabase login) {
        return new JdbcAccountRepository(login.jdbc());
    }

    @Bean
    InMemoryEventBus eventBus() {
        return new InMemoryEventBus();
    }

    @Bean
    JdbcItemTemplateRepository itemTemplateRepository(WorldDatabase world) {
        return new JdbcItemTemplateRepository(world.jdbc());
    }
}
