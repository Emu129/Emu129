package fr.emu129.bootstrap.role;

import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

/** Ce que tous les processus ont, quel que soit leur rôle : bases, réglages, journal HTTP. */
@Configuration(proxyBeanMethods = false)
@ComponentScan(basePackages = {"fr.emu129.bootstrap.config", "fr.emu129.bootstrap.web"},
        resourcePattern = "*.class",
        excludeFilters = @ComponentScan.Filter(type = FilterType.CUSTOM, classes = TypeExcludeFilter.class))
class CommonComponents {
}
