package fr.emu129.domain.fight;

import java.util.Optional;

/**
 * Les effets que le combat sait appliquer, par numéro d'effet du client. Ceux qu'il ne connaît pas (3000 et plus)
 * sont les nôtres : seuls des modules s'en servent, et en donnent le texte.
 */
public sealed interface EffectKind {

    /** Dégâts ; poison s'ils durent. */
    record Damage(Element element) implements EffectKind {
    }

    /** Dégâts dans l'élément où le lanceur est le plus fort : voir {@link #castBy}. */
    record BestElementDamage() implements EffectKind {
    }

    /** Dégâts fixes, une fois dans chaque élément : seules les résistances de la cible les réduisent. */
    record EveryElementDamage() implements EffectKind {
    }

    /** Dégâts fixes dans l'élément où le lanceur est le plus fort : seules les résistances de la cible les réduisent. */
    record FixedDamage(Element element) implements EffectKind {
    }

    /** Le lanceur recule de param1 cases, dos à la case visée. */
    record StepBack() implements EffectKind {
    }

    /**
     * Proie : chaque coup que reçoit la cible fait param1 % de dommages en plus.
     *
     * @param onlyOne le lanceur ne peut pas en marquer une autre avec le même sort tant que celle-ci est debout
     */
    record MarkPrey(boolean onlyOne) implements EffectKind {
    }

    /** L'arme coûte param1 PA de moins, au moins 1. */
    record CheaperWeapon() implements EffectKind {
    }

    /** Le porteur lance de lui-même le sort param1 au rang param2 sur sa case, au début ou à la fin de chaque tour. */
    record EveryTurnSpell(boolean atStart) implements EffectKind {
    }

    /** L'invocation param1 du lanceur, si elle est debout, vient sur la case visée telle qu'elle est. */
    record MoveSummon() implements EffectKind {
    }

    /**
     * Le porteur lance de lui-même le sort param1 au rang param2 sur sa case : tout de suite, au début de ses tours, et
     * quand quelqu'un que le sort touche arrive près de lui. Il ne donne rien à qui a déjà quelque chose de ce sort.
     */
    record Aura() implements EffectKind {
    }

    /** L'invoqué gagne param1 % de sa vie pour chaque niveau de celui qui l'a appelé. */
    record SummonerLife() implements EffectKind {
    }

    /** Dégâts dont le lanceur récupère param3 % en vie ; voir {@link #castBy} pour l'élément. */
    record LeechDamage(Element element) implements EffectKind {
    }

    /** Le lanceur perd param1 % de sa vie maximale. */
    record Exertion() implements EffectKind {
    }

    /** La cible est attirée de param1 cases vers la case visée. */
    record PullToCentre() implements EffectKind {
    }

    /** Les coups de poing du porteur font param1 % de leurs dommages. */
    record StrongFists() implements EffectKind {
    }

    /** Le prochain tour de ce sort est chargé : ses jets font param1 % de dommages en plus. */
    record ChargeSpell() implements EffectKind {
    }

    /** Chaque coup que le porteur donne au contact pendant son tour lui donne param1 dommages jusqu'à la fin de celui-ci. */
    record Rage() implements EffectKind {
    }

    /** Le sort param1 au rang param2 attend sur la zone, couleur param3, et part à la fin du tour du lanceur. */
    record DelayedSpell() implements EffectKind {
    }

    /** Chaque soin que donne le porteur ajoute param1 dommages, à qui il soigne ou à lui-même. */
    record HealingGift(boolean toHealed) implements EffectKind {
    }

    /** Chaque soin que reçoit le porteur lui fait param1 dommages de cet élément, comme un sort de celui qui l'a posé. */
    record HealingBurn(Element element) implements EffectKind {
    }

    /** Les prochains dommages que reçoit la cible ne lui font rien, une fois. */
    record Shelter() implements EffectKind {
    }

    /** À la fin de son tour, le porteur revient sur la case où il se tient maintenant. */
    record ReturnAtTurnEnd() implements EffectKind {
    }

    /** Chacun passe de l'autre côté de la case visée, à la même distance. */
    record Mirror() implements EffectKind {
    }

    /** Mélange au hasard les places des combattants de la zone. */
    record Shuffle() implements EffectKind {
    }

    /** Chaque sort que lance le porteur lui fait tirer une carte, jusqu'à param1 en main. */
    record DrawCards() implements EffectKind {
    }

    /** La cible jette ses cartes. */
    record DiscardCards() implements EffectKind {
    }

    /** Tous les dommages du porteur, une fois calculés, augmentent de param1 %. */
    record FinalDamage() implements EffectKind {
    }

    /** Param1 dommages de plus par invocation du porteur encore debout. */
    record DamagePerSummon() implements EffectKind {
    }

    /** Param1 % de dommages en plus par quart de vie perdu. */
    record DamagePerWound() implements EffectKind {
    }

    /** Vole param1 points de force, d'intelligence, de chance et d'agilité. */
    record StealCharacteristics() implements EffectKind {
    }

    /** Personne ne tacle le porteur. */
    record Untackleable() implements EffectKind {
    }

    /** Dégâts dont le lanceur récupère la moitié en vie. */
    record LifeSteal(Element element) implements EffectKind {
    }

    /** Soins, augmentés par l'intelligence ; soins à chaque tour s'ils durent. */
    record Heal() implements EffectKind {
    }

    /** Soins fixes. */
    record FixedHeal() implements EffectKind {
    }

    /** Vie volée, fixe. */
    record FixedSteal() implements EffectKind {
    }

    /** Dégâts : un pourcentage de la vie du lanceur. */
    record CasterLifeDamage(Element element) implements EffectKind {
    }

    /** Le lanceur donne un pourcentage de sa vie à la cible. */
    record GiveLife() implements EffectKind {
    }

    /** Dégâts au lanceur lui-même. */
    record SelfDamage() implements EffectKind {
    }

    /** Bonus (sign 1) ou malus (sign -1) d'une valeur, pour la durée de l'effet. */
    record Modify(Statistic statistic, int sign) implements EffectKind {
    }

    record RemovePoints(boolean actionPoints, boolean dodgeable) implements EffectKind {
    }

    record StealPoints(boolean actionPoints) implements EffectKind {
    }

    record Armor() implements EffectKind {
    }

    record Reflect() implements EffectKind {
    }

    /** État donné par le troisième paramètre de l'effet. */
    record AddState() implements EffectKind {
    }

    record RemoveState() implements EffectKind {
    }

    record Dispel() implements EffectKind {
    }

    record SkipTurn() implements EffectKind {
    }

    record Kill() implements EffectKind {
    }

    /** Recul de la cible, de param1 cases. */
    record Push() implements EffectKind {
    }

    /** La cible est attirée vers le lanceur, de param1 cases. */
    record Pull() implements EffectKind {
    }

    /** Le lanceur fonce vers la case visée, de param1 cases au plus (Fracas de Groin). */
    record Advance() implements EffectKind {
    }

    /** Le lanceur saute sur la case visée, si elle est libre. */
    record Teleport() implements EffectKind {
    }

    /** Le lanceur et la cible échangent leurs places. */
    record Swap() implements EffectKind {
    }

    /** Invoque le monstre param1 au grade param2 ; une invocation statique ne joue pas. */
    record Summon(boolean playing) implements EffectKind {
    }

    /** Pose un piège : le sort param1 au niveau param2. */
    record Trap() implements EffectKind {
    }

    /** Pose un glyphe : le sort param1 au niveau param2. */
    record Glyph() implements EffectKind {
    }

    record Invisibility() implements EffectKind {
    }

    /** Les ennemis de la zone redeviennent visibles. */
    record Reveal() implements EffectKind {
    }

    /** Copie du lanceur sur la case visée. */
    record Double() implements EffectKind {
    }

    /** Soulever la cible (Pandawa). */
    record Carry() implements EffectKind {
    }

    /** Jeter celui qu'on porte sur la case visée. */
    record Throw() implements EffectKind {
    }

    /** Renvoie les sorts de niveau param2 au plus. */
    record ReflectSpells() implements EffectKind {
    }

    /** Dommages multipliés par param1. */
    record MultiplyDamage() implements EffectKind {
    }

    /** Maîtrise d'arme (165) : les coups du type d'arme param1 font param2 % de dégâts en plus. */
    record WeaponMastery(boolean everyWeapon) implements EffectKind {
    }

    /** Le sort param1 fait param3 dommages de plus. */
    record BoostSpell() implements EffectKind {
    }

    /** Esquive param1 % des coups au contact en reculant de param2 cases. */
    record DodgeHits() implements EffectKind {
    }

    /** Tue la cible et invoque le monstre param1 (grade param2) à sa place. */
    record KillAndSummon() implements EffectKind {
    }

    record Sacrifice() implements EffectKind {
    }

    record Erosion() implements EffectKind {
    }

    /** Vol d'une caractéristique : la cible la perd, le lanceur la gagne, pour la durée de l'effet. */
    record StealStatistic(Statistic statistic, int lossEffectId, int gainEffectId) implements EffectKind {
    }

    /** Chaque param1 PA dépensés par la cible lui font perdre param2 PDV. */
    record ActionPointPoison() implements EffectKind {
    }

    /** Chance d'Ecaflip : param3 % de chances de dommages × param1, sinon soins × param2. */
    record Gamble() implements EffectKind {
    }

    /** Les jets de la cible tombent toujours au maximum (Brokle) ou au minimum (Poisse). */
    record FixedRolls(boolean maximized) implements EffectKind {
    }

    /** Châtiment : dommages reçus changés en bonus de la caractéristique param1, au plus param2, param3 tours. */
    record Punishment() implements EffectKind {
    }

    /** Dommages : param % de la vie qui manque au lanceur, dans cet élément. */
    record MissingLifeDamage(Element element) implements EffectKind {
    }

    /** Punition : des dommages neutres qui dépendent de la vie du lanceur (voir punishmentDamage). */
    record PunishmentDamage() implements EffectKind {
    }

    /** Soin sylvestre : qui frappe la cible est soigné d'une part (param3 %) des dommages faits. */
    record HealOnAttack() implements EffectKind {
    }

    /** Mot Lotof : au début de son tour, la cible lance le sort param1 au niveau param2 sur sa case. */
    record TriggeredSpell() implements EffectKind {
    }

    /** Laisse spirituelle : relève le dernier allié tombé sur la case visée. */
    record Resurrect() implements EffectKind {
    }

    /** Raulebaque : tout le monde retourne sur sa cellule de début de combat. */
    record BackToStart() implements EffectKind {
    }

    /** Peur : pousse le voisin du lanceur jusqu'à la case visée. */
    record PushTowardTarget() implements EffectKind {
    }

    /** Vol de kamas (Arnaque). */
    record StealKamas() implements EffectKind {
    }

    /**
     * Effets connus du client qui ne font rien en combat ici, volontairement : 666 (« pas d'effet
     * supplémentaire »), 333 (couleur, purement visuelle), 201 (objet posé au sol, Grokokoko : pas d'objets au
     * sol en combat), 770 à 775 (confusion) et 284 à 290
     * (modificateurs de sorts), qui ne servent qu'à des sorts inachevés du client (« [wait_mod] », Folie).
     */
    record NoEffect() implements EffectKind {
    }

    /** Apprivoisement de monture : aide à capturer une dragodinde sauvage, et la sienne apprend mieux. */
    record Tame() implements EffectKind {
    }

    /** Capture d'âmes : aide sa pierre à retenir les âmes du groupe vaincu. */
    record CaptureSouls() implements EffectKind {
    }

    /** Change l'apparence de la cible pour l'apparence param3. */
    record Appearance() implements EffectKind {
    }

    /** Les effets qui font perdre de la vie à leur cible tout de suite. */
    default boolean hurts() {
        return this instanceof Damage || this instanceof LifeSteal || this instanceof FixedSteal
                || this instanceof CasterLifeDamage || this instanceof MissingLifeDamage
                || this instanceof PunishmentDamage || this instanceof BestElementDamage
                || this instanceof EveryElementDamage || this instanceof LeechDamage || this instanceof FixedDamage;
    }

    /** Ce que fait cet effet quand il vient d'un lanceur qui a ces caractéristiques. */
    default EffectKind castBy(FighterStats caster) {
        return switch (this) {
            case BestElementDamage _ -> new Damage(Element.bestOf(caster));
            case LeechDamage _ -> new LeechDamage(Element.bestOf(caster));
            case FixedDamage _ -> new FixedDamage(Element.bestOf(caster));
            default -> this;
        };
    }

    static Optional<EffectKind> of(int effectId) {
        return Optional.ofNullable(switch (effectId) {
            case 91 -> new LifeSteal(Element.WATER);
            case 92 -> new LifeSteal(Element.EARTH);
            case 93 -> new LifeSteal(Element.AIR);
            case 94 -> new LifeSteal(Element.FIRE);
            case 95 -> new LifeSteal(Element.NEUTRAL);
            case 96 -> new Damage(Element.WATER);
            case 97 -> new Damage(Element.EARTH);
            case 98 -> new Damage(Element.AIR);
            case 99 -> new Damage(Element.FIRE);
            case 100 -> new Damage(Element.NEUTRAL);
            case 81, 108 -> new Heal();
            case 143 -> new FixedHeal();
            case 82 -> new FixedSteal();
            case 85 -> new CasterLifeDamage(Element.WATER);
            case 86 -> new CasterLifeDamage(Element.EARTH);
            case 87 -> new CasterLifeDamage(Element.AIR);
            case 88 -> new CasterLifeDamage(Element.FIRE);
            case 89 -> new CasterLifeDamage(Element.NEUTRAL);
            case 90 -> new GiveLife();
            case 109 -> new SelfDamage();
            case 101 -> new RemovePoints(true, true);
            case 127 -> new RemovePoints(false, true);
            case 168 -> new RemovePoints(true, false);
            case 169 -> new RemovePoints(false, false);
            case 84 -> new StealPoints(true);
            case 77 -> new StealPoints(false);
            case 105, 265 -> new Armor();
            case 107, 220 -> new Reflect();
            case 950 -> new AddState();
            case 951 -> new RemoveState();
            case 132 -> new Dispel();
            case 140 -> new SkipTurn();
            case 141 -> new Kill();
            case 5 -> new Push();
            case 6 -> new Pull();
            case 2127 -> new Advance();
            case 4 -> new Teleport();
            case 8 -> new Swap();
            case 181 -> new Summon(true);
            case 185 -> new Summon(false);
            case 400 -> new Trap();
            case 401, 402 -> new Glyph();
            case 150 -> new Invisibility();
            case 202 -> new Reveal();
            case 180 -> new Double();
            case 50 -> new Carry();
            case 51 -> new Throw();
            case 106 -> new ReflectSpells();
            case 114 -> new MultiplyDamage();
            case 293 -> new BoostSpell();
            case 165 -> new WeaponMastery(false);
            case 9 -> new DodgeHits();
            case 405 -> new KillAndSummon();
            case 765 -> new Sacrifice();
            case 776 -> new Erosion();
            case 266 -> new StealStatistic(Statistic.CHANCE, 152, 123);
            case 267 -> new StealStatistic(Statistic.VITALITY, 153, 110);
            case 268 -> new StealStatistic(Statistic.AGILITY, 154, 119);
            case 269 -> new StealStatistic(Statistic.INTELLIGENCE, 155, 126);
            case 270 -> new StealStatistic(Statistic.WISDOM, 156, 124);
            case 271 -> new StealStatistic(Statistic.STRENGTH, 157, 118);
            case 320 -> new StealStatistic(Statistic.RANGE, 116, 117);
            case 131 -> new ActionPointPoison();
            case 79 -> new Gamble();
            case 781 -> new FixedRolls(false);
            case 782 -> new FixedRolls(true);
            case 788 -> new Punishment();
            case 149 -> new Appearance();
            default -> lastEffect(effectId);
        });
    }

    private static EffectKind lastEffect(int effectId) {
        return switch (effectId) {
            case 276 -> new MissingLifeDamage(Element.EARTH);
            case 279 -> new MissingLifeDamage(Element.NEUTRAL);
            case 671, 2136 -> new CasterLifeDamage(Element.NEUTRAL);
            case 672 -> new PunishmentDamage();
            case 786 -> new HealOnAttack();
            case 787 -> new TriggeredSpell();
            case 780 -> new Resurrect();
            case 784 -> new BackToStart();
            case 783 -> new PushTowardTarget();
            case 130 -> new StealKamas();
            case 3000 -> new BestElementDamage();
            case 3001 -> new EveryElementDamage();
            case 3002 -> new StepBack();
            case 3003 -> new MarkPrey(true);
            case 3004 -> new MarkPrey(false);
            case 3005 -> new CheaperWeapon();
            case 3006 -> new WeaponMastery(true);
            case 3007 -> new Untackleable();
            case 3008 -> new EveryTurnSpell(false);
            case 3009 -> new EveryTurnSpell(true);
            case 3010 -> new LeechDamage(Element.NEUTRAL);
            case 3011 -> new Exertion();
            case 3012 -> new PullToCentre();
            case 3013 -> new StrongFists();
            case 3014 -> new ChargeSpell();
            case 3015 -> new Rage();
            case 3016 -> new DelayedSpell();
            case 3017 -> new HealingGift(true);
            case 3018 -> new HealingGift(false);
            case 3019 -> new Shelter();
            case 3020 -> new ReturnAtTurnEnd();
            case 3021 -> new Mirror();
            case 3022 -> new DrawCards();
            case 3023 -> new DiscardCards();
            case 3024 -> new FinalDamage();
            case 3025 -> new DamagePerSummon();
            case 3026 -> new DamagePerWound();
            case 3027 -> new StealCharacteristics();
            case 3028 -> new FixedDamage(Element.NEUTRAL);
            case 3029 -> new Shuffle();
            case 3030 -> new HealingBurn(Element.FIRE);
            case 3035 -> new MoveSummon();
            case 3036 -> new Aura();
            case 3037 -> new SummonerLife();
            case 750 -> new CaptureSouls();
            case 751 -> new Tame();
            case 666, 333, 201, 770, 771, 772, 773, 774, 775, 284, 285, 286, 287, 288, 289, 290 ->
                    new NoEffect();
            default -> modifier(effectId);
        };
    }

    /** @return le bonus ou le malus de cet effet ; nul si ce n'en est pas un */
    static EffectKind modifier(int effectId) {
        return switch (effectId) {
            case 111, 120 -> new Modify(Statistic.ACTION_POINTS, 1);
            case 78, 128 -> new Modify(Statistic.MOVEMENT_POINTS, 1);
            case 110, 125 -> new Modify(Statistic.VITALITY, 1);
            case 153 -> new Modify(Statistic.VITALITY, -1);
            case 117 -> new Modify(Statistic.RANGE, 1);
            case 116 -> new Modify(Statistic.RANGE, -1);
            case 112, 121 -> new Modify(Statistic.DAMAGE, 1);
            case 144, 145 -> new Modify(Statistic.DAMAGE, -1);
            case 138 -> new Modify(Statistic.DAMAGE_PERCENT, 1);
            case 186 -> new Modify(Statistic.DAMAGE_PERCENT, -1);
            case 178 -> new Modify(Statistic.HEALS, 1);
            case 179 -> new Modify(Statistic.HEALS, -1);
            case 226 -> new Modify(Statistic.TRAP_DAMAGE_PERCENT, 1);
            case 115 -> new Modify(Statistic.CRITICAL_HITS, 1);
            case 171 -> new Modify(Statistic.CRITICAL_HITS, -1);
            case 118 -> new Modify(Statistic.STRENGTH, 1);
            case 157 -> new Modify(Statistic.STRENGTH, -1);
            case 126 -> new Modify(Statistic.INTELLIGENCE, 1);
            case 155 -> new Modify(Statistic.INTELLIGENCE, -1);
            case 123 -> new Modify(Statistic.CHANCE, 1);
            case 152 -> new Modify(Statistic.CHANCE, -1);
            case 119 -> new Modify(Statistic.AGILITY, 1);
            case 154 -> new Modify(Statistic.AGILITY, -1);
            case 124 -> new Modify(Statistic.WISDOM, 1);
            case 156 -> new Modify(Statistic.WISDOM, -1);
            case 176 -> new Modify(Statistic.PROSPECTION, 1);
            case 177 -> new Modify(Statistic.PROSPECTION, -1);
            case 160 -> new Modify(Statistic.ACTION_POINT_DODGE, 1);
            case 162 -> new Modify(Statistic.ACTION_POINT_DODGE, -1);
            case 161 -> new Modify(Statistic.MOVEMENT_POINT_DODGE, 1);
            case 163 -> new Modify(Statistic.MOVEMENT_POINT_DODGE, -1);
            case 210 -> new Modify(Statistic.EARTH_RESISTANCE_PERCENT, 1);
            case 211 -> new Modify(Statistic.WATER_RESISTANCE_PERCENT, 1);
            case 212 -> new Modify(Statistic.AIR_RESISTANCE_PERCENT, 1);
            case 213 -> new Modify(Statistic.FIRE_RESISTANCE_PERCENT, 1);
            case 214 -> new Modify(Statistic.NEUTRAL_RESISTANCE_PERCENT, 1);
            case 215 -> new Modify(Statistic.EARTH_RESISTANCE_PERCENT, -1);
            case 216 -> new Modify(Statistic.WATER_RESISTANCE_PERCENT, -1);
            case 217 -> new Modify(Statistic.AIR_RESISTANCE_PERCENT, -1);
            case 218 -> new Modify(Statistic.FIRE_RESISTANCE_PERCENT, -1);
            case 219 -> new Modify(Statistic.NEUTRAL_RESISTANCE_PERCENT, -1);
            case 240 -> new Modify(Statistic.EARTH_REDUCTION, 1);
            case 241 -> new Modify(Statistic.WATER_REDUCTION, 1);
            case 242 -> new Modify(Statistic.AIR_REDUCTION, 1);
            case 243 -> new Modify(Statistic.FIRE_REDUCTION, 1);
            case 244 -> new Modify(Statistic.NEUTRAL_REDUCTION, 1);
            case 245 -> new Modify(Statistic.EARTH_REDUCTION, -1);
            case 246 -> new Modify(Statistic.WATER_REDUCTION, -1);
            case 247 -> new Modify(Statistic.AIR_REDUCTION, -1);
            case 248 -> new Modify(Statistic.FIRE_REDUCTION, -1);
            case 249 -> new Modify(Statistic.NEUTRAL_REDUCTION, -1);
            case 182 -> new Modify(Statistic.SUMMONS, 1);
            case 122 -> new Modify(Statistic.CRITICAL_FAILURES, 1);
            case 136 -> new Modify(Statistic.RANGE, 1);
            case 135 -> new Modify(Statistic.RANGE, -1);
            case 142 -> new Modify(Statistic.PHYSICAL_DAMAGE, 1);
            case 183 -> new Modify(Statistic.MAGIC_REDUCTION, 1);
            case 172 -> new Modify(Statistic.MAGIC_REDUCTION, -1);
            case 184 -> new Modify(Statistic.PHYSICAL_REDUCTION, 1);
            case 606 -> new Modify(Statistic.WISDOM, 1);
            case 607 -> new Modify(Statistic.STRENGTH, 1);
            case 608 -> new Modify(Statistic.CHANCE, 1);
            case 609 -> new Modify(Statistic.AGILITY, 1);
            case 610 -> new Modify(Statistic.VITALITY, 1);
            case 611 -> new Modify(Statistic.INTELLIGENCE, 1);
            default -> null;
        };
    }
}
