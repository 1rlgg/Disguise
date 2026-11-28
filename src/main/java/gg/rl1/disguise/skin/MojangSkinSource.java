package gg.rl1.disguise.skin;

import gg.rl1.disguise.api.SkinProperty;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class MojangSkinSource implements SkinSource {
    private static final int MAX_BODY_CHARS = 32768;
    private final int connectTimeoutMillis;
    private final int readTimeoutMillis;

    public MojangSkinSource(int connectTimeoutMillis, int readTimeoutMillis) {
        if (connectTimeoutMillis < 1 || readTimeoutMillis < 1) {
            throw new IllegalArgumentException("Timeouts must be positive");
        }
        this.connectTimeoutMillis = connectTimeoutMillis;
        this.readTimeoutMillis = readTimeoutMillis;
    }

    @Override public SkinProperty load(UUID playerId) throws IOException {
        Objects.requireNonNull(playerId, "playerId");
        URL url = new URL("https://sessionserver.mojang.com/session/minecraft/profile/"
                + compact(playerId) + "?unsigned=false");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setConnectTimeout(connectTimeoutMillis);
        connection.setReadTimeout(readTimeoutMillis);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int code = connection.getResponseCode();
            if (code != 200) throw new IOException("Mojang session service returned HTTP " + code);
            try (InputStream input = connection.getInputStream();
                 Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                StringBuilder body = new StringBuilder();
                char[] buffer = new char[2048];
                int count;
                while ((count = reader.read(buffer)) != -1) {
                    if (body.length() + count > MAX_BODY_CHARS) throw new IOException("Skin response too large");
                    body.append(buffer, 0, count);
                }
                return signedTextures(playerId, body.toString());
            }
        } finally {
            connection.disconnect();
        }
    }
    public static SkinProperty signedTextures(UUID requested, String json) throws IOException {
        Objects.requireNonNull(requested, "requested");
        Objects.requireNonNull(json, "json");
        if (json.length() > MAX_BODY_CHARS) throw new IOException("Skin response too large");
        try {
            JsonObject root = new JsonParser().parse(json).getAsJsonObject();
            if (!isString(root.get("id")) || !compact(requested)
                    .equalsIgnoreCase(root.get("id").getAsString())) {
                throw new IOException("Mojang profile ID did not match the requested UUID");
            }
            JsonArray properties = root.getAsJsonArray("properties");
            if (properties == null) throw new IOException("Mojang profile has no properties");
            for (JsonElement element : properties) {
                JsonObject property = element.getAsJsonObject();
                if (isString(property.get("name")) && "textures".equals(property.get("name").getAsString())
                        && isString(property.get("value")) && isString(property.get("signature"))) {
                    return new SkinProperty(property.get("value").getAsString(),
                            property.get("signature").getAsString());
                }
            }
            throw new IOException("Mojang profile has no signed textures property");
        } catch (RuntimeException exception) {
            throw new IOException("Malformed Mojang session profile", exception);
        }
    }

    public static Optional<UUID> parse(String input) {
        Objects.requireNonNull(input, "input");
        if (input.length() != 32 && input.length() != 36) {
            return Optional.empty();
        }

        String hex = input;
        if (input.length() == 36) {
            if (input.charAt(8) != '-' || input.charAt(13) != '-'
                    || input.charAt(18) != '-' || input.charAt(23) != '-') {
                return Optional.empty();
            }
            hex = input.replace("-", "");
        }
        if (hex.length() != 32) {
            return Optional.empty();
        }
        for (int i = 0; i < hex.length(); i++) {
            char c = hex.charAt(i);
            boolean digit = c >= '0' && c <= '9';
            boolean lowerHex = c >= 'a' && c <= 'f';
            boolean upperHex = c >= 'A' && c <= 'F';
            if (!digit && !lowerHex && !upperHex) {
                return Optional.empty();
            }
        }

        String normalized = hex.substring(0, 8) + "-" + hex.substring(8, 12) + "-"
                + hex.substring(12, 16) + "-" + hex.substring(16, 20) + "-"
                + hex.substring(20);
        return Optional.of(UUID.fromString(normalized));
    }

    private static boolean isString(JsonElement value) {
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString();
    }

    private static String compact(UUID id) {
        return id.toString().replace("-", "");
    }
}
