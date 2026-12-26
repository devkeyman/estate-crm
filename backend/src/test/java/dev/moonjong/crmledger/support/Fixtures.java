package dev.moonjong.crmledger.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.moonjong.crmledger.common.upstream.HttpOutcome;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** src/test/resources/fixtures 읽기 도우미. */
public final class Fixtures {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private Fixtures() {
    }

    public static String text(String name) {
        try (InputStream in = Fixtures.class.getResourceAsStream("/fixtures/" + name)) {
            if (in == null) {
                throw new IllegalArgumentException("fixture 없음: " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static byte[] bytes(String name) {
        return text(name).getBytes(StandardCharsets.UTF_8);
    }

    public static JsonNode json(String name) {
        try {
            return MAPPER.readTree(text(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static HttpOutcome ok(String name) {
        return new HttpOutcome(200, bytes(name), false, null, 5, 1);
    }

    public static HttpOutcome status(int status, String name) {
        return new HttpOutcome(status, name == null ? new byte[0] : bytes(name), false, null, 5, 1);
    }

    public static HttpOutcome timeout() {
        return new HttpOutcome(null, null, true, new RuntimeException("timeout"), 700, 3);
    }

    /** 토지이용계획 fixture의 pnu를 바꾼 본문(요청 PNU에 맞춘 성공 응답 만들기). */
    public static String landUseFor(String pnu) {
        return text("landuse_sangbong_10.json").replace("1126010200100830008", pnu);
    }
}
