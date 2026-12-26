package dev.moonjong.crmledger.lookup.dto;

/**
 * 확정 주소·필지(계획서 7.2 resolved). 6.1의 확정 정보 중 법정동명(emd_name)·건물관리번호(building_mgmt_no)도 함께 담는다.
 */
public record Resolved(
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
        String isApartmentComplex,
        String emdName,
        String buildingMgmtNo,
        String source) {
}
