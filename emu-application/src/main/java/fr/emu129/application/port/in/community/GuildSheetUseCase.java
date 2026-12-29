package fr.emu129.application.port.in.community;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.guild.GuildEmblem;

/**
 * La page publique d'une guilde. Ses textes internes, ses droits, ses percepteurs et les comptes de ses membres n'y sont
 * pas.
 */
public interface GuildSheetUseCase {

    /** Vide si la guilde n'existe pas, n'existe plus, ou n'a personne que le site montre. */
    Optional<GuildSheet> guild(long id);

    /** @param members le meneur, puis les autres du plus expérimenté au moins expérimenté */
    record GuildSheet(long id, String name, GuildEmblem emblem, int level, long experience, List<Member> members) {
        public GuildSheet {
            members = List.copyOf(members);
        }
    }

    /** @param rank numéro de son rang dans le client, 1 pour le meneur */
    record Member(int rank, CharacterView character) {
    }
}
