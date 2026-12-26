package dev.moonjong.crmledger.status;

import dev.moonjong.crmledger.status.ApiHealth;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** API 상태 스냅샷(api_status_snapshot). */
@Entity
@Table(name = "api_status_snapshot")
public class ApiStatusSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "service", length = 20, nullable = false)
    private String service;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private ApiHealth status;

    @Column(name = "latency_ms")
    private Integer latencyMs;

    @Column(name = "result_code", length = 20)
    private String resultCode;

    @Column(name = "message", length = 300)
    private String message;

    @Column(name = "checked_at", nullable = false)
    private Instant checkedAt;

    protected ApiStatusSnapshot() {
    }

    public static ApiStatusSnapshot create() {
        return new ApiStatusSnapshot();
    }

    public Long getId() {
        return id;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public ApiHealth getStatus() {
        return status;
    }

    public void setStatus(ApiHealth status) {
        this.status = status;
    }

    public Integer getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(Integer latencyMs) {
        this.latencyMs = latencyMs;
    }

    public String getResultCode() {
        return resultCode;
    }

    public void setResultCode(String resultCode) {
        this.resultCode = resultCode;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getCheckedAt() {
        return checkedAt;
    }

    public void setCheckedAt(Instant checkedAt) {
        this.checkedAt = checkedAt;
    }
}
