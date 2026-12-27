package fr.emu129.network.game;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.in.guild.GuildMemberSheet;
import fr.emu129.application.port.in.guild.GuildRequestedLook;
import fr.emu129.application.port.in.guild.GuildSheet;
import fr.emu129.application.port.in.guild.GuildUseCase;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildRights;

/** Aucune guilde : pour les tests qui n'en parlent pas. */
class NoGuilds implements GuildUseCase {

    @Override
    public boolean openCreation(CharacterId characterId, int cellId) {
        return false;
    }

    @Override
    public Creation create(CharacterId characterId, GuildRequestedLook look) {
        return Creation.NOT_CREATING;
    }

    @Override
    public void cancelCreation(CharacterId characterId) {
    }

    @Override
    public Optional<GuildSheet> guildOf(CharacterId characterId) {
        return Optional.empty();
    }

    @Override
    public List<GuildMemberSheet> membersFor(CharacterId characterId) {
        return List.of();
    }

    @Override
    public Invitation invite(CharacterId inviterId, String invitedName) {
        return Invitation.NOT_ALLOWED;
    }

    @Override
    public void acceptInvitation(CharacterId invitedId) {
    }

    @Override
    public void refuseInvitation(CharacterId characterId) {
    }

    @Override
    public Departure dismiss(CharacterId authorId, String memberName) {
        return new Departure(Departure.Outcome.NOT_A_MEMBER, "", memberName);
    }

    @Override
    public void changeMember(CharacterId authorId, CharacterId memberId, int rank, int experiencePercent,
                             GuildRights rights) {
    }

    @Override
    public boolean writeNote(CharacterId authorId, String text) {
        return false;
    }

    @Override
    public boolean writeInformation(CharacterId authorId, String text) {
        return false;
    }

    @Override
    public void renameRanks(CharacterId authorId, Map<Integer, String> names) {
    }

    @Override
    public void resetRankNames(CharacterId authorId) {
    }

    @Override
    public boolean improve(CharacterId authorId, GuildCharacteristic characteristic) {
        return false;
    }

    @Override
    public boolean improveSpell(CharacterId authorId, int spellId) {
        return false;
    }

    @Override
    public void leaveGame(CharacterId characterId) {
    }
}
