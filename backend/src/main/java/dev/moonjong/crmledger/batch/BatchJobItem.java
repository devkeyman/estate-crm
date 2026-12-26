package dev.moonjong.crmledger.batch;

import dev.moonjong.crmledger.batch.BatchItemStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 배치 항목(batch_job_item). batch_job_id는 FK 컬럼만 매핑한다(항목마다 독립 트랜잭션으로 저장). */
@Entity
@Table(name = "batch_job_item")
public class BatchJobItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_job_id")
    private Long batchJobId;

    @Column(name = "seq", nullable = false)
    private Integer seq;

    @Column(name = "property_id")
    private Long propertyId;

    @Column(name = "lookup_history_id")
    private Long lookupHistoryId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private BatchItemStatus status;

    @Column(name = "message", length = 300)
    private String message;

    @Column(name = "elapsed_ms")
    private Integer elapsedMs;

    protected BatchJobItem() {
    }

    public static BatchJobItem create() {
        return new BatchJobItem();
    }

    public Long getId() {
        return id;
    }

    public Long getBatchJobId() {
        return batchJobId;
    }

    public void setBatchJobId(Long batchJobId) {
        this.batchJobId = batchJobId;
    }

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
    }

    public Long getPropertyId() {
        return propertyId;
    }

    public void setPropertyId(Long propertyId) {
        this.propertyId = propertyId;
    }

    public Long getLookupHistoryId() {
        return lookupHistoryId;
    }

    public void setLookupHistoryId(Long lookupHistoryId) {
        this.lookupHistoryId = lookupHistoryId;
    }

    public BatchItemStatus getStatus() {
        return status;
    }

    public void setStatus(BatchItemStatus status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Integer getElapsedMs() {
        return elapsedMs;
    }

    public void setElapsedMs(Integer elapsedMs) {
        this.elapsedMs = elapsedMs;
    }
}
