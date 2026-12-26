# API 계약 (Phase 1)

기준 문서: `~/SecondBrain/10_Projects/160247-부동산CRM-공적장부-PoC-작업계획서.md` 6장·7장.
이 파일은 계획서가 형태를 정하지 않은 엔드포인트(매물·백오피스)의 응답 모양을 고정해, 백엔드와 프론트엔드가 같은 계약을 쓰게 한다.
계획서와 겹치는 부분은 계획서가 우선한다. JSON 키는 모두 snake_case다(외부 원문 `raw` 안의 키는 원문 그대로).

## 1. 공통

- 응답 헤더 `X-Request-Id`(8자리 hex). 바디에도 `request_id`.
- 시각은 ISO-8601 오프셋 포함(`2026-12-27T10:00:00+09:00`, Asia/Seoul).
- 오류 봉투(모든 오류 공통, 계획서 7.7):

```
{"request_id":"1f2e3d4c","checked_at":"...","status":{"code":"INVALID_INPUT","message":"..."}}
```

- 상태 코드와 HTTP: 계획서 6.4(1) 표 그대로. 추가 1건: `FORBIDDEN`(403) — `ADMIN_TOKEN` 미설정 또는 `X-Admin-Token` 불일치(계획서 7.9).

## 2. 조회 계열 (계획서 그대로)

| 엔드포인트 | 바디 |
| --- | --- |
| `GET /api/health` | 계획서 7.3 그대로(봉투 없음) |
| `GET /api/lookup` | 계획서 7.2 그대로. `building`/`land_use`는 6.2/6.3 모양이며, 이 응답 안에서는 각 객체의 `raw`를 생략한다(최상위 `raw`에 4개 원문이 있다) |
| `GET /api/address/search` | `{request_id, checked_at, status, query:{q}, candidates:[Candidate], raw:{juso}}` — 결과 1건이어도 `OK` + 후보 1개, 0건이면 `NOT_FOUND`(404) |
| `GET /api/building` | `{request_id, checked_at, status, query:{pnu, sigungu_cd, bjdong_cd, plat_gb_cd, bun, ji}, building}` — `building`은 6.2 모양(raw 포함) |
| `GET /api/land-use` | `{request_id, checked_at, status, query:{pnu}, land_use}` — `land_use`는 6.3 모양(raw 포함) |

조회 계열 쿼리 파라미터(정확한 이름):

- `GET /api/lookup`: `q`(주소) 또는 `pnu`(19자리) 중 하나 필수. 후보 선택 후에는 `pnu`와 함께 `jibun`, `road`, `building_name`(별칭 `buildingName`도 허용)을 넘긴다. 매물에서 시작한 조회는 `propertyId`(없는 매물이면 `NOT_FOUND` 404). 선택 `source`=`FRONT`(기본)|`ADMIN` — 이력의 source 구분용.
- `GET /api/address/search`: `q`, `count`(기본 10, 1~100), 선택 `source`.
- `GET /api/building`: `pnu` 또는 `sigunguCd`·`bjdongCd`·`platGbCd`(기본 0)·`bun`·`ji`, 선택 `source`.
- `GET /api/land-use`: `pnu`, 선택 `source`.
- `resolved`에는 계획서 7.2 필드에 더해 6.1의 확정 정보인 `emd_name`(법정동명)·`building_mgmt_no`(건물관리번호)가 있다(PNU 직접 조회면 null).

단독 조회(`/api/building`, `/api/land-use`)의 전체 `status.code`는 서비스 상태에서 이렇게 옮긴다:
`OK`→`OK`(200), `NOT_FOUND`→`NOT_FOUND`(404), `MISMATCH`→`TARGET_MISMATCH`(409), `AUTH_ERROR`→`AUTH_ERROR`(502), `RATE_LIMITED`→`RATE_LIMITED`(429), `TIMEOUT`→`UPSTREAM_TIMEOUT`(504), `ERROR`→`UPSTREAM_ERROR`(502), `NOT_CONFIGURED`→`CONFIG_ERROR`(503).

`Candidate` (`candidates[]` 원소):

```
{"road_address","jibun_address","building_name","zip_code","adm_cd","sigungu_cd","bjdong_cd",
 "plat_gb_cd","plat_gb_label","bun","ji","pnu","emd_name","building_mgmt_no","is_apartment_complex","raw":{...juso 원소}}
```

`building` 추가 필드: `message`(string|null), `excluded_count`(int), `warnings`(string[]).
`land_use` 추가 필드: `message`(string|null), `warnings`(string[]).
`summary`의 필드는 계획서 6.2 예시 + `regstr_kind`, `etc_purps`, `roof`, `vl_rat_estm_tot_area`, `tot_dong_tot_area`, `fmly_cnt`, `ho_cnt`, `atch_bld_cnt`, `ride_use_elvt_cnt`, `pms_day`, `stcns_day`, `crtn_day`, `rserthqk_ablty`, `plat_plc`, `new_plat_plc`. 없는 값은 `null`.
`titles[]`/`recap[]` 원소: `{bld_nm, dong_nm, main_purps, plat_plc, new_plat_plc, plat_area, tot_area, grnd_flr_cnt, ugrnd_flr_cnt, use_apr_day}`.

## 3. 매물·백오피스 공통 봉투

성공 응답은 `{request_id, checked_at, status:{code:"OK", message}, data}`. `DELETE`는 204(바디 없음).
페이지 목록의 `data`는 `PageResponse`: `{items:[], page, size, total_elements, total_pages}` (`page`는 0부터).

## 4. 매물

`Property`:

```
{"id","name","address","dong_ho","memo","pnu","road_address","jibun_address","created_at","updated_at",
 "last_lookup": {"id","status_code","checked_at"} | null}
```

- `GET /api/properties?page=0&size=20&keyword=` → `data: PageResponse<Property>` (keyword는 name·address 부분 일치)
- `POST /api/properties` body `{name, address, dong_ho, memo}` → 201, `data: Property`. name·address 필수(공백 불가), name ≤200, address ≤300, dong_ho ≤50
- `GET /api/properties/{id}` → `data: {property: Property, recent_lookups: [LookupRow]}` (최신 10건). 없으면 `NOT_FOUND`(404)
- `PUT /api/properties/{id}` → `data: Property`
- `DELETE /api/properties/{id}` → 204

요청 바디 JSON도 snake_case(`dong_ho`)다.

## 5. 백오피스

`LookupRow` (목록 행):

```
{"id","request_id","source","property_id","query_type","query_text","selected_pnu","road_address","jibun_address",
 "status_code","status_message","building_status","land_use_status","elapsed_ms","checked_at"}
```

- `GET /api/admin/lookups?status=&source=&from=&to=&q=&page=0&size=20` → `data: PageResponse<LookupRow>`. `from`/`to`는 `YYYY-MM-DD`(Asia/Seoul, to 포함). `q`는 query_text·주소·PNU·request_id 부분 일치
- `GET /api/admin/lookups/{id}` → `data: LookupDetail`

```
LookupDetail = LookupRow + {
  "building_name","zip_code","adm_cd","sigungu_cd","bjdong_cd","plat_gb_cd","bun","ji","is_apartment_complex","storage_ok",
  "candidates": [{"seq","road_address","jibun_address","building_name","zip_code","pnu","adm_cd","plat_gb_cd","bun","ji"}],
  "building": null | {"status","summary_basis","message","excluded_count","summary":{...6.2 summary 필드},
                      "titles":[{"kind":"RECAP|TITLE","bld_nm","dong_nm","main_purps","plat_plc","new_plat_plc","plat_area","tot_area","grnd_flr_cnt","ugrnd_flr_cnt","use_apr_day"}]},
  "land_use": null | {"status","pnu","representative":[string],"updated_at","message",
                      "items":[{"seq","name","code","cnflc","updated"}]},
  "api_calls": [{"service","operation","http_status","result_code","item_count","elapsed_ms","error_code","called_at"}],
  "raw": {"juso","getBrRecapTitleInfo","getBrTitleInfo","getLandUseAttr"}
}
```

- `GET /api/admin/summary` → 대시보드용

```
data: {"today_count", "status_counts": {"OK":n, "PARTIAL":n, ...}(오늘 기준), "failures_24h",
       "latest_batch": BatchJob | null, "api_status": [ApiStatus](서비스 3종 최신),
       "recent": [LookupRow](10건), "recent_failures": [LookupRow](5건, status_code가 OK·PARTIAL·NEED_SELECTION이 아닌 것)}
```

`ApiStatus`: `{"service":"JUSO|BUILDING_HUB|VWORLD","status":"UP|DOWN|DEGRADED|CONFIG_MISSING|UNKNOWN","latency_ms","result_code","message","checked_at"}` (점검 기록이 없으면 `UNKNOWN`, 나머지 null)

- `GET /api/admin/api-status?hours=24` → `data: {"latest":[ApiStatus](3종), "history":[ApiStatus](최근 hours시간, 최신순), "error_counts": {"JUSO":n,"BUILDING_HUB":n,"VWORLD":n}(api_call_log에서 최근 hours시간 error_code 있는 건)}`
- `POST /api/admin/api-status/probe` (헤더 `X-Admin-Token`) → 200, `data`는 위와 같은 모양

`BatchJob`: `{"id","job_type","status","trigger_type","target_count","success_count","failure_count","message","started_at","finished_at","created_at"}`

- `GET /api/admin/batches?page=0&size=20` → `data: PageResponse<BatchJob>` (최신순)
- `POST /api/admin/batches` body `{"job_type":"PROPERTY_REVERIFY"}` (헤더 `X-Admin-Token`) → 202, `data: BatchJob`(status `QUEUED`). 이미 실행 중이면 409 `{"status":{"code":"CONFLICT", ...}}` 대신 계획서 코드 범위를 지키기 위해 `INVALID_INPUT`(400) + 메시지 "이미 실행 중인 배치가 있습니다"
- `GET /api/admin/batches/{id}` → `data: BatchJob + {"items":[{"seq","property_id","property_name","lookup_history_id","status":"SUCCESS|FAILED|SKIPPED","message","elapsed_ms"}]}`
