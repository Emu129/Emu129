/**
 * L'intelligence des monstres en combat, en quatre couches qui ne dépendent que de celles du dessous :
 * <ol>
 *     <li>{@code core} : ce que le monstre perçoit du combat (alliés, ennemis, cases atteignables, distances de
 *     marche) et les gestes de base (lancer un sort, marcher, tenter d'échapper au tacle) ;</li>
 *     <li>{@code action} : une action élémentaire (frapper, soigner, s'approcher, fuir…) qui réussit ou non ;</li>
 *     <li>{@code behavior} : un comportement, suite ordonnée d'actions jouée jusqu'à ce qu'aucune ne serve plus
 *     (mêlée, distance, soutien, invocateur, frappe puis fuit, fuyard, glouton,
 *     prédateur, passeur) ;</li>
 *     <li>{@code selection} : le groupe de comportements d'un monstre et le choix de celui à jouer ce tour-ci
 *     selon la situation (fuyard sous la moitié de sa vie, soutien quand un allié est blessé…).</li>
 * </ol>
 * {@link fr.emu129.domain.ai.MonsterAi} réunit le tout pour jouer le tour d'un monstre.
 */
package fr.emu129.domain.ai;
