package fr.emu129.bootstrap.web;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Note chaque fichier demandé par le client (lang, données) dans logs/packets.log, avec la réponse :
 * un fichier lang introuvable s'y voit tout de suite.
 */
@Component
class HttpRequestLog extends OncePerRequestFilter {

    private static final Logger PACKETS = LoggerFactory.getLogger("packets");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            chain.doFilter(request, response);
        } finally {
            PACKETS.info("[http] {} {} {} -> {}", request.getRemoteAddr(), request.getMethod(),
                    request.getRequestURI(), response.getStatus());
        }
    }
}
