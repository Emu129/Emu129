package fr.emu129.application.service.vitality;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/**
 * Vie des personnages en jeu. Hors combat, elle remonte d'un point toutes les deux secondes debout et toutes
 * les secondes assis, comme en 1.29.1 ; le client fait monter la sienne au même rythme. Le serveur ne compte
 * pas chaque seconde : il fait le point quand il a besoin de la vie et quand le rythme change, et enregistre
 * alors ce qui manque encore.
 */
public final class Lives {

    public static final int STANDING_REGENERATION_MILLIS = 2000;
    public static final int SITTING_REGENERATION_MILLIS = 1000;

    private final CharacterRepository characters;
    private final PresenceRegistry presence;
    private final Clock clock;
    private final Map<CharacterId, Regeneration> regenerations = new ConcurrentHashMap<>();

    public Lives(CharacterRepository characters, PresenceRegistry presence, Clock clock) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Le personnage tel qu'il est maintenant : s'il est en jeu, la vie qu'il a regagnée est comptée. */
    public PlayerCharacter current(PlayerCharacter character) {
        return presence.find(character.id()).map(player -> settle(player).character()).orElse(character);
    }

    /** Assis, la vie remonte deux fois plus vite ; le joueur reçoit le nouveau rythme. */
    public void sit(CharacterId id, boolean sitting) {
        presence.find(id).ifPresent(player -> {
            settle(player);
            int interval = sitting ? SITTING_REGENERATION_MILLIS : STANDING_REGENERATION_MILLIS;
            Regeneration previous = regenerations.put(id, new Regeneration(clock.instant(), interval));
            if (previous == null || previous.intervalMillis() != interval) {
                player.connection().notify(new CharacterNotification.LifeRegenerationChanged(interval));
            }
        });
    }

    /** Se relever : sans effet s'il n'était pas assis. */
    public void stand(CharacterId id) {
        Regeneration regeneration = regenerations.get(id);
        if (regeneration != null && regeneration.intervalMillis() != STANDING_REGENERATION_MILLIS) {
            sit(id, false);
        }
    }

    /**
     * Rend des points de vie, sans dépasser la vie maximale.
     *
     * @return les points vraiment regagnés ; 0 s'il n'est pas en jeu
     */
    public int heal(CharacterId id, int points) {
        if (points <= 0) {
            return 0;
        }
        return presence.find(id).map(player -> {
            OnlinePlayer settled = settle(player);
            int lost = settled.character().lifeLost();
            int gained = Math.min(points, lost);
            if (gained > 0) {
                changeLifeLost(settled, lost - gained);
            }
            return gained;
        }).orElse(0);
    }

    /** Fixe ce qui manque à sa vie (commande des maîtres du jeu) ; la régénération repart de maintenant. */
    public void setLifeLost(CharacterId id, int lifeLost) {
        Optional<OnlinePlayer> player = presence.find(id);
        if (player.isPresent()) {
            OnlinePlayer settled = settle(player.get());
            regenerations.computeIfPresent(id, (key, regeneration) -> regeneration.restartedAt(clock.instant()));
            changeLifeLost(settled, lifeLost);
        } else {
            // Hors du jeu (fin d'un combat quitté, commande d'un maître du jeu) : son repos part de maintenant.
            characters.updateLifeLost(id, lifeLost);
            characters.updateRestStart(id, Optional.of(clock.instant()));
        }
    }

    /**
     * À la déconnexion : la vie regagnée jusque-là est enregistrée, et son repos hors du jeu commence. Parti en plein
     * combat, il ne se repose pas : son repos commencera à la fin du combat.
     */
    public void forget(CharacterId id) {
        presence.find(id).ifPresent(player -> {
            OnlinePlayer settled = settle(player);
            characters.updateRestStart(id, settled.fighting() ? Optional.empty() : Optional.of(clock.instant()));
        });
        regenerations.remove(id);
    }

    /**
     * Le personnage qui revient en jeu, avec la vie regagnée pendant son repos hors du jeu, au rythme d'un joueur
     * debout ; le repos est terminé.
     */
    public static PlayerCharacter rested(CharacterRepository characters, PlayerCharacter character, Instant now) {
        Optional<Instant> since = characters.findRestStart(character.id());
        if (since.isEmpty()) {
            return character;
        }
        characters.updateRestStart(character.id(), Optional.empty());
        long ticks = Duration.between(since.get(), now).toMillis() / STANDING_REGENERATION_MILLIS;
        int gained = (int) Math.clamp(ticks, 0, character.lifeLost());
        if (gained == 0) {
            return character;
        }
        characters.updateLifeLost(character.id(), character.lifeLost() - gained);
        return character.withLifeLost(character.lifeLost() - gained);
    }

    private OnlinePlayer settle(OnlinePlayer player) {
        CharacterId id = player.character().id();
        Instant now = clock.instant();
        Regeneration regeneration = regenerations.computeIfAbsent(id,
                key -> new Regeneration(now, STANDING_REGENERATION_MILLIS));
        int lost = player.character().lifeLost();
        if (lost == 0) {
            // En pleine santé, rien ne s'accumule : la régénération repartira du moment où il perdra de la vie.
            regenerations.put(id, regeneration.restartedAt(now));
            return player;
        }
        long ticks = Duration.between(regeneration.since(), now).toMillis() / regeneration.intervalMillis();
        if (ticks <= 0) {
            return player;
        }
        int gained = (int) Math.min(lost, ticks);
        regenerations.put(id, gained == lost ? regeneration.restartedAt(now) : regeneration.advancedBy(gained));
        return changeLifeLost(player, lost - gained);
    }

    private OnlinePlayer changeLifeLost(OnlinePlayer player, int lifeLost) {
        OnlinePlayer updated = player.withCharacter(player.character().withLifeLost(lifeLost));
        presence.place(updated);
        characters.updateLifeLost(updated.character().id(), lifeLost);
        return updated;
    }

    /** Régénération en cours : depuis quand on compte, et un point toutes les intervalMillis. */
    private record Regeneration(Instant since, int intervalMillis) {

        Regeneration restartedAt(Instant now) {
            return new Regeneration(now, intervalMillis);
        }

        Regeneration advancedBy(int points) {
            return new Regeneration(since.plusMillis((long) points * intervalMillis), intervalMillis);
        }
    }
}
