package dev.moonjong.crmledger.lookup.dto;

/** official_documents 고정 슬롯: registry(등기부등본), cadastral_map(지적도 등본). */
public record OfficialDocuments(OfficialDocument registry, OfficialDocument cadastralMap) {
}
