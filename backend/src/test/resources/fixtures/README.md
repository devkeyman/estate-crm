# 테스트 fixture

외부 API를 실제로 부르지 않고 응답 형태를 재현하기 위한 파일이다. 값의 출처를 아래처럼 구분한다.

| 파일 | 출처 |
| --- | --- |
| `juso_seongam301.json` | 계획서 4.2의 공개 예시 응답(성암로 301) 그대로 |
| `juso_notfound.json`, `juso_error_E0001.json`, `juso_error_E0006.json` | 합성. 계획서 4.2의 응답 구조와 오류 코드만 재현 |
| `juso_multiple.json` | 합성. 계획서 11.1의 N2(청운동 1)·N3(상봉동 83-8) 필지 코드로 후보 2건을 만든 것. 도로명·우편번호는 비움 |
| `juso_mountain.json` | 합성. 산 필지(mtYn=1) 변환 규칙 확인용. 실제 필지 여부는 확인하지 않았다 |
| `bldr_*.json`, `bldr_error_30.xml` | 합성. 계획서 4.3의 응답 봉투·파싱 함정·오류 봉투 구조를 재현. 면적·층수·날짜 등 값은 모델링용이며 실제 대장 값이 아니다 |
| `landuse_sangbong_10.json` | 계획서 4.4·6.3·11.1의 공개 예시(상봉동 83-8, 10건)를 바탕으로 만든 것. 코드 UQA01X·UQA220·ZA0013 외의 코드(`SYN-*`)와 일부 포함/저촉 구분은 합성값이다. 10번째 항목은 중복 제거 확인용으로 도시지역을 한 번 더 넣었다 |
| `landuse_empty.json`, `landuse_incorrect_key.json`, `landuse_alt_root_single.json`, `landuse_mismatch.json` | 합성. 0건·인증 오류·루트 키가 다른 응답·PNU 불일치 형태 재현 |

참고: 계획서 11.1 N1의 PNU `11440127001159500000`은 20자리로 오기다. 4.2 규칙대로 만든 올바른 값은 `1144012700115950000`(19자리)이다.
