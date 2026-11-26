import com.sun.net.httpserver.HttpExchange;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class Html {

    public static String readFile(String name) throws Exception {
        return new String(Files.readAllBytes(Paths.get("web", name)), StandardCharsets.UTF_8);
    }

    public static Map<String, String> form(HttpExchange ex) throws Exception {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return parse(body);
    }

    public static Map<String, String> query(HttpExchange ex) throws Exception {
        return parse(ex.getRequestURI().getRawQuery());
    }

    private static Map<String, String> parse(String text) throws Exception {
        Map<String, String> map = new HashMap<>();
        if (text == null || text.isEmpty()) return map;

        for (String pair : text.split("&")) {
            String[] kv = pair.split("=", 2);
            String key = URLDecoder.decode(kv[0], "UTF-8");
            String value = kv.length > 1 ? URLDecoder.decode(kv[1], "UTF-8") : "";
            map.put(key, value);
        }
        return map;
    }

    public static String get(Map<String, String> map, String key) {
        String v = map.get(key);
        return v == null ? "" : v.trim();
    }

    public static int getInt(Map<String, String> map, String key) {
        try {
            return Integer.parseInt(get(map, key));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    public static String url(String s) throws Exception {
        return URLEncoder.encode(s, "UTF-8");
    }

    public static void send(HttpExchange ex, String html) throws Exception {
        sendBytes(ex, html.getBytes(StandardCharsets.UTF_8), "text/html; charset=UTF-8");
    }

    public static void sendCss(HttpExchange ex) throws Exception {
        sendBytes(ex, readFile("style.css").getBytes(StandardCharsets.UTF_8), "text/css; charset=UTF-8");
    }

    public static void redirect(HttpExchange ex, String to) throws Exception {
        ex.getResponseHeaders().set("Location", to);
        ex.sendResponseHeaders(302, -1);
        ex.close();
    }

    private static void sendBytes(HttpExchange ex, byte[] bytes, String type) throws Exception {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(200, bytes.length);
        OutputStream out = ex.getResponseBody();
        out.write(bytes);
        out.close();
    }
}
