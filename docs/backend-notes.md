# 백엔드 메모 (README 작성용)

Phase 1 백엔드(`backend/`)와 루트 인프라 파일의 실행 방법·설정·계획서와 다른 점을 정리했다. 기준 문서는 작업계획서(2026-12-26 개편)와 `docs/api-contract.md`다.

## 1. 버전

| 항목 | 버전 |
| --- | --- |
| Java | 21 (Gradle toolchain, foojay-resolver 0.10.0) |
| Gradle wrapper | 8.14.3 |
| Spring Boot | 3.5.16 (Hibernate 6, Jackson 2.19 계열은 Boot BOM 관리) |
| springdoc-openapi | 2.8.17 |
| Caffeine, PostgreSQL JDBC, Flyway, Testcontainers | Spring Boot BOM 관리 버전 |
| WireMock | 3.13.3 (`wiremock-standalone`) |
| Awaitility | Spring Boot BOM 관리 버전(배치 비동기 테스트용) |

## 2. 실행

로컬 전체(Spring Boot + Vue(Nginx) + PostgreSQL):

```
cp .env.example .env
```

```
docker compose up -d --build
```

```
curl -s http://localhost:8000/api/health
```

키가 모두 비어 있어도 앱은 뜨고 `/api/health`는 200이다(`config`의 키 항목이 false). 조회는 `CONFIG_ERROR`(503)로 답한다.

백엔드 테스트(로컬 JDK 17만 있어도 된다. JDK 21은 toolchain이 내려받는다. Docker가 필요하다):

```
cd backend && ./gradlew test
```

실행 jar만 만들기:

```
cd backend && ./gradlew bootJar
```

산출물은 `backend/build/libs/app.jar` 하나다(plain jar 비활성).

compose 밖에서 직접 실행할 때(Spring Boot는 `.env`를 읽지 않는다):

```
set -a; source .env; set +a
```

```
cd backend && SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/crmledger ./gradlew bootRun
```

서버(EC2, 계획서 9.4):

```
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build
```

## 3. 환경변수

| 변수 | 설명 | 기본값 |
| --- | --- | --- |
| `DATA_GO_KR_API_KEY` | 건축HUB 일반 인증키(Decoding) | 빈 값 |
| `JUSO_CONFM_KEY` | 도로명주소 검색 승인키 | 빈 값 |
| `VWORLD_API_KEY` | VWorld 인증키(국가중점데이터) | 빈 값 |
| `VWORLD_DOMAIN` | VWorld `domain` 파라미터 | `localhost` |
| `HTTP_TIMEOUT_SECONDS` | 외부 API 읽기 타임아웃(초). 연결은 3초 고정 | 15 |
| `CACHE_TTL_SECONDS` | Caffeine 캐시 TTL(초) | 600 |
| `ADMIN_TOKEN` | `POST /api/admin/batches`, `POST /api/admin/api-status/probe` 보호. 비우면 두 API는 403 | 빈 값 |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | compose의 db·backend가 함께 쓴다 | `crmledger` / `crmledger` / 필수 |
| `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` | compose가 자동 주입. 직접 실행할 때만 지정 | localhost:5432 |
| `SPRING_PROFILES_ACTIVE` | compose 기본 `local`, prod 파일에서 `prod` | 없음 |

그 밖의 설정(`application.yml`의 `app.*`): `app.status.probe-interval`(API 상태 점검 간격, 기본 `30m`), `app.status.probe-initial-delay`(기동 후 첫 점검, 기본 `1m`), `app.batch.cron`(기본 `0 0 7 * * *`, Asia/Seoul), `app.retry.backoffs`(기본 `500ms,1500ms`), `app.scheduling.enabled`(테스트에서 false).

참고: 현재 루트 `.env`에 있는 `DATA_GO_KR_BUILDING_URL`, `JUSO_API_URL`, `VWORLD_API_URL`은 앱이 읽지 않는다. 엔드포인트는 `application.yml`의 `app.*.base-url`(계획서 4.1과 같은 값)로 고정돼 있다.

## 4. 엔드포인트

계획서 7.1 전체 + `GET /api/admin/summary`(대시보드, api-contract.md 5장). Swagger UI `/docs`(→ `/swagger-ui/index.html`로 리다이렉트), OpenAPI JSON `/v3/api-docs`.

배포 경로에서 `/docs`가 열리도록 `deploy/Caddyfile`은 `/docs`, `/swagger-ui/*`, `/v3/api-docs*`를 backend:8080으로 직접 보낸다. 로컬 `http://localhost:8000/docs`는 frontend Nginx가 `/api/`만 프록시하므로 열리지 않는다(Vue 화면이 나온다). 로컬에서 `/docs`도 보려면 `frontend/nginx/default.conf`에 같은 세 경로의 `proxy_pass http://backend:8080;`를 더해야 한다(프론트 담당 파일이라 손대지 않았다).

## 5. 계획서·계약과 다른 점

1. 계획서 11.1 N1의 PNU `11440127001159500000`은 20자리 오기다. 4.2 규칙의 결과는 `1144012700115950000`(19자리)이고 테스트·fixture는 이 값을 쓴다.
2. 스키마 추가 컬럼 2종: `building_snapshot.plat_plc`·`new_plat_plc`(이력 상세의 summary에 대지위치를 채우려고), `batch_job.created_at`(api-contract.md의 BatchJob에 있어서).
3. `resolved`에 `emd_name`·`building_mgmt_no`를 더했다(계획서 6.1의 확정 정보). 7.2 예시의 다른 키는 그대로다.
4. 조회 계열에 선택 파라미터 `source`(FRONT 기본, ADMIN)를 더했다. 백오피스 단독 조회를 `lookup_history.source=ADMIN`으로 남기기 위해서다.
5. 재시도는 spring-retry 대신 자체 `RetryPolicy`(transport 오류·5xx·429만, 0.5초 → 1.5초)로 했다. 계획서 3.2가 둘 다 허용한다.
6. 4xx/5xx 해석은 `RestClient` 기본 상태 핸들러가 아니라 공통 `HttpFetcher`의 `exchange`에서 한다. 본문 2MB 상한도 여기서 읽으면서 건다.
7. 캐시는 성공 결과만 담는다(실패가 10분 남지 않게). 캐시 적중은 `api_call_log`에 `result_code=CACHE`, `elapsed_ms=0`으로 남긴다.
8. 건축HUB `resultCode` `03`(NODATA)은 0건으로 본다. VWorld `44`/`NOT_FOUND`도 0건이다.
9. 건축물대장은 총괄표제부·표제부 중 하나라도 실패하면 `building.status`를 실패 종류로 둔다(우선순위: 설정 → 인증 → 한도 → 타임아웃 → 오류). 남은 한쪽 결과로 요약을 만들지 않는다.
10. 전체 상태 계산에서 계획서가 정하지 않은 조합: 한쪽이 OK 또는 NOT_FOUND이고 다른 쪽이 오류면 `PARTIAL`, 둘 다 오류면 우선순위가 높은 코드, 인증·설정이 섞이면 `CONFIG_ERROR`.
11. 토지이용계획은 응답 항목 중 pnu가 있는 것이 하나라도 요청 PNU와 다르면 `MISMATCH`(부분 제외 없음). 건축물대장은 계획서대로 부분 제외 + `excluded_count`.
12. 대표 용도지역은 UQA 코드 중 4번째 자리부터 0·X가 아닌 숫자 개수가 가장 많은 것(포함 항목 우선)으로 정했다. 응답에 공식 분류표가 없어 참고용이다.
13. 배치: 후보 선택이 필요한 매물(NEED_SELECTION)은 `SKIPPED`이고 `failure_count`에 센다. 07:00 정기 배치는 키가 하나도 없으면 실행하지 않는다. 기동 시 남아 있는 QUEUED/RUNNING 배치는 FAILED로 정리한다.
14. API 상태 점검: 인증 실패는 `CONFIG_MISSING`, 429/한도는 `DEGRADED`, 그 밖의 오류·타임아웃은 `DOWN`. 키가 없으면 외부를 부르지 않고 `CONFIG_MISSING`.
15. `ADMIN_TOKEN` 비교는 양쪽 SHA-256 다이제스트를 `MessageDigest.isEqual`로 비교한다(길이 차이도 상수 시간).
16. Testcontainers가 Colima 소켓을 찾도록 `build.gradle.kts`의 test 태스크에서 `DOCKER_HOST`가 비어 있고 `~/.colima/default/docker.sock`이 있으면 그 값을 넣는다. Docker Desktop 환경에는 영향이 없다.
17. backend Dockerfile은 계획서 9.3 골격에 의존성 캐시 단계(`gradle dependencies`)와 `-x test`를 더했다(이미지 빌드 안에서는 Testcontainers를 못 쓴다).

## 6. Phase 2 확장 자리(구현하지 않음)

코드에 `Phase 2:` 주석으로 표시했다: QueryDSL(`HistoryQueryRepository`, `build.gradle.kts`), 변경 감지(`BuildingService.assemble`, `BatchService`), Spring Security(`AdminTokenFilter`), Redis(`CacheConfig`), 낙관적 락 충돌 처리(`Property.version`, `PropertyService`). CI는 넣지 않았다.

## 7. 확인하지 못한 것

- 실제 공공 API 호출(계획서 11장 N1~N3, E3, E5)은 하지 않았다. 응답 형태는 계획서의 공개 예시와 합성 fixture(`backend/src/test/resources/fixtures/README.md`)로만 확인했다.
- 건축HUB 인증 오류가 실제로 JSON인지 XML인지, VWorld 오류 봉투의 실제 모양은 키 입력 후 확인이 필요하다. 둘 다 처리하도록 짰다.
- EC2·Caddy·Vercel DNS 배포는 하지 않았다(설정 파일만 준비).
