package com.dostarena.desktop;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lightweight zero-dependency UTF-8 JSON parser and serializer compatible with org.json.JSONObject.
 */
public final class DesktopJson {

    public static final class JsonObj {
        private final Map<String, Object> map = new LinkedHashMap<>();

        public JsonObj put(String key, Object value) {
            map.put(key, value);
            return this;
        }

        public boolean has(String key) {
            return map.containsKey(key) && map.get(key) != null;
        }

        public String optString(String key, String def) {
            Object v = map.get(key);
            return v == null ? def : String.valueOf(v);
        }

        public int getInt(String key) {
            Object v = map.get(key);
            if (v instanceof Number) return ((Number) v).intValue();
            return Integer.parseInt(String.valueOf(v));
        }

        public int optInt(String key, int def) {
            Object v = map.get(key);
            if (v == null) return def;
            if (v instanceof Number) return ((Number) v).intValue();
            try { return Integer.parseInt(String.valueOf(v)); } catch (Exception e) { return def; }
        }

        public long getLong(String key) {
            Object v = map.get(key);
            if (v instanceof Number) return ((Number) v).longValue();
            return Long.parseLong(String.valueOf(v));
        }

        public long optLong(String key, long def) {
            Object v = map.get(key);
            if (v == null) return def;
            if (v instanceof Number) return ((Number) v).longValue();
            try { return Long.parseLong(String.valueOf(v)); } catch (Exception e) { return def; }
        }

        public double getDouble(String key) {
            Object v = map.get(key);
            if (v instanceof Number) return ((Number) v).doubleValue();
            return Double.parseDouble(String.valueOf(v));
        }

        public boolean getBoolean(String key) {
            Object v = map.get(key);
            if (v instanceof Boolean) return (Boolean) v;
            return Boolean.parseBoolean(String.valueOf(v));
        }

        public JsonObj optJSONObject(String key) {
            Object v = map.get(key);
            return (v instanceof JsonObj) ? (JsonObj) v : null;
        }

        public JsonArr getJSONArray(String key) {
            Object v = map.get(key);
            return (v instanceof JsonArr) ? (JsonArr) v : new JsonArr();
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append('{');
            boolean first = true;
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                if (!first) sb.append(',');
                first = false;
                appendQuoted(sb, entry.getKey());
                sb.append(':');
                appendValue(sb, entry.getValue());
            }
            sb.append('}');
            return sb.toString();
        }
    }

    public static final class JsonArr {
        private final List<Object> list = new ArrayList<>();

        public JsonArr put(Object value) {
            list.add(value);
            return this;
        }

        public int length() {
            return list.size();
        }

        public int getInt(int idx) {
            Object v = list.get(idx);
            if (v instanceof Number) return ((Number) v).intValue();
            return Integer.parseInt(String.valueOf(v));
        }

        public JsonObj getJSONObject(int idx) {
            return (JsonObj) list.get(idx);
        }

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder();
            sb.append('[');
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(',');
                appendValue(sb, list.get(i));
            }
            sb.append(']');
            return sb.toString();
        }
    }

    private static void appendValue(StringBuilder sb, Object val) {
        if (val == null) {
            sb.append("null");
        } else if (val instanceof Boolean || val instanceof Number || val instanceof JsonObj || val instanceof JsonArr) {
            sb.append(val.toString());
        } else {
            appendQuoted(sb, String.valueOf(val));
        }
    }

    private static void appendQuoted(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
    }

    public static JsonObj parseObject(String json) {
        Parser p = new Parser(json);
        return p.readObject();
    }

    private static final class Parser {
        private final String s;
        private int pos;

        Parser(String s) {
            this.s = s;
        }

        private void skipWs() {
            while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
        }

        private Object readValue() {
            skipWs();
            if (pos >= s.length()) throw new IllegalArgumentException("Unexpected end of JSON");
            char c = s.charAt(pos);
            if (c == '{') return readObject();
            if (c == '[') return readArray();
            if (c == '"') return readString();
            if (c == 't' || c == 'f') return readBoolean();
            if (c == 'n') { pos += 4; return null; }
            return readNumber();
        }

        JsonObj readObject() {
            skipWs();
            if (s.charAt(pos) != '{') throw new IllegalArgumentException("Expected '{'");
            pos++;
            JsonObj obj = new JsonObj();
            skipWs();
            if (pos < s.length() && s.charAt(pos) == '}') { pos++; return obj; }
            while (pos < s.length()) {
                skipWs();
                String key = readString();
                skipWs();
                if (s.charAt(pos) != ':') throw new IllegalArgumentException("Expected ':'");
                pos++;
                Object val = readValue();
                obj.put(key, val);
                skipWs();
                char next = s.charAt(pos++);
                if (next == '}') break;
                if (next != ',') throw new IllegalArgumentException("Expected ',' or '}'");
            }
            return obj;
        }

        JsonArr readArray() {
            skipWs();
            pos++; // '['
            JsonArr arr = new JsonArr();
            skipWs();
            if (pos < s.length() && s.charAt(pos) == ']') { pos++; return arr; }
            while (pos < s.length()) {
                arr.put(readValue());
                skipWs();
                char next = s.charAt(pos++);
                if (next == ']') break;
                if (next != ',') throw new IllegalArgumentException("Expected ',' or ']'");
            }
            return arr;
        }

        String readString() {
            skipWs();
            pos++; // '"'
            StringBuilder sb = new StringBuilder();
            while (pos < s.length()) {
                char c = s.charAt(pos++);
                if (c == '"') return sb.toString();
                if (c == '\\') {
                    char esc = s.charAt(pos++);
                    switch (esc) {
                        case '"': sb.append('"'); break;
                        case '\\': sb.append('\\'); break;
                        case '/': sb.append('/'); break;
                        case 'b': sb.append('\b'); break;
                        case 'f': sb.append('\f'); break;
                        case 'n': sb.append('\n'); break;
                        case 'r': sb.append('\r'); break;
                        case 't': sb.append('\t'); break;
                        case 'u':
                            String hex = s.substring(pos, pos + 4);
                            sb.append((char) Integer.parseInt(hex, 16));
                            pos += 4;
                            break;
                        default: sb.append(esc);
                    }
                } else {
                    sb.append(c);
                }
            }
            throw new IllegalArgumentException("Unterminated string");
        }

        Boolean readBoolean() {
            if (s.startsWith("true", pos)) { pos += 4; return Boolean.TRUE; }
            if (s.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
            throw new IllegalArgumentException("Invalid boolean");
        }

        Number readNumber() {
            int start = pos;
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if ((c >= '0' && c <= '9') || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                    pos++;
                } else break;
            }
            String num = s.substring(start, pos);
            if (num.contains(".") || num.contains("e") || num.contains("E")) {
                return Double.parseDouble(num);
            }
            long l = Long.parseLong(num);
            if (l >= Integer.MIN_VALUE && l <= Integer.MAX_VALUE) return (int) l;
            return l;
        }
    }
}
