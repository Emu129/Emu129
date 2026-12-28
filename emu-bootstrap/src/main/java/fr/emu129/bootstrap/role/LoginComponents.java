package fr.emu129.bootstrap.role;

import org.springframework.boot.context.TypeExcludeFilter;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.FilterType;

/** Les paquets du serveur de connexion et du site. */
@Configuration(proxyBeanMethods = false)
@Conditional(OnRole.Login.class)
@ComponentScan(basePackages = {
        "fr.emu129.bootstrap.config.login",
        "fr.emu129.bootstrap.startup.login",
        "fr.emu129.bootstrap.web.login"
    },
        excludeFilters = @ComponentScan.Filter(type = FilterType.CUSTOM, classes = TypeExcludeFilter.class))
class LoginComponents {
}
