package dev.moonjong.crmledger.lookup.dto;

/** 공식 발급본 슬롯 1건(계획서 6.5). 가짜 데이터·임의 발급번호를 넣지 않는다. */
public record OfficialDocument(String name, boolean connected, String plannedProvider, String status, String message) {
}
