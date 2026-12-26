package dev.moonjong.crmledger.history;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** NEED_SELECTION 후보(lookup_candidate). */
@Entity
@Table(name = "lookup_candidate")
public class LookupCandidate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "seq", nullable = false)
    private Integer seq;

    @Column(name = "road_address", length = 300)
    private String roadAddress;

    @Column(name = "jibun_address", length = 300)
    private String jibunAddress;

    @Column(name = "building_name", length = 200)
    private String buildingName;

    @Column(name = "zip_code", length = 10)
    private String zipCode;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "pnu", length = 19)
    private String pnu;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "adm_cd", length = 10)
    private String admCd;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "plat_gb_cd", length = 1)
    private String platGbCd;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "bun", length = 4)
    private String bun;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ji", length = 4)
    private String ji;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw", columnDefinition = "jsonb")
    private JsonNode raw;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lookup_history_id", nullable = false)
    private LookupHistory history;

    protected LookupCandidate() {
    }

    public static LookupCandidate create() {
        return new LookupCandidate();
    }

    public Long getId() {
        return id;
    }

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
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

    public String getPnu() {
        return pnu;
    }

    public void setPnu(String pnu) {
        this.pnu = pnu;
    }

    public String getAdmCd() {
        return admCd;
    }

    public void setAdmCd(String admCd) {
        this.admCd = admCd;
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

    public JsonNode getRaw() {
        return raw;
    }

    public void setRaw(JsonNode raw) {
        this.raw = raw;
    }

    public LookupHistory getHistory() {
        return history;
    }

    void setHistory(LookupHistory history) {
        this.history = history;
    }

}
