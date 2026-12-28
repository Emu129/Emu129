package fr.emu129.bootstrap.role;

import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

/** Les paquets du serveur de jeu. */
@Configuration(proxyBeanMethods = false)
@Conditional(OnRole.Game.class)
@ComponentScan(basePackages = {
        "fr.emu129.bootstrap.config.game",
        "fr.emu129.bootstrap.startup.game",
        "fr.emu129.bootstrap.web.game",
        "fr.emu129.bootstrap.world"
    },
        excludeFilters = @ComponentScan.Filter(type = FilterType.CUSTOM, classes = TypeExcludeFilter.class))
class GameComponents {
}
