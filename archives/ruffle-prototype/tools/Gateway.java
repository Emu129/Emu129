import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * Passerelle d'essai pour faire tourner le client Dofus 1.29.1 dans Ruffle.
 *
 *  - GET /...            fichiers du dossier dofus129-ruffle (index.html, ruffle/, client/)
 *  - GET /dofus/...      relayé vers le serveur HTTP de l'émulateur (127.0.0.1:8080), pour le lang
 *  - WebSocket /ws/PORT  relayé en TCP vers 127.0.0.1:PORT (450 = connexion, 5555 = jeu)
 *
 * Lancement : java Passerelle [dossier] [port] [log-paquets: true|false]
 */
public class Passerelle {
    static Path racine;
    static boolean logPaquets = true;
    static String emuHttp = "http://127.0.0.1:8080";

    public static void main(String[] args) throws Exception {
        racine = Paths.get(args.length > 0 ? args[0] : ".").toAbsolutePath().normalize();
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 8000;
        if (args.length > 2) logPaquets = Boolean.parseBoolean(args[2]);
        ServerSocket ss = new ServerSocket(port, 50, InetAddress.getByName("127.0.0.1"));
        log("Passerelle prête : http://127.0.0.1:" + port + "/  (fichiers : " + racine + ")");
        while (true) {
            Socket s = ss.accept();
            Thread t = new Thread(() -> traiter(s));
            t.setDaemon(true);
            t.start();
        }
    }

    static synchronized void log(String m) {
        System.out.println(String.format("%tT ", new Date()) + m);
    }

    static String lireLigne(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        int c;
        while ((c = in.read()) != -1) {
            if (c == '\n') break;
            if (c != '\r') b.write(c);
        }
        if (c == -1 && b.size() == 0) return null;
        return b.toString(StandardCharsets.ISO_8859_1);
    }

    static void traiter(Socket s) {
        try (s) {
            InputStream in = new BufferedInputStream(s.getInputStream());
            OutputStream out = s.getOutputStream();
            while (true) {
                String req = lireLigne(in);
                if (req == null || req.isEmpty()) return;
                Map<String, String> h = new HashMap<>();
                String l;
                while ((l = lireLigne(in)) != null && !l.isEmpty()) {
                    int i = l.indexOf(':');
                    if (i > 0) h.put(l.substring(0, i).trim().toLowerCase(), l.substring(i + 1).trim());
                }
                String[] p = req.split(" ");
                String chemin = URLDecoder.decode(p[1].split("\\?")[0], StandardCharsets.UTF_8);
                if ("websocket".equalsIgnoreCase(h.get("upgrade")) && chemin.startsWith("/ws/")) {
                    webSocket(s, in, out, h, chemin);
                    return;
                }
                if (chemin.startsWith("/dofus/")) proxyHttp(out, p[1]);
                else fichier(out, chemin, p[0]);
                if ("close".equalsIgnoreCase(h.get("connection"))) return;
            }
        } catch (IOException e) {
            // connexion fermée
        }
    }

    static String type(String n) {
        n = n.toLowerCase();
        if (n.endsWith(".html")) return "text/html; charset=utf-8";
        if (n.endsWith(".js")) return "text/javascript";
        if (n.endsWith(".wasm")) return "application/wasm";
        if (n.endsWith(".swf")) return "application/x-shockwave-flash";
        if (n.endsWith(".xml")) return "text/xml";
        if (n.endsWith(".css")) return "text/css";
        if (n.endsWith(".txt")) return "text/plain";
        if (n.endsWith(".json") || n.endsWith(".map")) return "application/json";
        return "application/octet-stream";
    }

    static void entete(OutputStream out, int code, String msg, String type, long len) throws IOException {
        String r = "HTTP/1.1 " + code + " " + msg + "\r\nContent-Type: " + type + "\r\nContent-Length: " + len
                + "\r\nCache-Control: no-cache\r\nAccess-Control-Allow-Origin: *\r\n\r\n";
        out.write(r.getBytes(StandardCharsets.ISO_8859_1));
    }

    static void fichier(OutputStream out, String chemin, String methode) throws IOException {
        if (chemin.endsWith("/")) chemin += "index.html";
        Path f;
        try {
            f = racine.resolve(chemin.substring(1)).normalize();
        } catch (InvalidPathException e) {
            f = racine.resolve("introuvable");  // ex. le client demande l'URL "" entre guillemets
        }
        if (!f.startsWith(racine) || !Files.isRegularFile(f)) {
            log("HTTP 404 " + chemin);
            byte[] b = "introuvable".getBytes();
            entete(out, 404, "Not Found", "text/plain", b.length);
            out.write(b);
            out.flush();
            return;
        }
        entete(out, 200, "OK", type(f.toString()), Files.size(f));
        if (!"HEAD".equals(methode)) Files.copy(f, out);
        out.flush();
    }

    static void proxyHttp(OutputStream out, String cible) throws IOException {
        HttpURLConnection c = (HttpURLConnection) URI.create(emuHttp + cible).toURL().openConnection();
        int code;
        byte[] corps;
        try {
            code = c.getResponseCode();
            InputStream is = code < 400 ? c.getInputStream() : c.getErrorStream();
            corps = is == null ? new byte[0] : is.readAllBytes();
        } catch (IOException e) {
            code = 502;
            corps = ("serveur 8080 injoignable : " + e.getMessage()).getBytes();
        }
        log("HTTP " + code + " (relais 8080) " + cible + " " + corps.length + " o");
        String t = c.getContentType() == null ? type(cible) : c.getContentType();
        entete(out, code, code == 200 ? "OK" : "Erreur", t, corps.length);
        out.write(corps);
        out.flush();
    }

    // ---------- WebSocket <-> TCP ----------

    static void webSocket(Socket s, InputStream in, OutputStream out, Map<String, String> h, String chemin) throws IOException {
        String[] parts = chemin.substring(4).split("/");
        String hote = parts.length > 1 ? parts[0] : "127.0.0.1";
        int port = Integer.parseInt(parts[parts.length - 1]);
        String cle = h.get("sec-websocket-key");
        String accept;
        try {
            accept = Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1")
                    .digest((cle + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.ISO_8859_1)));
        } catch (Exception e) {
            throw new IOException(e);
        }
        StringBuilder r = new StringBuilder("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: ")
                .append(accept).append("\r\n");
        String proto = h.get("sec-websocket-protocol");
        if (proto != null) r.append("Sec-WebSocket-Protocol: ").append(proto.split(",")[0].trim()).append("\r\n");
        r.append("\r\n");
        out.write(r.toString().getBytes(StandardCharsets.ISO_8859_1));
        out.flush();

        String nom = "[" + port + "#" + Integer.toHexString(s.hashCode() & 0xfff) + "]";
        Socket tcp;
        try {
            tcp = new Socket(hote, port);
        } catch (IOException e) {
            log(nom + " TCP " + hote + ":" + port + " injoignable : " + e.getMessage());
            envoyerTrame(out, 0x8, new byte[0]);
            return;
        }
        log(nom + " ouvert vers " + hote + ":" + port);
        try (tcp) {
            InputStream tin = tcp.getInputStream();
            OutputStream tout = tcp.getOutputStream();
            Thread versNav = new Thread(() -> {
                byte[] b = new byte[65536];
                try {
                    int n;
                    while ((n = tin.read(b)) > 0) {
                        byte[] d = Arrays.copyOf(b, n);
                        trace(nom + " serveur > client ", d);
                        synchronized (out) { envoyerTrame(out, 0x2, d); }
                    }
                } catch (IOException ignored) {
                }
                try { synchronized (out) { envoyerTrame(out, 0x8, new byte[0]); } s.close(); } catch (IOException ignored) {}
            });
            versNav.setDaemon(true);
            versNav.start();
            while (true) {
                int b0 = in.read();
                if (b0 < 0) break;
                int b1 = in.read();
                int op = b0 & 0x0f;
                long len = b1 & 0x7f;
                if (len == 126) len = (in.read() << 8) | in.read();
                else if (len == 127) { len = 0; for (int i = 0; i < 8; i++) len = (len << 8) | in.read(); }
                byte[] masque = new byte[4];
                if ((b1 & 0x80) != 0) in.readNBytes(masque, 0, 4);
                byte[] d = in.readNBytes((int) len);
                for (int i = 0; i < d.length; i++) d[i] ^= masque[i % 4];
                if (op == 0x8) break;
                if (op == 0x9) { synchronized (out) { envoyerTrame(out, 0xA, d); } continue; }
                if (op == 0xA) continue;
                trace(nom + " client > serveur ", d);
                tout.write(d);
                tout.flush();
            }
        } finally {
            log(nom + " fermé");
        }
    }

    static void envoyerTrame(OutputStream out, int op, byte[] d) throws IOException {
        out.write(0x80 | op);
        if (d.length < 126) out.write(d.length);
        else if (d.length < 65536) { out.write(126); out.write(d.length >> 8); out.write(d.length & 0xff); }
        else { out.write(127); for (int i = 7; i >= 0; i--) out.write((int) ((long) d.length >> (8 * i)) & 0xff); }
        out.write(d);
        out.flush();
    }

    static void trace(String sens, byte[] d) {
        if (!logPaquets) return;
        String t = new String(d, StandardCharsets.UTF_8).replace("\0", "\\0").replace("\n", "\\n");
        if (t.length() > 300) t = t.substring(0, 300) + "... (" + d.length + " o)";
        log(sens + t);
    }
}
