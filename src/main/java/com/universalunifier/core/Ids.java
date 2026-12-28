package com.universalunifier.core;

import java.util.Locale;
import java.util.Objects;

/**
 * Identifiants de ressources sous forme texte {@code namespace:path}.
 * Aucune dépendance Minecraft : utilisable dans les tests unitaires.
 */
public final class Ids {
    private Ids() {}

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String value = raw.trim();
        if (value.startsWith("#")) {
            value = value.substring(1);
        }
        if (value.isEmpty()) {
            return "";
        }
        if (!value.contains(":")) {
            value = "minecraft:" + value;
        }
        return value.toLowerCase(Locale.ROOT);
    }

    public static boolean isValid(String raw) {
        String id = normalize(raw);
        int colon = id.indexOf(':');
        if (colon <= 0 || colon == id.length() - 1) {
            return false;
        }
        return isNamespace(id.substring(0, colon)) && isPath(id.substring(colon + 1));
    }

    public static String namespace(String raw) {
        String id = normalize(raw);
        int colon = id.indexOf(':');
        return colon < 0 ? "minecraft" : id.substring(0, colon);
    }

    public static String path(String raw) {
        String id = normalize(raw);
        int colon = id.indexOf(':');
        return colon < 0 ? id : id.substring(colon + 1);
    }

    public static int compare(String left, String right) {
        String a = normalize(left);
        String b = normalize(right);
        int ns = namespace(a).compareTo(namespace(b));
        return ns != 0 ? ns : path(a).compareTo(path(b));
    }

    private static boolean isNamespace(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!(c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '-' || c == '.')) {
                return false;
            }
        }
        return !value.isEmpty();
    }

    private static boolean isPath(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (!(c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '-' || c == '.' || c == '/')) {
                return false;
            }
        }
        return !value.isEmpty();
    }

    public static boolean equalsId(String left, String right) {
        return Objects.equals(normalize(left), normalize(right));
    }
}
