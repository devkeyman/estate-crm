package dev.moonjong.crmledger.config;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * 외부 API별 RestClient 빈 3개(계획서 4.5·7.8). 연결 app.http.connect-timeout(3초), 읽기 app.http.read-timeout(15초).
 * 상태 코드 해석은 HttpFetcher의 exchange에서 직접 하므로 기본 상태 핸들러에 의존하지 않는다.
 * URI는 각 클라이언트가 UriComponentsBuilder로 만들어 넘긴다(쿼리 값 엄격 인코딩: 키의 '+' '/' '=' 보존).
 */
@Configuration
public class RestClientConfig {

    private final AppProperties props;

    public RestClientConfig(AppProperties props) {
        this.props = props;
    }

    private RestClient build() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(props.http().connectTimeout())
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(props.http().readTimeout());
        return RestClient.builder().requestFactory(factory).build();
    }

    @Bean
    public RestClient jusoRestClient() {
        return build();
    }

    @Bean
    public RestClient buildingHubRestClient() {
        return build();
    }

    @Bean
    public RestClient vworldRestClient() {
        return build();
    }
}
