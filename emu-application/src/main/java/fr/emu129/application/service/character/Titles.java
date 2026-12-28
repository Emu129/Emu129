package fr.emu129.application.service.character;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;

import fr.emu129.application.port.in.character.ChooseTitleUseCase;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TitleCatalog;
import fr.emu129.application.port.out.TitleRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.character.TitleTemplate;

/**
 * Titres et nom des personnages : ce qui s'affiche au-dessus d'eux sur la carte. Chaque changement est
 * enregistré, puis montré tout de suite à la carte si le personnage est en jeu (hors combat ; il réapparaît avec
 * à la fin du combat).
 */
public final class Titles implements ChooseTitleUseCase {

    private final TitleCatalog catalog;
    private final TitleRepository titles;
    private final CharacterRepository characters;
    private final PresenceRegistry presence;
    private volatile Function<CharacterId, Optional<Title>> gear = characterId -> Optional.empty();

    public Titles(TitleCatalog catalog, TitleRepository titles, CharacterRepository characters,
                  PresenceRegistry presence) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.titles = Objects.requireNonNull(titles, "titles");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    /** @param shownByGear le titre qu'affiche un objet porté : il passe devant celui que le joueur a choisi */
    public void showGearWith(Function<CharacterId, Optional<Title>> shownByGear) {
        this.gear = Objects.requireNonNull(shownByGear, "shownByGear");
    }

    /** Le titre que tous voient : celui d'un objet porté, sinon celui qu'il a choisi. */
    public Optional<Title> shown(CharacterId characterId) {
        return gear.apply(characterId).or(() -> worn(characterId));
    }

    /** Son équipement a changé, et peut-être le titre qu'il affiche. */
    public void gearChanged(CharacterId characterId) {
        Optional<Title> title = shown(characterId);
        presence.find(characterId).filter(player -> !player.title().equals(title))
                .ifPresent(player -> redraw(player.titled(title)));
    }

    public List<TitleTemplate> catalog() {
        return catalog.all();
    }

    public Optional<TitleTemplate> template(int id) {
        return catalog.find(id);
    }

    @Override
    public List<Title> owned(CharacterId characterId) {
        return titles.owned(characterId);
    }

    @Override
    public Optional<Title> worn(CharacterId characterId) {
        return titles.worn(characterId);
    }

    /** Donne un titre du client au personnage, qui le porte aussitôt. */
    public void grant(CharacterId characterId, Title title) {
        titles.grantAndWear(characterId, title);
        show(characterId, Optional.of(title));
    }

    /** Donne un titre au personnage, sans changer celui qu'il porte. */
    public void earn(CharacterId characterId, Title title) {
        if (owned(characterId).stream().noneMatch(owned -> owned.id() == title.id())) {
            Optional<Integer> worn = worn(characterId).map(Title::id);
            titles.grantAndWear(characterId, title);
            titles.wear(characterId, worn);
        }
    }

    /**
     * Lui fait porter un de ses titres, ou plus aucun si vide.
     *
     * @return vide s'il ne possède pas ce titre ; sinon le titre porté désormais
     */
    public Optional<Optional<Title>> wear(CharacterId characterId, Optional<Integer> titleId) {
        Optional<Title> wanted = titleId.flatMap(id -> owned(characterId).stream()
                .filter(title -> title.id() == id).findFirst());
        if (titleId.isPresent() && wanted.isEmpty()) {
            return Optional.empty();
        }
        titles.wear(characterId, titleId);
        show(characterId, wanted);
        return Optional.of(wanted);
    }

    @Override
    public boolean choose(CharacterId characterId, OptionalInt titleId) {
        Optional<Integer> wanted = titleId.isPresent() ? Optional.of(titleId.getAsInt()) : Optional.empty();
        return wear(characterId, wanted).isPresent();
    }

    /** @return faux s'il ne possédait pas ce titre */
    public boolean revoke(CharacterId characterId, int titleId) {
        boolean wasWorn = worn(characterId).filter(title -> title.id() == titleId).isPresent();
        if (!titles.revoke(characterId, titleId)) {
            return false;
        }
        if (wasWorn) {
            show(characterId, Optional.empty());
        }
        return true;
    }

    /**
     * Renomme un personnage, sans les règles des noms du jeu (un maître du jeu peut se nommer « [Admin]Bou-Tal ») :
     * voir {@link CharacterName#parseStaffName}. En jeu, son client le recharge aussitôt pour afficher le nouveau
     * nom partout.
     *
     * @return le résultat, ou la raison du refus
     */
    public Rename rename(PlayerCharacter character, String wanted) {
        Optional<CharacterName> name = CharacterName.parseStaffName(wanted);
        if (name.isEmpty()) {
            return new Rename.Invalid();
        }
        boolean sameCharacter = character.name().value().equalsIgnoreCase(name.get().value());
        if (!sameCharacter && characters.existsByName(name.get())) {
            return new Rename.Taken(name.get());
        }
        Optional<OnlinePlayer> online = presence.find(character.id());
        if (online.isPresent() && online.get().fighting()) {
            return new Rename.Fighting();
        }
        characters.updateName(character.id(), name.get());
        online.ifPresent(player -> {
            redraw(player.withCharacter(player.character().renamed(name.get())));
            player.connection().notify(new MapNotification.CharacterReloaded());
        });
        return new Rename.Renamed(character.name(), name.get(), online.isPresent());
    }

    private void show(CharacterId characterId, Optional<Title> title) {
        presence.find(characterId).ifPresent(player -> redraw(player.titled(gear.apply(characterId).or(() -> title))));
    }

    private void redraw(OnlinePlayer changed) {
        presence.place(changed);
        if (!changed.fighting()) {
            GameNotification notification = new MapNotification.PlayerRedrawn(changed.toActor());
            presence.playersOn(changed.mapId()).forEach(player -> player.connection().notify(notification));
        }
    }

    /** Issue d'un renommage. */
    public sealed interface Rename {

        /** @param online en jeu : la carte et son propre client le voient déjà sous son nouveau nom */
        record Renamed(CharacterName before, CharacterName after, boolean online) implements Rename {
        }

        /** Trop court, trop long, ou avec un espace ou un séparateur des paquets. */
        record Invalid() implements Rename {
        }

        record Taken(CharacterName name) implements Rename {
        }

        record Fighting() implements Rename {
        }
    }
}
