package fr.emu129.bootstrap.web.login;

import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import fr.emu129.infrastructure.lang.LangFiles;

/** Les fichiers lang, compilés depuis lang/text ; le reste du dossier passe par les ressources. */
@RestController
class LangController {

    private static final MediaType FLASH = MediaType.parseMediaType("application/x-shockwave-flash");

    private final LangFiles lang;

    LangController(LangFiles lang) {
        this.lang = lang;
    }

    @GetMapping("/dofus/lang/versions_{language:[a-z]{2}}.txt")
    ResponseEntity<byte[]> versions(@PathVariable String language) {
        return lang.versions(language)
                .map(text -> ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN)
                        .body(text.getBytes(StandardCharsets.ISO_8859_1)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/dofus/lang/swf/{name:[A-Za-z]+}_{language:[a-z]{2}}_{version:\\d+}.swf")
    ResponseEntity<byte[]> swf(@PathVariable String name, @PathVariable String language, @PathVariable int version) {
        return lang.swf(name, language, version)
                .map(swf -> ResponseEntity.ok().contentType(FLASH).body(swf))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
