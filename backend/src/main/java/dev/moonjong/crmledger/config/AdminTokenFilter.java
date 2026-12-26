package dev.moonjong.crmledger.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.moonjong.crmledger.common.Envelopes;
import dev.moonjong.crmledger.common.StatusCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Set;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 데모 최소 보호(계획서 7.9): 외부 API 한도를 쓰는 쓰기 API 2개는 X-Admin-Token이 ADMIN_TOKEN과 같을 때만 허용.
 * ADMIN_TOKEN이 비어 있으면 403으로 비활성. 비교는 SHA-256 다이제스트를 MessageDigest.isEqual로(길이와 무관한 상수 시간).
 * Phase 2: 정식 로그인·권한은 Spring Security로 교체할 자리.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AdminTokenFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Admin-Token";
    private static final Set<String> PROTECTED = Set.of("/api/admin/batches", "/api/admin/api-status/probe");

    private final AppProperties props;
    private final Envelopes envelopes;
    private final ObjectMapper objectMapper;

    public AdminTokenFilter(AppProperties props, Envelopes envelopes, ObjectMapper objectMapper) {
        this.props = props;
        this.envelopes = envelopes;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return !("POST".equalsIgnoreCase(request.getMethod()) && PROTECTED.contains(path));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!props.adminTokenConfigured()) {
            reject(response, "ADMIN_TOKEN이 설정되지 않아 이 기능은 비활성 상태입니다.");
            return;
        }
        String given = request.getHeader(HEADER);
        if (given == null || !MessageDigest.isEqual(sha256(given), sha256(props.adminToken()))) {
            reject(response, "관리자 토큰이 없거나 일치하지 않습니다.");
            return;
        }
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response, String message) throws IOException {
        response.setStatus(StatusCode.FORBIDDEN.httpStatus());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), envelopes.error(StatusCode.FORBIDDEN, message));
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
