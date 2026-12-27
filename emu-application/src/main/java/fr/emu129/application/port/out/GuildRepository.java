package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;

/** Les guildes et leurs membres, dans la sauvegarde. Un personnage a une guilde au plus. */
public interface GuildRepository {

    Optional<Guild> find(GuildId id);

    /** Toutes les guildes, dans l'ordre de leur création. */
    List<Guild> findAll();

    /** Sans tenir compte des majuscules. */
    Optional<Guild> findByName(String name);

    Optional<GuildId> guildOf(CharacterId characterId);

    /** Ses membres, par numéro de personnage. */
    List<GuildMember> members(GuildId id);

    boolean isEmblemUsed(GuildEmblem emblem);

    /** Crée une guilde sans membre ; l'appelant a vérifié que son nom et son blason sont libres. */
    Guild add(GuildName name, GuildEmblem emblem);

    /** Enregistre tout ce qui change dans une guilde, sauf ses membres. */
    void update(Guild guild);

    void remove(GuildId id);

    /** Efface les guildes que la suppression de leurs personnages a laissées sans membre. */
    void removeEmpty();

    void addMember(GuildId id, GuildMember member);

    void updateMember(GuildMember member);

    void removeMember(CharacterId characterId);
}
