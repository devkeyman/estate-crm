package dev.moonjong.crmledger.common.upstream;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.TextNode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** 외부 응답 본문 해석 도우미. JSON이 아니면 원문 문자열을 TextNode로 보존한다. */
public final class JsonBodies {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonBodies() {
    }

    /** JSON으로 읽히면 JsonNode, 아니면 null. */
    public static JsonNode parse(byte[] body) {
        if (body == null || body.length == 0) {
            return null;
        }
        try {
            JsonNode node = MAPPER.readTree(body);
            return (node == null || node.isMissingNode()) ? null : node;
        } catch (Exception e) {
            return null;
        }
    }

    /** 원문 보존용: JSON이면 그대로, 아니면 문자열 노드. */
    public static JsonNode rawOf(byte[] body, JsonNode parsed) {
        if (parsed != null) {
            return parsed;
        }
        if (body == null || body.length == 0) {
            return null;
        }
        return TextNode.valueOf(new String(body, StandardCharsets.UTF_8));
    }

    /** 노드의 문자열 값(숫자도 문자열로). 없거나 null이면 null, 공백은 trim. */
    public static String text(JsonNode node, String field) {
        if (node == null) {
            return null;
        }
        JsonNode v = node.get(field);
        if (v == null || v.isNull() || v.isMissingNode() || v.isContainerNode()) {
            return null;
        }
        String s = v.asText();
        return s == null ? null : s.trim();
    }

    /** 배열 또는 객체 1개를 리스트로 정규화(파싱 함정 4.3 #2, 4.4). */
    public static List<JsonNode> asList(JsonNode node) {
        List<JsonNode> list = new ArrayList<>();
        if (node == null || node.isNull() || node.isMissingNode()) {
            return list;
        }
        if (node.isArray()) {
            node.forEach(list::add);
        } else if (node.isObject()) {
            list.add(node);
        }
        return list;
    }

    /** "10", 10, "" 등을 정수로. 해석 불가면 null. */
    public static Integer intValue(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isNumber()) {
            return node.asInt();
        }
        String s = node.asText("").trim();
        if (s.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String preview(byte[] body) {
        if (body == null) {
            return "";
        }
        String s = new String(body, 0, Math.min(body.length, 4000), StandardCharsets.UTF_8);
        return s;
    }
}
