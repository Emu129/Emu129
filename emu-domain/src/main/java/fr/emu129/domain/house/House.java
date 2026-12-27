package fr.emu129.domain.house;

/**
 * Une maison du monde.
 *
 * @param price prix quand personne ne la possède ; 0 : elle ne se vend pas, tout le monde doit pouvoir y passer
 */
public record House(int id, long price) {

    public House {
        if (id < 0 || price < 0) {
            throw new IllegalArgumentException("Invalid house " + id + " at " + price);
        }
    }
}
