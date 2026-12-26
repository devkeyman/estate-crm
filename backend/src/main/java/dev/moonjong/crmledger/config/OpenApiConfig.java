package dev.moonjong.crmledger.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI는 /docs, OpenAPI JSON은 /v3/api-docs (계획서 7.1). */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi(AppProperties props) {
        return new OpenAPI()
                .info(new Info()
                        .title("공적장부 조회 PoC API")
                        .version(props.version())
                        .description("공공데이터포털·VWorld 무료 조회 API 응답이며 법적 효력이 있는 공식 발급본이 아닙니다. "
                                + "등기부등본·지적도 등본은 CODEF/대행 연동 예정 슬롯입니다."))
                .tags(List.of(
                        new Tag().name("address").description("주소 검색·PNU 변환"),
                        new Tag().name("building").description("건축물대장 표제부·총괄표제부"),
                        new Tag().name("land-use").description("토지이용계획"),
                        new Tag().name("lookup").description("전체 조회"),
                        new Tag().name("property").description("매물(데모)"),
                        new Tag().name("admin").description("백오피스"),
                        new Tag().name("health").description("상태 확인")));
    }
}
