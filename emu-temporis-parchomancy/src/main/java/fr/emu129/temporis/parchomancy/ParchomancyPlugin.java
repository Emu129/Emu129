package fr.emu129.temporis.parchomancy;

import java.util.Map;
import java.util.stream.Stream;

import fr.emu129.domain.character.PlayerEnteredGame;
import fr.emu129.domain.scene.PlayerEnteredMap;
import fr.emu129.plugin.api.GamePlugin;
import fr.emu129.plugin.api.PluginContext;
import fr.emu129.temporis.common.CosmeticsShop;
import fr.emu129.temporis.common.SeasonChannel;
import fr.emu129.temporis.common.SeasonProgress;
import fr.emu129.temporis.common.SeasonTexts;

/**
 * Parchomancie, la saison Temporis Retro 2. Ses multiplicateurs et l'absence de points de sorts se règlent dans les
 * règles du serveur, comme sur tout autre (voir « Un serveur Temporis » dans README.md).
 */
public final class ParchomancyPlugin implements GamePlugin {

    /** Numéro de la saison dans le client. */
    private static final int EPISODE = 2;
    /** L'état de chaque étage, que la fenêtre de la saison demande. Dofus Retro ignore ce mot. */
    private static final String TOWER = "twr";

    @Override
    public String id() {
        return "parchomancy";
    }

    @Override
    public String description() {
        return "Temporis Retro 2: spells come from scrolls instead of the breed";
    }

    @Override
    public String texts(String file, String language) {
        String written = SeasonTexts.read(ParchomancyPlugin.class, file, language);
        if (!language.equals("fr")) {
            return written;
        }
        return switch (file) {
            case "spells" -> written + ClassSpells.read().texts() + SpellScrolls.read().texts(file);
            case "monsters" -> written + SeasonSummons.read().texts() + TowerBosses.texts();
            default -> written + ChallengeTower.read().texts(file) + SpellScrolls.read().texts(file);
        };
    }

    @Override
    public void install(PluginContext context) {
        SeasonChannel channel = SeasonChannel.open(context, EPISODE, Map.of());
        ClassSpells spells = ClassSpells.read();
        spells.byBreed().forEach(context.spells()::replaceSpellsOf);
        spells.triggered().forEach(context.spells()::add);
        SpellScrolls scrolls = SpellScrolls.read();
        scrolls.install(context);
        LostPages pages = new LostPages(scrolls);
        pages.install(context.monsters(), context.settings());
        pages.price(context.world(), context.settings());
        SeasonSummons.read().monsters().forEach(context.monsters()::add);
        TowerBosses.read(context.settings()).forEach(context.monsters()::add);
        context.monsters().script(Symmetron.MONSTER, new Symmetron());
        context.monsters().script(Behef.MONSTER, new Behef());
        TowerBosses.drop(context.monsters(), context.settings());
        ChallengeTower tower = ChallengeTower.read();
        TowerDoors doors = new TowerDoors(context.storage(), context.players(), context.settings());
        tower.install(context.world(), context.settings(), context.players(), doors,
                player -> scrolls.known(context.spells().spellbookOf(player)));
        tower.drop(context.monsters(), context.settings(), context.players(), doors);

        context.events().subscribe(PlayerEnteredMap.class,
                event -> tower.entered(context.players(), event.character().id(), event.map().id()));

        SeasonRules.install(context);
        CosmeticsShop.open(context);
        context.spells().limitFightsToBar(SpellDecks.CELLS);
        SpellDecks decks = new SpellDecks(channel, context.spells(), context.storage(), spells, scrolls);
        context.events().subscribe(PlayerEnteredGame.class, event -> decks.show(event.character().id()));
        SeasonProgress progress = SeasonProgress.open(channel, context.events(), "TEMPORIS_2_NAME",
                player -> Stream.concat(Stream.of(scrolls.progress(context.spells().spellbookOf(player))),
                        tower.progress(context.players(), doors, player).gauges().stream()).toList());
        channel.receive((character, request) -> {
            if (request.equals(TOWER)) {
                channel.send(character.id(), TOWER + tower.progress(context.players(), doors, character.id()).encode());
            } else if (!progress.received(character.id(), request)) {
                decks.received(character, request);
            }
        });
    }
}
