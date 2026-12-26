package dev.moonjong.crmledger.history;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.common.ServiceStatus;
import dev.moonjong.crmledger.common.StatusCode;
import dev.moonjong.crmledger.history.LookupSource;
import dev.moonjong.crmledger.history.QueryType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 조회·수집 이력(lookup_history). 외부 원문은 성공·실패 모두 jsonb로 남긴다. */
@Entity
@Table(name = "lookup_history")
public class LookupHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "request_id", length = 8, nullable = false)
    private String requestId;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", length = 10, nullable = false)
    private LookupSource source;

    @Column(name = "property_id")
    private Long propertyId;

    @Enumerated(EnumType.STRING)
    @Column(name = "query_type", length = 10, nullable = false)
    private QueryType queryType;

    @Column(name = "query_text", length = 300)
    private String queryText;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "selected_pnu", length = 19)
    private String selectedPnu;

    @Column(name = "road_address", length = 300)
    private String roadAddress;

    @Column(name = "jibun_address", length = 300)
    private String jibunAddress;

    @Column(name = "building_name", length = 200)
    private String buildingName;

    @Column(name = "zip_code", length = 10)
    private String zipCode;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "adm_cd", length = 10)
    private String admCd;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "sigungu_cd", length = 5)
    private String sigunguCd;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "bjdong_cd", length = 5)
    private String bjdongCd;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "plat_gb_cd", length = 1)
    private String platGbCd;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "bun", length = 4)
    private String bun;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ji", length = 4)
    private String ji;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "is_apartment_complex", length = 1)
    private String isApartmentComplex;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_code", length = 30, nullable = false)
    private StatusCode statusCode;

    @Column(name = "status_message", length = 500)
    private String statusMessage;

    @Enumerated(EnumType.STRING)
    @Column(name = "building_status", length = 20)
    private ServiceStatus buildingStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "land_use_status", length = 20)
    private ServiceStatus landUseStatus;

    @Column(name = "elapsed_ms")
    private Integer elapsedMs;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_juso", columnDefinition = "jsonb")
    private JsonNode rawJuso;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_recap", columnDefinition = "jsonb")
    private JsonNode rawRecap;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_title", columnDefinition = "jsonb")
    private JsonNode rawTitle;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw_landuse", columnDefinition = "jsonb")
    private JsonNode rawLanduse;

    @Column(name = "storage_ok")
    private Boolean storageOk;

    @OneToMany(mappedBy = "history", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("seq ASC")
    private List<LookupCandidate> candidates = new ArrayList<>();

    @OneToOne(mappedBy = "history", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private BuildingSnapshot buildingSnapshot;

    @OneToOne(mappedBy = "history", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private LandUseSnapshot landUseSnapshot;

    protected LookupHistory() {
    }

    public static LookupHistory create() {
        return new LookupHistory();
    }

    public Long getId() {
        return id;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public LookupSource getSource() {
        return source;
    }

    public void setSource(LookupSource source) {
        this.source = source;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(Long propertyId) {
        this.propertyId = propertyId;
    }

    public QueryType getQueryType() {
        return queryType;
    }

    public void setQueryType(QueryType queryType) {
        this.queryType = queryType;
    }

    public String getQueryText() {
        return queryText;
    }

    public void setQueryText(String queryText) {
        this.queryText = queryText;
    }

    public String getSelectedPnu() {
        return selectedPnu;
    }

    public void setSelectedPnu(String selectedPnu) {
        this.selectedPnu = selectedPnu;
    }

    public String getRoadAddress() {
        return roadAddress;
    }

    public void setRoadAddress(String roadAddress) {
        this.roadAddress = roadAddress;
    }

    public String getJibunAddress() {
        return jibunAddress;
    }

    public void setJibunAddress(String jibunAddress) {
        this.jibunAddress = jibunAddress;
    }

    public String getBuildingName() {
        return buildingName;
    }

    public void setBuildingName(String buildingName) {
        this.buildingName = buildingName;
    }

    public String getZipCode() {
        return zipCode;
    }

    public void setZipCode(String zipCode) {
        this.zipCode = zipCode;
    }

    public String getAdmCd() {
        return admCd;
    }

    public void setAdmCd(String admCd) {
        this.admCd = admCd;
    }

    public String getSigunguCd() {
        return sigunguCd;
    }

    public void setSigunguCd(String sigunguCd) {
        this.sigunguCd = sigunguCd;
    }

    public String getBjdongCd() {
        return bjdongCd;
    }

    public void setBjdongCd(String bjdongCd) {
        this.bjdongCd = bjdongCd;
    }

    public String getPlatGbCd() {
        return platGbCd;
    }

    public void setPlatGbCd(String platGbCd) {
        this.platGbCd = platGbCd;
    }

    public String getBun() {
        return bun;
    }

    public void setBun(String bun) {
        this.bun = bun;
    }

    public String getJi() {
        return ji;
    }

    public void setJi(String ji) {
        this.ji = ji;
    }

    public String getIsApartmentComplex() {
        return isApartmentComplex;
    }

    public void setIsApartmentComplex(String isApartmentComplex) {
        this.isApartmentComplex = isApartmentComplex;
    }

    public StatusCode getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(StatusCode statusCode) {
        this.statusCode = statusCode;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }

    public ServiceStatus getBuildingStatus() {
        return buildingStatus;
    }

    public void setBuildingStatus(ServiceStatus buildingStatus) {
        this.buildingStatus = buildingStatus;
    }

    public ServiceStatus getLandUseStatus() {
        return landUseStatus;
    }

    public void setLandUseStatus(ServiceStatus landUseStatus) {
        this.landUseStatus = landUseStatus;
    }

    public Integer getElapsedMs() {
        return elapsedMs;
    }

    public void setElapsedMs(Integer elapsedMs) {
        this.elapsedMs = elapsedMs;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }

    public void setCheckedAt(Instant checkedAt) {
        this.checkedAt = checkedAt;
    }

    public JsonNode getRawJuso() {
        return rawJuso;
    }

    public void setRawJuso(JsonNode rawJuso) {
        this.rawJuso = rawJuso;
    }

    public JsonNode getRawRecap() {
        return rawRecap;
    }

    public void setRawRecap(JsonNode rawRecap) {
        this.rawRecap = rawRecap;
    }

    public JsonNode getRawTitle() {
        return rawTitle;
    }

    public void setRawTitle(JsonNode rawTitle) {
        this.rawTitle = rawTitle;
    }

    public JsonNode getRawLanduse() {
        return rawLanduse;
    }

    public void setRawLanduse(JsonNode rawLanduse) {
        this.rawLanduse = rawLanduse;
    }

    public Boolean getStorageOk() {
        return storageOk;
    }

    public void setStorageOk(Boolean storageOk) {
        this.storageOk = storageOk;
    }

    public List<LookupCandidate> getCandidates() {
        return candidates;
    }

    public void addCandidate(LookupCandidate candidate) {
        candidate.setHistory(this);
        candidates.add(candidate);
    }

    public BuildingSnapshot getBuildingSnapshot() {
        return buildingSnapshot;
    }

    public void attachBuildingSnapshot(BuildingSnapshot snapshot) {
        snapshot.setHistory(this);
        this.buildingSnapshot = snapshot;
    }

    public LandUseSnapshot getLandUseSnapshot() {
        return landUseSnapshot;
    }

    public void attachLandUseSnapshot(LandUseSnapshot snapshot) {
        snapshot.setHistory(this);
        this.landUseSnapshot = snapshot;
    }

}
