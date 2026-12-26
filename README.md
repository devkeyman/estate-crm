# 부동산 CRM 공적장부 조회 (포트폴리오 프로젝트)

주소 하나를 넣으면 공공데이터 실조회 응답으로 주소 → 법정동코드·지번·PNU 변환, 건축물대장(표제부·총괄표제부) 요약, 토지이용계획(용도지역·지구·구역) 목록을 보여 주는 포트폴리오 프로젝트다. 부동산 계약 CRM에 공적장부 조회·발급을 붙이려는 외주 공고의 요구사항에서 출발했다.

배포 상태: 배포 보류. 비용이 드는 인프라는 아직 쓰지 않으며, 배포 절차와 설정 파일만 문서로 준비해 두었다. 지금은 로컬(`docker compose`)에서만 실행된다.

- 백엔드: Java 21, Spring Boot 3.5, Spring Data JPA, PostgreSQL 16, Flyway, springdoc-openapi
- 프론트엔드: Vue 3(`<script setup lang="ts">`), Vite, TypeScript, Vue Router, Tailwind CSS
- 실행: Docker Compose(PostgreSQL + Spring Boot + Nginx). 서버 배포 구성(EC2 + Caddy + Vercel DNS)은 준비만 했고 보류 중

기준 문서는 비공개 작업계획서(2026-12-26 개편)다. 이 README와 `docs/`의 문서가 공개 범위의 설계·검증 기록이다. 응답 형태는 계획서 7장과 `docs/api-contract.md`를 따른다.

## 화면

로컬 `docker compose` 스택에서 공공 API를 실제로 호출해 찍은 화면이다(2026-12-26, 가로 1280px).

**조회 결과**: "서울특별시 마포구 성암로 301"을 조회한 화면. 조회 성공(OK) 배너 아래에 주소 확정(PNU `1144012700115950000`), 건축물대장(표제부 기준), 토지이용계획(대표 용도지역 일반상업지역) 카드가 나온다.

![성암로 301 조회 결과 화면. 조회 성공 배너, 주소 확정, 건축물대장, 토지이용계획 카드](docs/screenshots/lookup-result.png)

**후보 선택**: "테헤란로"처럼 후보가 여럿인 검색어는 후보 선택 필요(NEED_SELECTION) 배너와 주소 후보 10건을 보여 주고, 하나를 고르면 그 필지로 조회를 이어 간다.

![테헤란로 검색 결과 화면. 후보 선택 필요 배너와 주소 후보 10건 카드](docs/screenshots/candidate-selection.png)

**공식 발급본 슬롯과 원본 JSON**: 등기부등본과 지적도 등본은 연동 예정 슬롯(NOT_INTEGRATED)으로만 표시하고, 그 아래에 API별 원본 JSON 아코디언(닫힌 상태)이 있다.

![공식 발급본 연동 예정 슬롯 2개와 닫힌 원본 JSON 아코디언 5개](docs/screenshots/official-docs-and-raw-json.png)

**매물**: 매물 목록과 등록 폼. 목록에는 검증용 매물 1건(성암로 301)과 최근 조회 상태(OK)가 보인다.

![매물 목록 화면. 검증용 매물 1건과 매물 등록 폼](docs/screenshots/properties.png)

**백오피스 대시보드**: 오늘 조회 수와 상태별 건수, 최근 24시간 실패, 최근 배치, 외부 API 3종의 최근 점검 상태, 최근 실패 5건과 최근 수집 이력 10건을 한 화면에 보여 준다.

![백오피스 대시보드 화면. 요약 카드, 외부 API 상태 카드 3개, 최근 실패와 최근 수집 이력 표](docs/screenshots/admin-dashboard.png)

**백오피스 수집 이력**: 상태·source·기간·검색어 필터와, 조회마다 전체 상태, 건축물대장·토지이용계획 상태, 응답 시간을 보여 주는 이력 목록.

![백오피스 수집 이력 목록 화면. 필터와 상태 배지가 붙은 이력 표](docs/screenshots/admin-lookups.png)

**수집 이력 상세**: 성암로 301 조회 한 건의 확정 정보, 건축물대장 대조 결과, 토지이용계획, 외부 호출 로그(오퍼레이션별 HTTP 상태, 결과 코드, 건수, 응답 시간).

![수집 이력 상세 화면. 확정 정보, 건축물대장 대조 결과, 토지이용계획, 외부 호출 로그 표](docs/screenshots/admin-lookup-detail.png)

**API 상태**: 30분마다 외부 API 3종에 표본 호출을 보내 기록한 서비스별 상태 카드와 최근 24시간 스냅샷 표. 즉시 점검은 관리자 토큰이 있어야 실행된다.

![API 상태 화면. 비어 있는 관리자 토큰 입력칸, 서비스 3종 상태 카드, 최근 24시간 스냅샷 표](docs/screenshots/admin-api-status.png)

## 고지와 한계

- 공공데이터포털·VWorld 무료 조회 API 응답이며 법적 효력이 있는 공식 발급본이 아니다.
- 공적장부 4종 중 이 프로젝트가 실조회하는 것은 무료 공공 API 2종(건축물대장, 토지이용계획)이다. 등기부등본·지적도 등본은 CODEF/대행 연동 예정 슬롯으로만 표시하고 가짜 데이터는 넣지 않는다.
- 매물 화면은 예시 데이터다. CRM 본체는 이 프로젝트 범위 밖이다.
- 백오피스에는 로그인이 없다. 쓰기 API 2개(배치 실행, API 즉시 점검)만 `ADMIN_TOKEN` 헤더로 보호하고 읽기 API는 공개다.

## 로컬 실행

필요한 것: Docker(Compose v2). 백엔드 테스트를 돌릴 때만 JDK 17 이상이 추가로 필요하다(JDK 21은 Gradle toolchain이 내려받는다).

```
cp .env.example .env
```

`.env`에 키와 `POSTGRES_PASSWORD`를 채운다(아래 환경변수 표). 키가 비어 있어도 앱은 뜨고 조회는 `CONFIG_ERROR`(503)로 답한다.

```
docker compose up -d --build
```

```
curl -s http://localhost:8000/api/health
```

- 화면: `http://localhost:8000`
- API 문서(Swagger UI): `http://localhost:8000/docs`
- 호스트 포트를 8000으로 둔 이유는 VWorld 서비스URL 등록값(`http://localhost:8000`)과 맞추기 위해서다.

정지:

```
docker compose down
```

## 테스트

```
cd backend && ./gradlew test
```

네트워크 없이 WireMock fixture와 Testcontainers PostgreSQL로 돈다(Docker 필요. Colima 소켓도 자동 인식).

```
cd frontend && npm ci && npm run build && npm run test && npm run lint
```

프론트엔드 개발 서버(5173, `/api`는 `http://localhost:8000`으로 프록시):

```
cd frontend && npm run dev
```

## 환경변수

| 변수 | 설명 |
| --- | --- |
| `DATA_GO_KR_API_KEY` | 공공데이터포털 일반 인증키(Decoding). 건축HUB 건축물대장정보 서비스(15134735) |
| `JUSO_CONFM_KEY` | 도로명주소 검색 API 승인키(confmKey) |
| `VWORLD_API_KEY` | VWorld 인증키(국가중점데이터 API, 토지이용계획 속성조회) |
| `VWORLD_DOMAIN` | VWorld 키 신청 때 등록한 서비스URL 호스트. 로컬 `localhost`, 배포 `crm.moonjong.dev` |
| `HTTP_TIMEOUT_SECONDS` | 외부 API 읽기 타임아웃(기본 15). 연결은 3초 |
| `CACHE_TTL_SECONDS` | 조회 캐시 TTL(기본 600) |
| `ADMIN_TOKEN` | 백오피스 쓰기 API 보호. 비우면 두 기능은 403 |
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | PostgreSQL. 비밀번호는 `openssl rand -base64 24` 등 랜덤 값 |

키 발급 절차는 계획서 5.2를 따른다. `.env`는 커밋하지 않는다(`.gitignore`, `.dockerignore`에 포함). `/api/health`는 키 값이 아니라 설정 여부(true/false)만 돌려준다.

## API 목차

전체 명세와 Try it out은 `/docs`. 응답은 모두 snake_case JSON이고, 오류도 같은 봉투 `{"request_id","checked_at","status":{"code","message"}}`를 쓴다.

| 메서드 · 경로 | 용도 |
| --- | --- |
| `GET /api/health` | 상태·키 설정 여부·DB |
| `GET /api/lookup?q=` 또는 `?pnu=` | 주소 확정 + 건축물대장 + 토지이용계획 전체 조회 |
| `GET /api/address/search?q=` | 주소 후보 검색 |
| `GET /api/building?pnu=` | 건축물대장만 |
| `GET /api/land-use?pnu=` | 토지이용계획만 |
| `GET/POST /api/properties`, `GET/PUT/DELETE /api/properties/{id}` | 매물 |
| `GET /api/admin/summary` | 백오피스 대시보드 |
| `GET /api/admin/lookups`, `GET /api/admin/lookups/{id}` | 수집 이력 |
| `GET /api/admin/api-status`, `POST /api/admin/api-status/probe` | API 상태(점검은 `X-Admin-Token` 필요) |
| `GET /api/admin/batches`, `POST /api/admin/batches`, `GET /api/admin/batches/{id}` | 매물 재검증 배치(실행은 `X-Admin-Token` 필요) |

상태 코드: `OK` 200, `PARTIAL` 200, `NEED_SELECTION` 200, `NOT_FOUND` 404, `TARGET_MISMATCH` 409, `INVALID_INPUT` 400, `FORBIDDEN` 403, `CONFIG_ERROR` 503, `AUTH_ERROR` 502, `RATE_LIMITED` 429, `UPSTREAM_TIMEOUT` 504, `UPSTREAM_ERROR` 502, `INTERNAL_ERROR` 500.

## 배포 (보류: EC2 + Caddy + Vercel DNS 절차만 준비)

현재 배포 보류 상태다. EC2·Elastic IP처럼 비용이 드는 리소스는 만들지 않았고, `crm.moonjong.dev`는 아직 열려 있지 않다. 아래는 배포하게 될 때 쓸 절차(계획서 9.4)이며, 설정 파일은 `docker-compose.prod.yml`, `deploy/Caddyfile`이다.

1. EC2: `ap-northeast-2`, Ubuntu 24.04 LTS, 소형 인스턴스. Security Group 인바운드는 22(내 IP만), 80, 443. Elastic IP 연결.
2. 서버에 Docker 설치:

```
sudo apt-get update && sudo apt-get install -y docker.io docker-compose-v2 git
```

```
sudo usermod -aG docker $USER
```

다시 로그인한다.

3. 코드와 `.env`: 저장소를 clone하고 `cp .env.example .env` 후 서버용 값으로 채운다. `VWORLD_DOMAIN=crm.moonjong.dev`, 배포용 `VWORLD_API_KEY`(VWorld에 `https://crm.moonjong.dev` 서비스URL 등록), `POSTGRES_PASSWORD`·`ADMIN_TOKEN`은 랜덤 값.
4. Vercel DNS: Vercel Dashboard → Domains → `moonjong.dev` → DNS Records에 Type `A`, Name `crm`, Value `<Elastic IP>`, TTL 60.
5. 전파 확인(Elastic IP가 나와야 한다):

```
dig +short crm.moonjong.dev
```

6. 기동(Caddy가 인증서를 자동 발급한다. DNS가 먼저 서버를 가리켜야 한다):

```
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build
```

```
docker compose -f docker-compose.yml -f docker-compose.prod.yml logs -f caddy
```

7. 확인:

```
curl -sI https://crm.moonjong.dev
```

```
curl -s https://crm.moonjong.dev/api/health
```

`config` 4개 true, `db` up, `/docs` 접근, 실주소 1건 조회. VWorld가 `INCORRECT_KEY(22)`를 내면 서비스URL·활용 API(국가중점데이터)·`VWORLD_DOMAIN`·키 만료일을 확인한다.

운영 명령:

```
git pull && docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build
```

```
docker compose exec db pg_dump -U crmledger crmledger > backup-$(date -I).sql
```

배포 전 체크는 계획서 9.6. 대안 경로(ALB + ACM, Vercel 정적 + EC2 API, Cloudflare)는 계획서 9.5.

## 검증 결과

`docs/PoC-검증결과.md`(계획서 11.3 양식). 백엔드 설계 메모와 계획서와 다른 점은 `docs/backend-notes.md`.

참고: 계획서 7.2·11.1의 N1 예시 PNU `11440127001159500000`은 20자리 오기다. 4.2 규칙의 결과는 `1144012700115950000`(19자리)이고, 실제 건축HUB 응답으로도 이 값이 맞음을 확인했다.

## 저장소 구조

```
backend/    Spring Boot (dev.moonjong.crmledger: config, common, address, building, landuse, lookup, property, history, status, batch)
frontend/   Vue 3 SPA (프론트오피스 /, /properties / 백오피스 /admin/*), nginx/default.conf
deploy/     Caddyfile
docs/       api-contract.md, backend-notes.md, PoC-검증결과.md, hand-coding-log.md(Phase 2 양식), screenshots/(README 화면)
```

Phase 2(손코딩 고도화) 확장 자리는 코드에 `Phase 2:` 주석으로만 표시했다. 기록은 `docs/hand-coding-log.md`.

## 브랜치 정책

| 브랜치 | 용도 |
| --- | --- |
| `main` | 배포·릴리스 기준(기본 브랜치) |
| `develop` | 개발 통합 |
| `feature/<주제>` | 작업 단위. `develop`에서 분기해 PR로 `develop`에 합친다 |

- `main`과 `develop`은 보호 브랜치다. 직접 push·force push·삭제가 막혀 있고 PR로만 합친다(관리자 포함).
- 릴리스는 `develop`에서 `main`으로 PR을 연다. 합친 feature 브랜치는 자동 삭제된다.
