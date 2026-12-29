package fr.emu129.application.port.in.community;

/**
 * Un personnage tel que le site le nomme.
 *
 * @param guild   sa guilde, ou null
 * @param profile sa page publique existe : son joueur ne l'a pas masquée
 */
public record CharacterView(String name, int breed, int gender, int level, GuildLink guild, boolean profile) {

    public record GuildLink(long id, String name) {
    }
}
