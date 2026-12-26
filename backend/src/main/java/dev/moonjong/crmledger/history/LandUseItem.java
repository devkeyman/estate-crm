package dev.moonjong.crmledger.history;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/** 토지이용계획 항목(land_use_item). */
@Entity
@Table(name = "land_use_item")
public class LandUseItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "seq", nullable = false)
    private Integer seq;

    @Column(name = "name", length = 200)
    private String name;

    @Column(name = "code", length = 20)
    private String code;

    @Column(name = "cnflc", length = 10)
    private String cnflc;

    @Column(name = "updated")
    private LocalDate updated;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "land_use_snapshot_id", nullable = false)
    private LandUseSnapshot snapshot;

    protected LandUseItem() {
    }

    public static LandUseItem create() {
        return new LandUseItem();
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getCnflc() {
        return cnflc;
    }

    public void setCnflc(String cnflc) {
        this.cnflc = cnflc;
    }

    public LocalDate getUpdated() {
        return updated;
    }

    public void setUpdated(LocalDate updated) {
        this.updated = updated;
    }

    public LandUseSnapshot getSnapshot() {
        return snapshot;
    }

    void setSnapshot(LandUseSnapshot snapshot) {
        this.snapshot = snapshot;
    }

}
