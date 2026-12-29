package fr.emu129.bootstrap.web.login;

import java.nio.charset.StandardCharsets;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.bootstrap.config.TemporisLang;
import fr.emu129.infrastructure.lang.LangFiles;

/** Les fichiers lang, compilés depuis lang/text ; le reste du dossier passe par les ressources. */
@RestController
class LangController {

    private static final MediaType FLASH = MediaType.parseMediaType("application/x-shockwave-flash");

    private final LangFiles lang;
    private final LangFiles temporis;

    LangController(LangFiles lang, TemporisLang temporis) {
        this.lang = lang;
        this.temporis = temporis.files();
    }

    @GetMapping("/dofus/lang/versions_{language:[a-z]{2}}.txt")
    ResponseEntity<byte[]> versions(@PathVariable String language) {
        return versionsOf(lang, language);
    }

    @GetMapping("/dofus/lang/swf/{name:[A-Za-z]+}_{language:[a-z]{2}}_{version:\\d+}.swf")
    ResponseEntity<byte[]> swf(@PathVariable String name, @PathVariable String language, @PathVariable int version) {
        return swfOf(lang, name, language, version);
    }

    /** La banque que le client Retro lit sur un serveur Temporis. */
    @GetMapping("/dofus/temporis/lang/versions_{language:[a-z]{2}}.txt")
    ResponseEntity<byte[]> temporisVersions(@PathVariable String language) {
        return versionsOf(temporis, language);
    }

    @GetMapping("/dofus/temporis/lang/swf/{name:[A-Za-z]+}_{language:[a-z]{2}}_{version:\\d+}.swf")
    ResponseEntity<byte[]> temporisSwf(@PathVariable String name, @PathVariable String language,
                                       @PathVariable int version) {
        return swfOf(temporis, name, language, version);
    }

    /** Pour notre client : ce que les saisons ajoutent aux textes du jeu. Sans numéro de version, il n'est pas gardé. */
    @GetMapping("/dofus/temporis/lang/swf/season_{language:[a-z]{2}}.swf")
    ResponseEntity<byte[]> seasonSwf(@PathVariable String language) {
        return temporis.additionsSwf(language)
                .map(swf -> ResponseEntity.ok().contentType(FLASH).cacheControl(CacheControl.noStore()).body(swf))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private static ResponseEntity<byte[]> versionsOf(LangFiles bank, String language) {
        return bank.versions(language)
                .map(text -> ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN)
                        .body(text.getBytes(StandardCharsets.ISO_8859_1)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private static ResponseEntity<byte[]> swfOf(LangFiles bank, String name, String language, int version) {
        return bank.swf(name, language, version)
                .map(swf -> ResponseEntity.ok().contentType(FLASH).body(swf))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
