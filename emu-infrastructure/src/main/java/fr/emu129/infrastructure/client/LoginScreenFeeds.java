package fr.emu129.infrastructure.client;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import fr.emu129.domain.news.LoginBanner;
import fr.emu129.domain.news.LoginNews;

/**
 * Les deux fichiers que l'écran de connexion du client télécharge : le flux RSS des news (lu par
 * ank.utils.rss.RSSLoader) et la liste des encarts du bas (lue par un LoadVars : c, puis dN, uN et gN).
 */
public final class LoginScreenFeeds {

    // Le client lit les 25 premiers caractères avec le motif « E, d MMM yyyy H:m:s ».
    private static final DateTimeFormatter PUB_DATE =
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy HH:mm:ss 'GMT'", Locale.ENGLISH);

    private LoginScreenFeeds() {
    }

    public static String rss(String channelTitle, List<LoginNews> news) {
        StringBuilder xml = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8"?>
                <rss version="2.0"><channel>""");
        xml.append("<title>").append(escape(channelTitle)).append("</title>");
        for (LoginNews item : news) {
            xml.append("<item><title>").append(escape(item.title())).append("</title>")
                    .append("<link>").append(escape(item.link())).append("</link>")
                    .append("<pubDate>").append(PUB_DATE.format(item.publishedOn().atStartOfDay(ZoneOffset.UTC)))
                    .append("</pubDate>");
            if (!item.icon().isEmpty()) {
                xml.append("<icon>").append(escape(item.icon())).append("</icon>");
            }
            xml.append("</item>");
        }
        return xml.append("</channel></rss>\n").toString();
    }

    public static String banners(List<LoginBanner> banners) {
        StringBuilder vars = new StringBuilder("c=").append(banners.size());
        for (int index = 0; index < banners.size(); index++) {
            LoginBanner banner = banners.get(index);
            int number = index + 1;
            vars.append("&d").append(number).append('=').append(encode(banner.description()))
                    .append("&u").append(number).append('=').append(encode(banner.link()))
                    .append("&g").append(number).append('=').append(encode(banner.image()));
        }
        return vars.toString();
    }

    // Le texte reste tel quel dans le client, qui ne décode pas toutes les entités (&apos; par exemple).
    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
