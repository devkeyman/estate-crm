package dev.moonjong.crmledger.address;

import java.util.List;

/** 주소 검색 성공 결과. totalCount 0은 오류가 아니라 결과 없음이다. */
public record JusoSearchData(int totalCount, List<JusoItem> items) {
}
