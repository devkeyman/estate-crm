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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 토지이용계획 스냅샷(land_use_snapshot, 이력과 1:1). */
@Entity
@Table(name = "land_use_snapshot")
public class LandUseSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private ServiceStatus status;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "pnu", length = 19)
    private String pnu;

    @Column(name = "representative", length = 200)
    private String representative;

    @Column(name = "updated_at")
    private LocalDate updatedAt;

    @Column(name = "message", length = 500)
    private String message;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lookup_history_id", nullable = false, unique = true)
    private LookupHistory history;

    @OneToMany(mappedBy = "snapshot", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("seq ASC")
    private List<LandUseItem> items = new ArrayList<>();

    protected LandUseSnapshot() {
    }

    public static LandUseSnapshot create() {
        return new LandUseSnapshot();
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

    public String getPnu() {
        return pnu;
    }

    public void setPnu(String pnu) {
        this.pnu = pnu;
    }

    public String getRepresentative() {
        return representative;
    }

    public void setRepresentative(String representative) {
        this.representative = representative;
    }

    public LocalDate getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDate updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LookupHistory getHistory() {
        return history;
    }

    void setHistory(LookupHistory history) {
        this.history = history;
    }

    public List<LandUseItem> getItems() {
        return items;
    }

    public void addItem(LandUseItem item) {
        item.setSnapshot(this);
        items.add(item);
    }

}
