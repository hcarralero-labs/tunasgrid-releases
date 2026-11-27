import java.nio.charset.StandardCharsets;

public class TextFunctions {
    public static String measureJson(String json) {
        return "{\"bytes\":" + json.getBytes(StandardCharsets.UTF_8).length + "}";
    }
}
