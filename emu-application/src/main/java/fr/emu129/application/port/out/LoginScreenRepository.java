package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.news.LoginBanner;
import fr.emu129.domain.news.LoginNews;

/** Contenu de l'écran de connexion du client : news et encarts du bas, tenus dans la base de sauvegarde. */
public interface LoginScreenRepository {

    /** Les news les plus récentes d'abord, au plus {@code limit}. */
    List<LoginNews> latestNews(int limit);

    /** Les encarts, dans l'ordre d'affichage. */
    List<LoginBanner> banners();
}
