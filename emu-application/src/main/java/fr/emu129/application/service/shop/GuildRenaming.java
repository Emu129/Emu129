package fr.emu129.application.service.shop;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.guild.AdministerGuildsUseCase;
import fr.emu129.application.port.in.guild.AdministerGuildsUseCase.GuildFile;
import fr.emu129.application.port.in.shop.GuildRenamingUseCase;
import fr.emu129.application.port.in.shop.ShopReceipt;
import fr.emu129.application.port.in.shop.ShopReceipt.Outcome;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.service.account.ogrine.OgrineTill;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.ogrine.OgrineReason;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildName;

/** Vend au meneur un nouveau nom pour sa guilde. Les membres en jeu le voient aussitôt : personne n'a à se déconnecter. */
public final class GuildRenaming implements GuildRenamingUseCase {

    private final CharacterRepository characters;
    private final AdministerGuildsUseCase guilds;
    private final OgrineTill till;
    private final long price;

    /** @param price en ogrines ; 0 : pas en vente */
    public GuildRenaming(CharacterRepository characters, AdministerGuildsUseCase guilds, OgrineTill till, long price) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.till = Objects.requireNonNull(till, "till");
        this.price = price;
    }

    @Override
    public Optional<Offer> offerTo(AccountId accountId) {
        if (price <= 0) {
            return Optional.empty();
        }
        List<LedGuild> led = characters.findByAccount(accountId).stream()
                .flatMap(character -> ledBy(character.id()).stream()
                        .map(guild -> new LedGuild(guild.name().value(), character.name().value()))).toList();
        return Optional.of(new Offer(price, led));
    }

    /** Un achat à la fois : deux guildes ne prennent pas le même nom au même instant. */
    @Override
    public synchronized ShopReceipt rename(AccountId accountId, String leader, String newName) {
        return new ShopReceipt(outcome(accountId, leader, newName), till.balance(accountId));
    }

    private Outcome outcome(AccountId accountId, String leader, String newName) {
        if (price <= 0) {
            return Outcome.NOT_FOR_SALE;
        }
        Optional<PlayerCharacter> character = characters.findByAccount(accountId).stream()
                .filter(owned -> owned.name().value().equalsIgnoreCase(leader)).findFirst();
        if (character.isEmpty()) {
            return Outcome.CHARACTER_NOT_FOUND;
        }
        Optional<Guild> led = ledBy(character.get().id());
        if (led.isEmpty()) {
            return Outcome.NOT_GUILD_LEADER;
        }
        if (GuildName.parse(newName).isEmpty()) {
            return Outcome.INVALID_NAME;
        }
        Guild guild = led.get();
        boolean taken = guilds.findByName(newName).filter(other -> !other.guild().id().equals(guild.id())).isPresent();
        if (taken || guild.name().value().equals(newName)) {
            return Outcome.NAME_TAKEN;
        }
        boolean paid = till.sell(accountId, price, OgrineReason.CHARACTER_SERVICE,
                "Nom de guilde, " + guild.name().value() + " devient " + newName, () -> apply(guild, newName));
        return paid ? Outcome.DONE : Outcome.NOT_ENOUGH_OGRINES;
    }

    /** Une guilde fondée ou dissoute entre-temps fait échouer la livraison : la caisse rend alors les ogrines. */
    private void apply(Guild guild, String newName) {
        AdministerGuildsUseCase.Outcome outcome = guilds.rename(guild.id(), newName);
        if (outcome != AdministerGuildsUseCase.Outcome.DONE) {
            throw new IllegalStateException("Guild " + guild.id().value() + " not renamed: " + outcome);
        }
    }

    private Optional<Guild> ledBy(CharacterId characterId) {
        return guilds.guildOf(characterId)
                .filter(file -> file.members().stream()
                        .anyMatch(sheet -> sheet.member().isLeader() && sheet.member().id().equals(characterId)))
                .map(GuildFile::guild);
    }
}
