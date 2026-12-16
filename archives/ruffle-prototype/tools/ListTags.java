import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Liste les tags d'un SWF (diagnostic) : java ListeTags fichier.swf */
public class ListeTags {
    public static void main(String[] a) throws Exception {
        byte[] f = Files.readAllBytes(Paths.get(a[0]));
        byte[] d;
        if (f[0] == 'C') {
            Inflater inf = new Inflater();
            inf.setInput(f, 8, f.length - 8);
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[65536];
            while (!inf.finished()) { int n = inf.inflate(b); if (n == 0 && inf.needsInput()) break; o.write(b, 0, n); }
            d = o.toByteArray();
        } else d = Arrays.copyOfRange(f, 8, f.length);
        System.out.println("version " + f[3]);
        int nbits = (d[0] & 0xff) >> 3;
        int p = (5 + nbits * 4 + 7) / 8 + 4;
        Map<Integer, Integer> compte = new TreeMap<>();
        while (p + 2 <= d.length) {
            int h = (d[p] & 0xff) | (d[p + 1] & 0xff) << 8; p += 2;
            int code = h >> 6, len = h & 0x3f;
            if (len == 0x3f) { len = (d[p] & 0xff) | (d[p + 1] & 0xff) << 8 | (d[p + 2] & 0xff) << 16 | (d[p + 3] & 0xff) << 24; p += 4; }
            compte.merge(code, 1, Integer::sum);
            if (code == 57 || code == 71) { // ImportAssets / ImportAssets2
                int q = p; StringBuilder s = new StringBuilder(); while (d[q] != 0) s.append((char) d[q++]); q++;
                if (code == 71) q += 2;
                int n = (d[q] & 0xff) | (d[q + 1] & 0xff) << 8; q += 2;
                List<String> noms = new ArrayList<>();
                for (int i = 0; i < n && i < 5; i++) { q += 2; StringBuilder t = new StringBuilder(); while (d[q] != 0) t.append((char) d[q++]); q++; noms.add(t.toString()); }
                System.out.println("Import" + (code == 71 ? "Assets2" : "Assets") + " de " + s + " : " + n + " symboles, ex. " + noms);
            }
            if (code == 56) {
                int q = p; int n = (d[q] & 0xff) | (d[q + 1] & 0xff) << 8; q += 2;
                List<String> noms = new ArrayList<>();
                for (int i = 0; i < n && i < 5; i++) { q += 2; StringBuilder t = new StringBuilder(); while (d[q] != 0) t.append((char) d[q++]); q++; noms.add(t.toString()); }
                System.out.println("ExportAssets : " + n + " symboles, ex. " + noms);
            }
            p += len;
            if (code == 0) break;
        }
        System.out.println("tags (code=nombre) " + compte);
    }
}
