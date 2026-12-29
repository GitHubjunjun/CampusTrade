package com.campus.trade.api;

import java.util.*;

/** 轻量 JSON 工具：对象/数组序列化 + 嵌套解析，零第三方依赖 */
public final class Json {
    private Json() {}

    public static String toJson(Object o) {
        if (o == null) return "null";
        if (o instanceof String) return quote((String) o);
        if (o instanceof Number || o instanceof Boolean) return String.valueOf(o);
        if (o instanceof Enum) return quote(((Enum<?>) o).name());
        if (o instanceof Map) {
            StringBuilder sb = new StringBuilder("{");
            boolean first = true;
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) {
                if (!first) sb.append(",");
                first = false;
                sb.append(quote(String.valueOf(e.getKey()))).append(":").append(toJson(e.getValue()));
            }
            return sb.append("}").toString();
        }
        if (o instanceof Collection) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : (Collection<?>) o) {
                if (!first) sb.append(",");
                first = false;
                sb.append(toJson(item));
            }
            return sb.append("]").toString();
        }
        return quote(String.valueOf(o));
    }

    public static Map<String, Object> parseObject(String json) {
        Map<String, Object> map = new HashMap<>();
        if (json == null || json.trim().isEmpty()) return map;
        String s = json.trim();
        if (s.startsWith("{")) s = s.substring(1, s.length() - 1);
        for (String part : splitTop(s)) {
            int i = part.indexOf(':');
            if (i < 0) continue;
            map.put(part.substring(0, i).trim().replace("\"", ""), parseValue(part.substring(i + 1).trim()));
        }
        return map;
    }

    private static Object parseValue(String v) {
        if (v.isEmpty()) return "";
        if (v.startsWith("\"")) return unescape(v.substring(1, v.length() - 1));
        if ("true".equals(v)) return Boolean.TRUE;
        if ("false".equals(v)) return Boolean.FALSE;
        if ("null".equals(v)) return null;
        if (v.startsWith("{")) return parseObject(v);
        if (v.startsWith("[")) return parseArray(v);
        try { return v.contains(".") ? Double.parseDouble(v) : Long.parseLong(v); }
        catch (NumberFormatException e) { return v; }
    }

    private static List<Object> parseArray(String json) {
        List<Object> list = new ArrayList<>();
        String s = json.trim();
        if (s.startsWith("[")) s = s.substring(1, s.length() - 1);
        if (s.trim().isEmpty()) return list;
        for (String part : splitTop(s)) list.add(parseValue(part.trim()));
        return list;
    }

    private static List<String> splitTop(String s) {
        List<String> list = new ArrayList<>();
        boolean inStr = false, escaped = false;
        int depth = 0, start = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (escaped) { escaped = false; continue; }
            if (c == '\\' && inStr) { escaped = true; continue; }
            if (c == '"') { inStr = !inStr; continue; }
            if (inStr) continue;
            if (c == '{' || c == '[') depth++;
            else if (c == '}' || c == ']') depth--;
            else if (c == ',' && depth == 0) { list.add(s.substring(start, i)); start = i + 1; }
        }
        list.add(s.substring(start));
        return list;
    }

    private static String unescape(String s) {
        // 先处理 Unicode 转义序列（必须在引号替换之前，否则反斜杠会被吃掉）
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (i + 5 < s.length() && s.charAt(i) == '\\' && s.charAt(i + 1) == 'u') {
                try {
                    sb.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
                    i += 5;
                    continue;
                } catch (NumberFormatException ignored) { }
            }
            sb.append(s.charAt(i));
        }
        return sb.toString().replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n").replace("\\r", "\r");
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }

    public static Map<String, Object> resp(boolean ok, Object data, String msg) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ok", ok); m.put("msg", msg == null ? "" : msg); m.put("data", data);
        return m;
    }
}
