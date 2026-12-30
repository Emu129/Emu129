package fr.emu129.application.service.bot;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.job.JobSkill;

/** Le travail d'un bot en plein air, par les mêmes voies et aux mêmes règles que celui des joueurs. */
public interface BotLabour {

    /** S'il n'a pas de métier, il en a appris un qui s'exerce sur l'une de ces cartes. */
    void learnTrade(CharacterId bot, Collection<Integer> maps);

    /** Les ressources de sa carte qu'il sait récolter et que personne ne vise, de la plus proche à la plus lointaine. */
    List<Spot> workAround(OnlinePlayer bot);

    /** @return le temps que dure la récolte ; nul si quelqu'un l'a devancé */
    Duration harvest(CharacterId bot, Spot spot);

    /** Une ressource sur une carte. */
    record Spot(int cellId, JobSkill skill) {
    }
}
