package dev.moonjong.crmledger.property.dto;

import dev.moonjong.crmledger.history.dto.LookupRow;
import java.util.List;

public record PropertyDetail(PropertyView property, List<LookupRow> recentLookups) {
}
