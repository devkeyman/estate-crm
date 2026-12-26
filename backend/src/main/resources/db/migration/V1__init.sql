-- 160247 공적장부 조회 PoC 초기 스키마(계획서 7.5). 스키마 주인은 Flyway, JPA는 validate만 한다.
-- 계획서 표에서 더한 컬럼: building_snapshot.plat_plc / new_plat_plc(요약 대지위치), batch_job.created_at(api-contract.md BatchJob).

CREATE TABLE property (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(200) NOT NULL,
    address       VARCHAR(300) NOT NULL,
    dong_ho       VARCHAR(50),
    pnu           CHAR(19),
    road_address  VARCHAR(300),
    jibun_address VARCHAR(300),
    memo          TEXT,
    version       BIGINT       NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE lookup_history (
    id                   BIGSERIAL PRIMARY KEY,
    request_id           CHAR(8)      NOT NULL UNIQUE,
    source               VARCHAR(10)  NOT NULL,
    property_id          BIGINT       REFERENCES property (id) ON DELETE SET NULL,
    query_type           VARCHAR(10)  NOT NULL,
    query_text           VARCHAR(300),
    selected_pnu         CHAR(19),
    road_address         VARCHAR(300),
    jibun_address        VARCHAR(300),
    building_name        VARCHAR(200),
    zip_code             VARCHAR(10),
    adm_cd               CHAR(10),
    sigungu_cd           CHAR(5),
    bjdong_cd            CHAR(5),
    plat_gb_cd           CHAR(1),
    bun                  CHAR(4),
    ji                   CHAR(4),
    is_apartment_complex CHAR(1),
    status_code          VARCHAR(30)  NOT NULL,
    status_message       VARCHAR(500),
    building_status      VARCHAR(20),
    land_use_status      VARCHAR(20),
    elapsed_ms           INTEGER,
    checked_at           TIMESTAMPTZ  NOT NULL,
    raw_juso             JSONB,
    raw_recap            JSONB,
    raw_title            JSONB,
    raw_landuse          JSONB,
    storage_ok           BOOLEAN
);

CREATE INDEX idx_lookup_history_checked_at ON lookup_history (checked_at DESC);
CREATE INDEX idx_lookup_history_status_code ON lookup_history (status_code);
CREATE INDEX idx_lookup_history_selected_pnu ON lookup_history (selected_pnu);
CREATE INDEX idx_lookup_history_property_id ON lookup_history (property_id);

CREATE TABLE lookup_candidate (
    id                BIGSERIAL PRIMARY KEY,
    lookup_history_id BIGINT NOT NULL REFERENCES lookup_history (id) ON DELETE CASCADE,
    seq               INTEGER NOT NULL,
    road_address      VARCHAR(300),
    jibun_address     VARCHAR(300),
    building_name     VARCHAR(200),
    zip_code          VARCHAR(10),
    pnu               CHAR(19),
    adm_cd            CHAR(10),
    plat_gb_cd        CHAR(1),
    bun               CHAR(4),
    ji                CHAR(4),
    raw               JSONB
);

CREATE INDEX idx_lookup_candidate_history ON lookup_candidate (lookup_history_id);

CREATE TABLE building_snapshot (
    id                   BIGSERIAL PRIMARY KEY,
    lookup_history_id    BIGINT NOT NULL UNIQUE REFERENCES lookup_history (id) ON DELETE CASCADE,
    status               VARCHAR(20) NOT NULL,
    summary_basis        VARCHAR(20),
    message              VARCHAR(500),
    excluded_count       INTEGER,
    bld_nm               VARCHAR(200),
    regstr_gb            VARCHAR(50),
    regstr_kind          VARCHAR(50),
    main_purps           VARCHAR(100),
    etc_purps            VARCHAR(500),
    strct                VARCHAR(100),
    roof                 VARCHAR(100),
    plat_plc             VARCHAR(300),
    new_plat_plc         VARCHAR(300),
    plat_area            NUMERIC(14, 2),
    arch_area            NUMERIC(14, 2),
    tot_area             NUMERIC(14, 2),
    vl_rat_estm_tot_area NUMERIC(14, 2),
    tot_dong_tot_area    NUMERIC(14, 2),
    bc_rat               NUMERIC(10, 2),
    vl_rat               NUMERIC(10, 2),
    heit                 NUMERIC(10, 2),
    grnd_flr_cnt         INTEGER,
    ugrnd_flr_cnt        INTEGER,
    hhld_cnt             INTEGER,
    fmly_cnt             INTEGER,
    ho_cnt               INTEGER,
    atch_bld_cnt         INTEGER,
    ride_use_elvt_cnt    INTEGER,
    use_apr_day          DATE,
    pms_day              DATE,
    stcns_day            DATE,
    crtn_day             DATE,
    rserthqk_dsgn_apply  VARCHAR(50),
    rserthqk_ablty       VARCHAR(50)
);

CREATE TABLE building_title (
    id                   BIGSERIAL PRIMARY KEY,
    building_snapshot_id BIGINT NOT NULL REFERENCES building_snapshot (id) ON DELETE CASCADE,
    kind                 VARCHAR(10) NOT NULL,
    bld_nm               VARCHAR(200),
    dong_nm              VARCHAR(100),
    main_purps           VARCHAR(100),
    plat_plc             VARCHAR(300),
    new_plat_plc         VARCHAR(300),
    plat_area            NUMERIC(14, 2),
    tot_area             NUMERIC(14, 2),
    grnd_flr_cnt         INTEGER,
    ugrnd_flr_cnt        INTEGER,
    use_apr_day          DATE,
    raw                  JSONB
);

CREATE INDEX idx_building_title_snapshot ON building_title (building_snapshot_id);

CREATE TABLE land_use_snapshot (
    id                BIGSERIAL PRIMARY KEY,
    lookup_history_id BIGINT NOT NULL UNIQUE REFERENCES lookup_history (id) ON DELETE CASCADE,
    status            VARCHAR(20) NOT NULL,
    pnu               CHAR(19),
    representative    VARCHAR(200),
    updated_at        DATE,
    message           VARCHAR(500)
);

CREATE TABLE land_use_item (
    id                   BIGSERIAL PRIMARY KEY,
    land_use_snapshot_id BIGINT NOT NULL REFERENCES land_use_snapshot (id) ON DELETE CASCADE,
    seq                  INTEGER NOT NULL,
    name                 VARCHAR(200),
    code                 VARCHAR(20),
    cnflc                VARCHAR(10),
    updated              DATE
);

CREATE INDEX idx_land_use_item_snapshot ON land_use_item (land_use_snapshot_id);

-- 외부 호출 로그. 키·요청 URL 전체·원문 본문은 저장하지 않는다.
CREATE TABLE api_call_log (
    id          BIGSERIAL PRIMARY KEY,
    request_id  CHAR(8)     NOT NULL,
    service     VARCHAR(20) NOT NULL,
    operation   VARCHAR(40) NOT NULL,
    http_status INTEGER,
    result_code VARCHAR(20),
    item_count  INTEGER,
    elapsed_ms  INTEGER,
    error_code  VARCHAR(30),
    called_at   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_api_call_log_called_at ON api_call_log (called_at DESC);
CREATE INDEX idx_api_call_log_service_called_at ON api_call_log (service, called_at DESC);
CREATE INDEX idx_api_call_log_request_id ON api_call_log (request_id);

CREATE TABLE api_status_snapshot (
    id          BIGSERIAL PRIMARY KEY,
    service     VARCHAR(20) NOT NULL,
    status      VARCHAR(20) NOT NULL,
    latency_ms  INTEGER,
    result_code VARCHAR(20),
    message     VARCHAR(300),
    checked_at  TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_api_status_snapshot_service_checked_at ON api_status_snapshot (service, checked_at DESC);

CREATE TABLE batch_job (
    id            BIGSERIAL PRIMARY KEY,
    job_type      VARCHAR(40) NOT NULL,
    status        VARCHAR(20) NOT NULL,
    trigger_type  VARCHAR(10) NOT NULL,
    target_count  INTEGER     NOT NULL DEFAULT 0,
    success_count INTEGER     NOT NULL DEFAULT 0,
    failure_count INTEGER     NOT NULL DEFAULT 0,
    message       VARCHAR(500),
    started_at    TIMESTAMPTZ,
    finished_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE batch_job_item (
    id                BIGSERIAL PRIMARY KEY,
    batch_job_id      BIGINT      NOT NULL REFERENCES batch_job (id) ON DELETE CASCADE,
    seq               INTEGER     NOT NULL,
    property_id       BIGINT,
    lookup_history_id BIGINT,
    status            VARCHAR(20) NOT NULL,
    message           VARCHAR(300),
    elapsed_ms        INTEGER
);

CREATE INDEX idx_batch_job_item_job ON batch_job_item (batch_job_id);
