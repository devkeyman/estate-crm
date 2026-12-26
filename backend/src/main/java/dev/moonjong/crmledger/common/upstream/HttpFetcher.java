package dev.moonjong.crmledger.common.upstream;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpTimeoutException;
import dev.moonjong.crmledger.config.AppProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * 공통 GET 실행기. 상태 코드와 본문(최대 app.http.max-body-bytes)을 그대로 돌려주고, 해석은 각 클라이언트가 한다.
 * 요청 URI에는 서비스키가 들어 있으므로 여기서도, 호출하는 쪽에서도 URI를 로그에 남기지 않는다.
 */
@Component
public class HttpFetcher {

    private final RetryPolicy retryPolicy;
    private final int maxBodyBytes;

    public HttpFetcher(RetryPolicy retryPolicy, AppProperties props) {
        this.retryPolicy = retryPolicy;
        this.maxBodyBytes = props.http().maxBodyBytes();
    }

    public HttpOutcome get(RestClient client, URI uri) {
        long started = System.nanoTime();
        int attempt = 0;
        while (true) {
            attempt++;
            try {
                RawResponse res = client.get().uri(uri)
                        .accept(MediaType.APPLICATION_JSON, MediaType.ALL)
                        .exchange((req, response) -> new RawResponse(response.getStatusCode().value(),
                                readLimited(response.getBody())));
                if (retryPolicy.retryableStatus(res.status()) && attempt < retryPolicy.maxAttempts()) {
                    sleep(attempt);
                    continue;
                }
                return new HttpOutcome(res.status(), res.body(), false, null, elapsed(started), attempt);
            } catch (BodyTooLargeException e) {
                return new HttpOutcome(null, null, false, e, elapsed(started), attempt);
            } catch (ResourceAccessException e) {
                if (attempt < retryPolicy.maxAttempts()) {
                    sleep(attempt);
                    continue;
                }
                return new HttpOutcome(null, null, isTimeout(e), e, elapsed(started), attempt);
            }
        }
    }

    private void sleep(int attempt) {
        try {
            Thread.sleep(retryPolicy.backoff(attempt - 1));
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private static int elapsed(long startedNanos) {
        return (int) ((System.nanoTime() - startedNanos) / 1_000_000);
    }

    static boolean isTimeout(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof HttpTimeoutException || t instanceof SocketTimeoutException) {
                return true;
            }
        }
        return false;
    }

    private byte[] readLimited(InputStream in) throws IOException {
        if (in == null) {
            return new byte[0];
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int total = 0;
        int n;
        while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > maxBodyBytes) {
                throw new BodyTooLargeException();
            }
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private record RawResponse(int status, byte[] body) {
    }

    /** 응답 본문이 상한을 넘었다(과도한 원문 방어). */
    public static class BodyTooLargeException extends RuntimeException {
        BodyTooLargeException() {
            super("응답 본문이 허용 크기를 넘었습니다.");
        }
    }
}
