package dev.moonjong.crmledger.address.dto;

import com.fasterxml.jackson.databind.JsonNode;

/** 주소 후보(api-contract.md 2장 Candidate). raw는 juso 원소 원문. */
public record Candidate(
        String roadAddress,
        String jibunAddress,
        String buildingName,
        String zipCode,
        String admCd,
        String sigunguCd,
        String bjdongCd,
        String platGbCd,
        String platGbLabel,
        String bun,
        String ji,
        String pnu,
        String emdName,
        String buildingMgmtNo,
        String isApartmentComplex,
        JsonNode raw) {
}
