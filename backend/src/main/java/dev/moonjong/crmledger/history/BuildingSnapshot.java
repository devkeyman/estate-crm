package dev.moonjong.crmledger.history;

import dev.moonjong.crmledger.common.ServiceStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** 건축물대장 정규화 스냅샷(building_snapshot, 이력과 1:1). */
@Entity
@Table(name = "building_snapshot")
public class BuildingSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private ServiceStatus status;

    @Column(name = "summary_basis", length = 20)
    private String summaryBasis;

    @Column(name = "message", length = 500)
    private String message;

    @Column(name = "excluded_count")
    private Integer excludedCount;

    @Column(name = "bld_nm", length = 200)
    private String bldNm;

    @Column(name = "regstr_gb", length = 50)
    private String regstrGb;

    @Column(name = "regstr_kind", length = 50)
    private String regstrKind;

    @Column(name = "main_purps", length = 100)
    private String mainPurps;

    @Column(name = "etc_purps", length = 500)
    private String etcPurps;

    @Column(name = "strct", length = 100)
    private String strct;

    @Column(name = "roof", length = 100)
    private String roof;

    @Column(name = "plat_plc", length = 300)
    private String platPlc;

    @Column(name = "new_plat_plc", length = 300)
    private String newPlatPlc;

    @Column(name = "plat_area", precision = 14, scale = 2)
    private BigDecimal platArea;

    @Column(name = "arch_area", precision = 14, scale = 2)
    private BigDecimal archArea;

    @Column(name = "tot_area", precision = 14, scale = 2)
    private BigDecimal totArea;

    @Column(name = "vl_rat_estm_tot_area", precision = 14, scale = 2)
    private BigDecimal vlRatEstmTotArea;

    @Column(name = "tot_dong_tot_area", precision = 14, scale = 2)
    private BigDecimal totDongTotArea;

    @Column(name = "bc_rat", precision = 10, scale = 2)
    private BigDecimal bcRat;

    @Column(name = "vl_rat", precision = 10, scale = 2)
    private BigDecimal vlRat;

    @Column(name = "heit", precision = 10, scale = 2)
    private BigDecimal heit;

    @Column(name = "grnd_flr_cnt")
    private Integer grndFlrCnt;

    @Column(name = "ugrnd_flr_cnt")
    private Integer ugrndFlrCnt;

    @Column(name = "hhld_cnt")
    private Integer hhldCnt;

    @Column(name = "fmly_cnt")
    private Integer fmlyCnt;

    @Column(name = "ho_cnt")
    private Integer hoCnt;

    @Column(name = "atch_bld_cnt")
    private Integer atchBldCnt;

    @Column(name = "ride_use_elvt_cnt")
    private Integer rideUseElvtCnt;

    @Column(name = "use_apr_day")
    private LocalDate useAprDay;

    @Column(name = "pms_day")
    private LocalDate pmsDay;

    @Column(name = "stcns_day")
    private LocalDate stcnsDay;

    @Column(name = "crtn_day")
    private LocalDate crtnDay;

    @Column(name = "rserthqk_dsgn_apply", length = 50)
    private String rserthqkDsgnApply;

    @Column(name = "rserthqk_ablty", length = 50)
    private String rserthqkAblty;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lookup_history_id", nullable = false, unique = true)
    private LookupHistory history;

    @OneToMany(mappedBy = "snapshot", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<BuildingTitle> titles = new ArrayList<>();

    protected BuildingSnapshot() {
    }

    public static BuildingSnapshot create() {
        return new BuildingSnapshot();
    }

    public Long getId() {
        return id;
    }

    public ServiceStatus getStatus() {
        return status;
    }

    public void setStatus(ServiceStatus status) {
        this.status = status;
    }

    public String getSummaryBasis() {
        return summaryBasis;
    }

    public void setSummaryBasis(String summaryBasis) {
        this.summaryBasis = summaryBasis;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Integer getExcludedCount() {
        return excludedCount;
    }

    public void setExcludedCount(Integer excludedCount) {
        this.excludedCount = excludedCount;
    }

    public String getBldNm() {
        return bldNm;
    }

    public void setBldNm(String bldNm) {
        this.bldNm = bldNm;
    }

    public String getRegstrGb() {
        return regstrGb;
    }

    public void setRegstrGb(String regstrGb) {
        this.regstrGb = regstrGb;
    }

    public String getRegstrKind() {
        return regstrKind;
    }

    public void setRegstrKind(String regstrKind) {
        this.regstrKind = regstrKind;
    }

    public String getMainPurps() {
        return mainPurps;
    }

    public void setMainPurps(String mainPurps) {
        this.mainPurps = mainPurps;
    }

    public String getEtcPurps() {
        return etcPurps;
    }

    public void setEtcPurps(String etcPurps) {
        this.etcPurps = etcPurps;
    }

    public String getStrct() {
        return strct;
    }

    public void setStrct(String strct) {
        this.strct = strct;
    }

    public String getRoof() {
        return roof;
    }

    public void setRoof(String roof) {
        this.roof = roof;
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

    public BigDecimal getArchArea() {
        return archArea;
    }

    public void setArchArea(BigDecimal archArea) {
        this.archArea = archArea;
    }

    public BigDecimal getTotArea() {
        return totArea;
    }

    public void setTotArea(BigDecimal totArea) {
        this.totArea = totArea;
    }

    public BigDecimal getVlRatEstmTotArea() {
        return vlRatEstmTotArea;
    }

    public void setVlRatEstmTotArea(BigDecimal vlRatEstmTotArea) {
        this.vlRatEstmTotArea = vlRatEstmTotArea;
    }

    public BigDecimal getTotDongTotArea() {
        return totDongTotArea;
    }

    public void setTotDongTotArea(BigDecimal totDongTotArea) {
        this.totDongTotArea = totDongTotArea;
    }

    public BigDecimal getBcRat() {
        return bcRat;
    }

    public void setBcRat(BigDecimal bcRat) {
        this.bcRat = bcRat;
    }

    public BigDecimal getVlRat() {
        return vlRat;
    }

    public void setVlRat(BigDecimal vlRat) {
        this.vlRat = vlRat;
    }

    public BigDecimal getHeit() {
        return heit;
    }

    public void setHeit(BigDecimal heit) {
        this.heit = heit;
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

    public Integer getHhldCnt() {
        return hhldCnt;
    }

    public void setHhldCnt(Integer hhldCnt) {
        this.hhldCnt = hhldCnt;
    }

    public Integer getFmlyCnt() {
        return fmlyCnt;
    }

    public void setFmlyCnt(Integer fmlyCnt) {
        this.fmlyCnt = fmlyCnt;
    }

    public Integer getHoCnt() {
        return hoCnt;
    }

    public void setHoCnt(Integer hoCnt) {
        this.hoCnt = hoCnt;
    }

    public Integer getAtchBldCnt() {
        return atchBldCnt;
    }

    public void setAtchBldCnt(Integer atchBldCnt) {
        this.atchBldCnt = atchBldCnt;
    }

    public Integer getRideUseElvtCnt() {
        return rideUseElvtCnt;
    }

    public void setRideUseElvtCnt(Integer rideUseElvtCnt) {
        this.rideUseElvtCnt = rideUseElvtCnt;
    }

    public LocalDate getUseAprDay() {
        return useAprDay;
    }

    public void setUseAprDay(LocalDate useAprDay) {
        this.useAprDay = useAprDay;
    }

    public LocalDate getPmsDay() {
        return pmsDay;
    }

    public void setPmsDay(LocalDate pmsDay) {
        this.pmsDay = pmsDay;
    }

    public LocalDate getStcnsDay() {
        return stcnsDay;
    }

    public void setStcnsDay(LocalDate stcnsDay) {
        this.stcnsDay = stcnsDay;
    }

    public LocalDate getCrtnDay() {
        return crtnDay;
    }

    public void setCrtnDay(LocalDate crtnDay) {
        this.crtnDay = crtnDay;
    }

    public String getRserthqkDsgnApply() {
        return rserthqkDsgnApply;
    }

    public void setRserthqkDsgnApply(String rserthqkDsgnApply) {
        this.rserthqkDsgnApply = rserthqkDsgnApply;
    }

    public String getRserthqkAblty() {
        return rserthqkAblty;
    }

    public void setRserthqkAblty(String rserthqkAblty) {
        this.rserthqkAblty = rserthqkAblty;
    }

    public LookupHistory getHistory() {
        return history;
    }

    void setHistory(LookupHistory history) {
        this.history = history;
    }

    public List<BuildingTitle> getTitles() {
        return titles;
    }

    public void addTitle(BuildingTitle title) {
        title.setSnapshot(this);
        titles.add(title);
    }

}
