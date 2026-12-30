package fr.emu129.bootstrap.config;

import java.util.Arrays;
import java.util.stream.Collectors;

import org.springframework.core.env.Environment;

/**
 * Une base de sauvegarde et comment s'y connecter.
 *
 * @param url adresse JDBC complète ; sur PostgreSQL, {@code currentSchema} dit quel schéma
 */
record SaveLocation(String url, String username, String password) {

    private static final String POSTGRESQL_PREFIX = "jdbc:postgresql:";
    private static final String SQLITE_PREFIX = "jdbc:sqlite:";
    private static final String SCHEMA_PARAMETER = "currentSchema=";
    /** Sans eux, SQLite ignore les clés étrangères et refuse un écrivain au lieu de le faire attendre. */
    private static final String SQLITE_PARAMETERS = "?foreign_keys=true&transaction_mode=IMMEDIATE&busy_timeout=10000";

    /** Celle de {@code spring.datasource}. */
    static SaveLocation main(Environment environment) {
        return new SaveLocation(environment.getProperty("spring.datasource.url", ""),
                environment.getProperty("spring.datasource.username", ""),
                environment.getProperty("spring.datasource.password", ""));
    }

    /** La base des comptes : la sauvegarde de ce processus, sauf quand les réglages en donnent une autre. */
    static SaveLocation accounts(EmuProperties.LoginDatabase database, SaveLocation save) {
        return database.url().isBlank() ? save
                : new SaveLocation(database.url(), database.username(), database.password());
    }

    /** Les tables communes de cette base : dans leur propre schéma, ou avec le reste quand il n'y en a pas (SQLite). */
    SaveLocation common(String schema) {
        return isPostgreSql() ? inSchema(schema) : this;
    }

    /** Une autre base ; sans nom d'utilisateur, celui de cette base-ci sert aussi pour elle. */
    SaveLocation elsewhere(String otherUrl, String otherUsername, String otherPassword) {
        String complete = otherUrl.startsWith(SQLITE_PREFIX) && !otherUrl.contains("?")
                ? otherUrl + SQLITE_PARAMETERS : otherUrl;
        return otherUsername.isEmpty()
                ? new SaveLocation(complete, username, password)
                : new SaveLocation(complete, otherUsername, otherPassword);
    }

    /** Un autre schéma de la même base PostgreSQL. */
    SaveLocation inSchema(String schema) {
        if (!isPostgreSql()) {
            throw new IllegalStateException("A save schema needs PostgreSQL, not " + url);
        }
        String others = Arrays.stream(parameters().split("&"))
                .filter(parameter -> !parameter.isEmpty() && !parameter.startsWith(SCHEMA_PARAMETER))
                .map(parameter -> "&" + parameter).collect(Collectors.joining());
        return new SaveLocation(address() + "?" + SCHEMA_PARAMETER + schema + others, username, password);
    }

    boolean isPostgreSql() {
        return url.startsWith(POSTGRESQL_PREFIX);
    }

    /** Schéma demandé dans l'adresse ; vide pour celui par défaut. */
    String schema() {
        return Arrays.stream(parameters().split("&")).filter(parameter -> parameter.startsWith(SCHEMA_PARAMETER))
                .map(parameter -> parameter.substring(SCHEMA_PARAMETER.length())).findFirst().orElse("");
    }

    /** Vrai si les deux adresses mènent aux mêmes tables. */
    boolean isSameAs(SaveLocation other) {
        return address().equals(other.address()) && schema().equals(other.schema());
    }

    private String address() {
        return url.split("\\?", 2)[0];
    }

    private String parameters() {
        String[] parts = url.split("\\?", 2);
        return parts.length == 1 ? "" : parts[1];
    }

    @Override
    public String toString() {
        return address() + (schema().isEmpty() ? "" : " (schema " + schema() + ")");
    }
}
