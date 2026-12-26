---
title: "부동산 CRM 공적장부 조회 검증 결과"
date: 2026-12-26
tags: [포트폴리오, PoC, 검증]
---

# 부동산 CRM 공적장부 조회 검증 결과

기준: 작업계획서 11장(검증 시나리오와 수용 기준).
상태(2026-12-26): 실제 키 3종으로 11장 시나리오 실호출 검증 완료(로컬). 배포 검증(5장)은 배포 보류로 진행하지 않았다.

## 1. 모의 테스트 (키 없이, 네트워크 없이)

| 항목 | 명령 | 결과 | 확인 일시 |
| --- | --- | --- | --- |
| 백엔드 단위·통합 테스트 | `cd backend && ./gradlew test` | 79건 통과(실패 0) | 2026-12-26 |
| 프론트엔드 빌드 | `cd frontend && npm run build` | 통과 | 2026-12-26 |
| 프론트엔드 테스트 | `cd frontend && npm run test` | 65건 통과 | 2026-12-26 |
| 로컬 기동 | `docker compose up -d --build` → `curl -s http://localhost:8000/api/health` | db·backend healthy, `/`·`/properties`·`/admin`·`/api/health`·`/api/properties` 200, `/docs` 302 → Swagger 200 | 2026-12-26 |

빌드와 lint도 통과했다. 4장의 수정(접함 구분, 산 지번 표기)을 반영한 뒤 백엔드·프론트엔드 테스트, 빌드, lint를 다시 돌려 모두 통과했다.

## 2. 실주소 검증 (11.1, 키 입력 후)

2026-12-26, `http://localhost:8000`, 실제 키 3종과 ADMIN_TOKEN 설정 상태에서 측정.

| 입력 | 확정 PNU | building.status | land_use.status | 전체 status | 응답 시간(ms) | 비고 |
| --- | --- | --- | --- | --- | --- | --- |
| N1 서울특별시 마포구 성암로 301 | 1144012700115950000 | OK(표제부 1건, 총괄표제부 0건) | OK(10건, 대표 일반상업지역) | OK 200 | 378 | 지번 서울특별시 마포구 상암동 1595. 계획서 예시 PNU 20자리는 오기 |
| N2 서울특별시 종로구 청운동 1번지 | 1111010100100010000 | OK(총괄표제부 기준, 표제부 10건, 공동주택 128세대) | OK(17건, 대표 제1종일반주거지역) | 주소 입력 시 NEED_SELECTION 200(후보 3건: 청운동 1, 청운동 산1-1, 청운동 15) → 청운동 1 선택 후 OK 200 | 44 / 183 | 지번 문자열이 정확히 같은 후보가 첫 번째로 정렬됨 |
| N3 서울특별시 중랑구 상봉동 83-8 | 1126010200100830008 | NOT_FOUND(대장 0건) | OK(10건, 대표 일반상업지역, 포함 8·저촉 2) | 주소 입력 시 NOT_FOUND 404(도로명주소 검색 0건) / PNU 직접 조회 시 PARTIAL 200 | 39 / 104 | 계획서 11.1 안내대로 PNU 직접 호출로 확인. 건물 없는 필지는 도로명주소 검색에 나오지 않는 것으로 보임(추정) |
| E3 청운동 산1-1 (N2 후보 목록에서 확보) | 1111010100200010001 | OK(표제부 1건) | OK(27건) | OK 200 | 219 | plat_gb_cd 1, PNU 11번째 자리 `2` 확인 |

## 2-1. 건축HUB 단독 실호출 (`GET /api/building?pnu=`, 2026-12-26)

도로명주소 키 수정 전에 PNU로 건축물대장만 먼저 확인한 기록이다.

| 필지 | PNU | 전체 status | building.status | 요약 기준 | 표제부 건수 | 요약 | 응답 시간(ms) |
| --- | --- | --- | --- | --- | --- | --- | --- |
| N1 상암동 1595 | 1144012700115950000 | OK 200 | OK | 표제부(총괄표제부 0건) | 1 | 한국지역정보개발원, 교육연구시설, 연면적 21821.55㎡, 지상 12층·지하 4층, 사용승인 2015-12-18 | 149 |
| N2 청운동 1번지 | 1111010100100010000 | OK 200 | OK | 총괄표제부 | 10 | 공동주택, 연면적 51001.73㎡ | 78 |
| N3 상봉동 83-8 | 1126010200100830008 | NOT_FOUND 404 | NOT_FOUND | — | 0 | 등록된 건축물대장이 없습니다. (계획서 기대대로 대장 0건) | 57 |

N1 결과로 계획서 예시 PNU(20자리)가 오기이고 19자리 `1144012700115950000`이 맞음을 확인했다. 실제 0건 응답은 `items: {"item": []}` 형태였다.

## 3. 예외 케이스 (11.2)

| # | 기대 | 실제 | 비고 |
| --- | --- | --- | --- |
| E1 없는 주소 | NOT_FOUND 404 | NOT_FOUND 404 (41ms) | |
| E2 테헤란로 | NEED_SELECTION 200 | NEED_SELECTION 200, 후보 10건(countPerPage 10) | |
| E3 산 지번 필지 | plat_gb_cd 1, PNU 11번째 자리 2 | 2장 참조 | |
| E4 키 하나 제거 | CONFIG_ERROR 503 | 키 미설정 상태(초기 기동)에서 CONFIG_ERROR 503 확인, `/api/health` 해당 항목 false | 통합 테스트로도 검증 |
| E5 잘못된 키 | AUTH_ERROR 502 | AUTH_ERROR 502. 도로명주소 키 끝 '=' 누락 상태에서 Juso E0001, 건축HUB 키에 '='가 잘못 붙은 상태에서 resultCode 30 SERVICE_KEY_IS_NOT_REGISTERED_ERROR 실측 | 이때 토지이용계획은 정상 표시되고 전체 PARTIAL(실패 격리 실측) |
| E6 업스트림 500·타임아웃(모의) | UPSTREAM_ERROR / UPSTREAM_TIMEOUT, 다른 쪽 정상이면 PARTIAL | 통합 테스트(WireMock)로 검증: 건축HUB 500(재시도 3회)·토지이용 타임아웃 각각 PARTIAL | |
| E7 대장 0건 필지 | PARTIAL + building NOT_FOUND | N3(상봉동 83-8) PNU 조회로 PARTIAL + building NOT_FOUND "등록된 건축물대장이 없습니다." 실측 | |
| E8 bun/ji 불일치(fixture) | TARGET_MISMATCH 409 | 통합 테스트(fixture)로 TARGET_MISMATCH 409 검증 | 실호출에서는 불일치 사례 없음(excluded_count 0) |
| E9 빈 검색어 | INVALID_INPUT 400 | INVALID_INPUT 400 (로컬 실측) | |
| E10 아파트 단지 | OK, 총괄표제부 + 동별 | N2 청운동 1번지(공동주택) OK. 총괄표제부 요약 + 동별 표제부 10건(예: 5동 공동주택 5653.83㎡ 3층 1988-11-11) | |
| E11 pnu=123 | INVALID_INPUT 400 | INVALID_INPUT 400 (로컬 실측) | |
| E12 DB 중지 후 조회 | 조회 응답 정상, storage_error 로그 | DB 컨테이너 중지 상태에서 PNU 조회 200 OK, 로그에 storage_error만 남음, `/api/health` db down → 재기동 후 up | |
| E13 매물 재검증 배치 | 202 → SUCCESS/PARTIAL/FAILED | 매물 1건 등록 후 `POST /api/admin/batches` 202 QUEUED → batch 1 SUCCESS(대상 1, 성공 1, 실패 0) | 잘못된 토큰은 403 |
| E14 ADMIN_TOKEN 미설정 배치 요청 | 403 | FORBIDDEN 403 (로컬 실측) | |

API 상태 즉시 점검(`POST /api/admin/api-status/probe`) 결과: JUSO UP(35ms, 0), BUILDING_HUB UP(49ms, 00), VWORLD UP(105ms). 대시보드 summary 집계도 정상 응답했다.

## 4. 실측으로 확인한 계획서와 다른 점

1. VWorld `cnflcAtNm` 값은 포함(cnflcAt 1)·저촉(2) 외에 접함(3)도 온다(N1: 중로2류, 완충녹지 / E3). 화면 토지이용계획 카드에 접함 묶음을 추가했다. 응답의 included/conflict 배열은 계획서 6.3대로 포함·저촉만 담고, 접함은 items에만 있다.
2. VWorld `mnnmSlno`는 산 필지도 '산' 없이 "1-1"로 온다(대장 platPlc는 "산1-1번지"). PNU만으로 조회할 때 PNU 11번째 자리가 2이면 지번 앞에 산을 붙이도록 고쳤다.
3. 계획서 예시 PNU `11440127001159500000`(20자리)은 오기이고, 실측값은 `1144012700115950000`이다.
4. N3 상봉동 83-8은 도로명주소 검색 결과가 0건이라 주소 입력으로는 NOT_FOUND가 나온다. PNU 직접 조회로 확인했다.
5. 토지이용계획 `lastUpdtDt`는 현재 2026-12-06이다(계획서 예시 2022-07-14보다 최신).
6. 실제 0건 응답 형태는 `items: {"item": []}`였다.
7. 키 입력 시 주의: 도로명주소 승인키는 끝이 '='로 끝나는 40자 값이다. 복사할 때 '='가 빠지면 E0001이 난다.

## 5. 배포 검증 (9.6, 11.3-7) — 보류

상태: 보류(2026-12-26). 비용이 드는 인프라(EC2 등)를 아직 쓰지 않기로 해 배포하지 않았다. 아래 표는 배포하게 될 때 채울 양식으로 남겨 둔다.

| 항목 | 결과 | 확인 일시 |
| --- | --- | --- |
| `https://crm.moonjong.dev` HTTPS 200 | 보류 | |
| HTTP→HTTPS 리다이렉트 | 보류 | |
| `/api/health` config 4개 true, db up | 보류 (로컬에서는 확인됨, 1장) | |
| `/docs` 접근 | 보류 (로컬에서는 확인됨, 1장) | |
| VWorld INCORRECT_KEY(22) 없음 | 보류 (로컬 `VWORLD_DOMAIN=localhost`에서는 없음) | |
| 컨테이너 재시작 후 이력 유지 | 보류 | |
