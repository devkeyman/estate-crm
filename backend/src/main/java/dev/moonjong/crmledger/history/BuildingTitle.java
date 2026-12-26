package dev.moonjong.crmledger.history;

import com.fasterxml.jackson.databind.JsonNode;
import dev.moonjong.crmledger.history.TitleKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 표제부·총괄표제부 항목(building_title, kind RECAP/TITLE). */
@Entity
@Table(name = "building_title")
public class BuildingTitle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", length = 10, nullable = false)
    private TitleKind kind;

    @Column(name = "bld_nm", length = 200)
    private String bldNm;

    @Column(name = "dong_nm", length = 100)
    private String dongNm;

    @Column(name = "main_purps", length = 100)
    private String mainPurps;

    @Column(name = "plat_plc", length = 300)
    private String platPlc;

    @Column(name = "new_plat_plc", length = 300)
    private String newPlatPlc;

    @Column(name = "plat_area", precision = 14, scale = 2)
    private BigDecimal platArea;

    @Column(name = "tot_area", precision = 14, scale = 2)
    private BigDecimal totArea;

    @Column(name = "grnd_flr_cnt")
    private Integer grndFlrCnt;

    @Column(name = "ugrnd_flr_cnt")
    private Integer ugrndFlrCnt;

    @Column(name = "use_apr_day")
    private LocalDate useAprDay;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "raw", columnDefinition = "jsonb")
    private JsonNode raw;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "building_snapshot_id", nullable = false)
    private BuildingSnapshot snapshot;

    protected BuildingTitle() {
    }

    public static BuildingTitle create() {
        return new BuildingTitle();
    }

    public Long getId() {
        return id;
    }

    public TitleKind getKind() {
        return kind;
    }

    public void setKind(TitleKind kind) {
        this.kind = kind;
    }

    public String getBldNm() {
        return bldNm;
    }

    public void setBldNm(String bldNm) {
        this.bldNm = bldNm;
    }

    public String getDongNm() {
        return dongNm;
    }

    public void setDongNm(String dongNm) {
        this.dongNm = dongNm;
    }

    public String getMainPurps() {
        return mainPurps;
    }

    public void setMainPurps(String mainPurps) {
        this.mainPurps = mainPurps;
    }

    public String getPlatPlc() {
        return platPlc;
    }

    public void setPlatPlc(String platPlc) {
        this.platPlc = platPlc;
    }

    public String getNewPlatPlc() {
        return newPlatPlc;
    }

    public void setNewPlatPlc(String newPlatPlc) {
        this.newPlatPlc = newPlatPlc;
    }

    public BigDecimal getPlatArea() {
        return platArea;
    }

    public void setPlatArea(BigDecimal platArea) {
        this.platArea = platArea;
    }

    public BigDecimal getTotArea() {
        return totArea;
    }

    public void setTotArea(BigDecimal totArea) {
        this.totArea = totArea;
    }

    public Integer getGrndFlrCnt() {
        return grndFlrCnt;
    }

    public void setGrndFlrCnt(Integer grndFlrCnt) {
        this.grndFlrCnt = grndFlrCnt;
    }

    public Integer getUgrndFlrCnt() {
        return ugrndFlrCnt;
    }

    public void setUgrndFlrCnt(Integer ugrndFlrCnt) {
        this.ugrndFlrCnt = ugrndFlrCnt;
    }

    public LocalDate getUseAprDay() {
        return useAprDay;
    }

    public void setUseAprDay(LocalDate useAprDay) {
        this.useAprDay = useAprDay;
    }

    public JsonNode getRaw() {
        return raw;
    }

    public void setRaw(JsonNode raw) {
        this.raw = raw;
    }

    public BuildingSnapshot getSnapshot() {
        return snapshot;
    }

    void setSnapshot(BuildingSnapshot snapshot) {
        this.snapshot = snapshot;
    }

}
