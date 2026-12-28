package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.ContactRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.social.ContactKind;
import fr.emu129.domain.social.ContactNote;

/** Listes d'amis et d'ennemis de la sauvegarde. SQL standard : identique sur SQLite et PostgreSQL. */
public final class JdbcContactRepository implements ContactRepository {

    private final JdbcClient jdbc;

    public JdbcContactRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<AccountId> findContacts(AccountId owner, ContactKind kind) {
        return jdbc.sql("""
                SELECT contact_account_id FROM account_contacts
                WHERE account_id = ? AND kind = ? ORDER BY added_at, contact_account_id""")
                .params(owner.value(), kind.name())
                .query((row, rowNumber) -> new AccountId(row.getLong("contact_account_id")))
                .list();
    }

    @Override
    public boolean isContact(AccountId owner, AccountId contact, ContactKind kind) {
        return jdbc.sql("""
                SELECT COUNT(*) FROM account_contacts
                WHERE account_id = ? AND contact_account_id = ? AND kind = ?""")
                .params(owner.value(), contact.value(), kind.name())
                .query(Long.class)
                .single() > 0;
    }

    @Override
    public void add(AccountId owner, AccountId contact, ContactKind kind) {
        jdbc.sql("INSERT INTO account_contacts (account_id, contact_account_id, kind) VALUES (?, ?, ?)")
                .params(owner.value(), contact.value(), kind.name())
                .update();
    }

    @Override
    public ContactNote noteOf(AccountId owner, AccountId contact, ContactKind kind) {
        return jdbc.sql("SELECT note FROM account_contacts WHERE account_id = ? AND contact_account_id = ? AND kind = ?")
                .params(owner.value(), contact.value(), kind.name())
                .query((row, rowNumber) -> ContactNote.written(row.getString("note")))
                .optional().orElse(ContactNote.NONE);
    }

    @Override
    public boolean changeNote(AccountId owner, AccountId contact, ContactKind kind, ContactNote note) {
        return jdbc.sql("""
                UPDATE account_contacts SET note = ?
                WHERE account_id = ? AND contact_account_id = ? AND kind = ?""")
                .params(note.text(), owner.value(), contact.value(), kind.name())
                .update() > 0;
    }

    @Override
    public boolean wantsFriendAlerts(AccountId owner) {
        return jdbc.sql("SELECT COUNT(*) FROM declined_friend_alerts WHERE account_id = ?").param(owner.value())
                .query(Long.class).single() == 0;
    }

    @Override
    public void changeFriendAlerts(AccountId owner, boolean wanted) {
        jdbc.sql("DELETE FROM declined_friend_alerts WHERE account_id = ?").param(owner.value()).update();
        if (!wanted) {
            jdbc.sql("INSERT INTO declined_friend_alerts (account_id) VALUES (?)").param(owner.value()).update();
        }
    }

    @Override
    public boolean remove(AccountId owner, AccountId contact, ContactKind kind) {
        return jdbc.sql("DELETE FROM account_contacts WHERE account_id = ? AND contact_account_id = ? AND kind = ?")
                .params(owner.value(), contact.value(), kind.name())
                .update() > 0;
    }
}
