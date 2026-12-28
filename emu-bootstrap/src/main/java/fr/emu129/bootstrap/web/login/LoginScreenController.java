package fr.emu129.bootstrap.web.login;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.application.port.out.LoginScreenRepository;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.infrastructure.client.LoginScreenFeeds;

/**
 * News et encarts de l'écran de connexion, tirés de la base (tables login_news et login_banners). Le client
 * Emu129 les demande au serveur de données, à côté des fichiers lang.
 */
@RestController
class LoginScreenController {

    private static final int MAX_NEWS = 20;
    private static final MediaType XML = MediaType.parseMediaType("text/xml;charset=UTF-8");
    private static final MediaType TEXT = MediaType.parseMediaType("text/plain;charset=UTF-8");

    private final LoginScreenRepository loginScreen;
    private final String serverName;

    LoginScreenController(LoginScreenRepository loginScreen, EmuProperties properties) {
        this.loginScreen = loginScreen;
        this.serverName = properties.server().name();
    }

    @GetMapping("/dofus/news.xml")
    ResponseEntity<String> news() {
        return ResponseEntity.ok().contentType(XML)
                .body(LoginScreenFeeds.rss(serverName, loginScreen.latestNews(MAX_NEWS)));
    }

    @GetMapping("/dofus/banners.txt")
    ResponseEntity<String> banners() {
        return ResponseEntity.ok().contentType(TEXT).body(LoginScreenFeeds.banners(loginScreen.banners()));
    }
}
