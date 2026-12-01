package factory;

import model.request.clm.AttributeValue;
import model.request.clm.AudienceListFilter;
import model.request.clm.AudienceListRequest;
import model.request.clm.AudienceListSortBy;
import model.request.clm.AudienceRule;
import model.request.clm.AudienceRuleTableRow;
import model.response.clm.audience.AudienceDetails;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class PublishAudiencePayloadFactory {

    private PublishAudiencePayloadFactory() {
    }

    /**
     * Builds publish payload from draft-save response + provided rule.
     */
    public static AudienceDetails buildPublishRequest(AudienceDetails draftAudience, AudienceRule rule) {
        return AudienceDetails.builder()
                .status(draftAudience.getStatus())
                .id(draftAudience.getId())
                .name(draftAudience.getName())
                .description(draftAudience.getDescription())
                .tags(draftAudience.getTags())
                .partnerInfo(draftAudience.getPartnerInfo())
                .scope(draftAudience.getScope() != null ? draftAudience.getScope() : "PERSISTENT")
                .rule(rule)
                .sourcesName(draftAudience.getSourcesName())
                .attributesName(draftAudience.getAttributesName())
                .visibility(draftAudience.getVisibility() != null ? draftAudience.getVisibility() : "PRIVATE")
                .createdBy(draftAudience.getCreatedBy())
                .updatedBy(draftAudience.getUpdatedBy())
                .createdAt(draftAudience.getCreatedAt())
                .updatedAt(draftAudience.getUpdatedAt())
                .build();
    }

    /**
     * Builds RULE_GROUP from DataTable rows. Group fields come from the first row;
     * every row becomes one child rule.
     */
    public static AudienceRule buildAudienceRuleFromTable(List<AudienceRuleTableRow> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("Rule DataTable cannot be empty");
        }

        AudienceRuleTableRow first = rows.get(0);
        List<AudienceRule> singleRules = rows.stream()
                .map(PublishAudiencePayloadFactory::toSingleRule)
                .collect(Collectors.toList());

        return AudienceRule.builder()
                .type(blankToDefault(first.getGroupType(), "RULE_GROUP"))
                .combinator(blankToDefault(first.getCombinator(), "AND"))
                .not(parseBoolean(first.getNot(), false))
                .rules(singleRules)
                .build();
    }

    private static AudienceRule toSingleRule(AudienceRuleTableRow row) {
        String value = row.getValue();
        String valueType = blankToDefault(row.getValueType(), "STRING");
        String mvelValue = row.getMvelValue();
        if (mvelValue == null || mvelValue.isBlank()) {
            mvelValue = "STRING".equalsIgnoreCase(valueType) ? "'" + value + "'" : value;
        }

        return AudienceRule.builder()
                .type(blankToDefault(row.getRuleType(), "SINGLE_RULE"))
                .operator(row.getOperator())
                .attributeName(row.getAttributeName())
                .attributeValue(AttributeValue.builder()
                        .type(valueType)
                        .value(value)
                        .mvelValue(mvelValue)
                        .build())
                .build();
    }

    private static String blankToDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static boolean parseBoolean(String value, boolean defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value.trim());
    }

    public static Map<String, String> publishQueryParams(String audienceId) {
        return Map.of(
                "audienceId", audienceId,
                "visibility", "PRIVATE",
                "scope", "PERSISTENT",
                "status", "PUBLISHED"
        );
    }

    public static Map<String, String> listQueryParams() {
        return Map.of(
                "pageNo", "0",
                "pageSize", "10"
        );
    }

    public static Map<String, String> attributeCatalogQueryParams() {
        return Map.of(
                "pageNo", "0",
                "pageSize", "3200"
        );
    }

    /**
     * Empty search/sort/filter body for attribute catalog list API.
     */
    public static AudienceListRequest attributeCatalogListRequest() {
        return AudienceListRequest.builder()
                .searchBy(Collections.emptyList())
                .sortBy(Collections.emptyList())
                .filters(Collections.emptyList())
                .build();
    }

    /**
     * List body matching UI: published persistent audiences, newest first.
     */
    public static AudienceListRequest publishedAudienceListRequest() {
        return AudienceListRequest.builder()
                .searchBy(Collections.emptyList())
                .sortBy(List.of(AudienceListSortBy.builder()
                        .key("createdAt")
                        .value("DESC")
                        .build()))
                .filters(List.of(
                        AudienceListFilter.builder()
                                .key("scope")
                                .values(List.of("PERSISTENT"))
                                .build(),
                        AudienceListFilter.builder()
                                .key("status")
                                .values(List.of("PUBLISHED"))
                                .build()
                ))
                .build();
    }
}
