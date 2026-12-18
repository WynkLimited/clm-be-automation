package factory;

import model.request.clm.AttributeValue;
import model.request.clm.AudienceListFilter;
import model.request.clm.AudienceListRequest;
import model.request.clm.AudienceListSortBy;
import model.request.clm.AudienceRule;
import model.request.clm.AudienceRuleTableRow;
import model.request.clm.CreateAudiencePartnerInfo;
import model.response.clm.audience.AudienceDetails;
import model.response.clm.partner.DeliveryMechanismConfig;
import testdata.AudienceTestData;
import testdata.AudienceTestData.AudienceScenarioData;
import testdata.AudienceTestData.CommonAudienceData;
import testdata.AudienceTestData.PartnerData;

import java.util.*;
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
        String rawValue = row.getValue();
        String valueType = blankToDefault(row.getValueType(), "STRING");
        String rawMvel = row.getMvelValue();
        if (rawMvel == null || rawMvel.isBlank()) {
            rawMvel = "STRING".equalsIgnoreCase(valueType) ? "'" + rawValue + "'" : rawValue;
        }

        return AudienceRule.builder()
                .type(blankToDefault(row.getRuleType(), "SINGLE_RULE"))
                .operator(row.getOperator())
                .attributeName(row.getAttributeName())
                .attributeValue(AttributeValue.builder()
                        .type(valueType)
                        .value(typedAttributeValue(valueType, rawValue))
                        .mvelValue(typedAttributeValue(valueType, rawMvel))
                        .build())
                .build();
    }

    public static Object typedAttributeValue(String valueType, String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return rawValue;
        }
        String trimmed = rawValue.trim();
        if ("NUMBER".equalsIgnoreCase(valueType)) {
            if (trimmed.contains(".")) {
                return Double.valueOf(trimmed);
            }
            try {
                return Long.valueOf(trimmed);
            } catch (NumberFormatException ex) {
                return Double.valueOf(trimmed);
            }
        }
        if ("BOOLEAN".equalsIgnoreCase(valueType)) {
            return Boolean.valueOf(trimmed);
        }
        return trimmed;
    }

    /** Compares typed attribute data; NUMBER ignores Integer/Long/Double representation. */
    public static boolean attributeDataEquals(String valueType, Object actual, Object expected) {
        if (actual == null && expected == null) {
            return true;
        }
        if (actual == null || expected == null) {
            return false;
        }
        if ("NUMBER".equalsIgnoreCase(valueType)) {
            return new java.math.BigDecimal(actual.toString())
                    .compareTo(new java.math.BigDecimal(expected.toString())) == 0;
        }
        if ("BOOLEAN".equalsIgnoreCase(valueType)) {
            return Boolean.valueOf(actual.toString()).equals(Boolean.valueOf(expected.toString()));
        }
        return Objects.equals(actual.toString(), expected.toString());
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
        return publishQueryParams(audienceId, "PRIVATE", "PERSISTENT", "PUBLISHED");
    }

    public static Map<String, String> publishQueryParams(String audienceId,
                                                         String visibility,
                                                         String scope,
                                                         String status) {
        return Map.of(
                "audienceId", audienceId,
                "visibility", visibility,
                "scope", scope,
                "status", status
        );
    }

    /**
     * Builds publish payload from hardcoded negative-case details.
     * Intentionally sets {@code rule} to null (publish without rule).
     */
    public static AudienceDetails buildPublishWithoutRule(Map<String, String> details) {
        DeliveryMechanismConfig pull = new DeliveryMechanismConfig();
        pull.setActive(Boolean.valueOf(details.get("pullStatus")));
        pull.setRefreshCycle(null);

        Map<String, DeliveryMechanismConfig> deliveryMechanism = new HashMap<>();
        deliveryMechanism.put("PULL", pull);

        CreateAudiencePartnerInfo partner = CreateAudiencePartnerInfo.builder()
                .id(details.get("partnerId"))
                .name(details.get("partnerName"))
                .status(null)
                .deliveryMechanism(deliveryMechanism)
                .build();

        String tagsRaw = details.get("tags");
        List<String> tags;
        if (tagsRaw == null || tagsRaw.isBlank() || "null".equalsIgnoreCase(tagsRaw.trim())) {
            tags = Collections.emptyList();
        } else {
            tags = Arrays.stream(tagsRaw.split(","))
                    .map(String::trim)
                    .filter(tag -> !tag.isEmpty())
                    .collect(Collectors.toList());
        }

        return AudienceDetails.builder()
                .status(details.get("bodyStatus"))
                .id(Objects.toString(details.get("id"), ""))
                .name(details.get("name"))
                .description(details.get("description"))
                .tags(tags)
                .partnerInfo(List.of(partner))
                .scope(details.get("scope"))
                .rule(null)
                .sourcesName(null)
                .attributesName(null)
                .visibility(details.get("visibility"))
                .createdBy(details.get("createdBy"))
                .updatedBy(null)
                .createdAt(details.get("createdAt"))
                .updatedAt(details.get("updatedAt"))
                .build();
    }

    public static AudienceDetails buildPublishWithoutPartneringo(Map<String, String> details) {
        DeliveryMechanismConfig pull = new DeliveryMechanismConfig();
        pull.setActive(Boolean.valueOf(details.get("pullStatus")));
        pull.setRefreshCycle(null);

        Map<String, DeliveryMechanismConfig> deliveryMechanism = new HashMap<>();
        deliveryMechanism.put("PULL", pull);

//        CreateAudiencePartnerInfo partner = CreateAudiencePartnerInfo.builder()
//                .id(details.get("partnerId"))
//                .name(details.get("partnerName"))
//                .status(null)
//                .deliveryMechanism(deliveryMechanism)
//                .build();

        String tagsRaw = details.get("tags");
        List<String> tags;
        if (tagsRaw == null || tagsRaw.isBlank() || "null".equalsIgnoreCase(tagsRaw.trim())) {
            tags = Collections.emptyList();
        } else {
            tags = Arrays.stream(tagsRaw.split(","))
                    .map(String::trim)
                    .filter(tag -> !tag.isEmpty())
                    .collect(Collectors.toList());
        }

        return AudienceDetails.builder()
                .status(details.get("bodyStatus"))
                .id(Objects.toString(details.get("id"), ""))
                .name(details.get("name"))
                .description(details.get("description"))
                .tags(tags)
                .partnerInfo(Collections.emptyList())
                .scope(details.get("scope"))
                .rule(null)
                .sourcesName(null)
                .attributesName(null)
                .visibility(details.get("visibility"))
                .createdBy(details.get("createdBy"))
                .updatedBy(null)
                .createdAt(details.get("createdAt"))
                .updatedAt(details.get("updatedAt"))
                .build();
    }

    public static AudienceDetails buildPublishWithoutDeliveryMechanism(Map<String, String> details) {

        CreateAudiencePartnerInfo partner = CreateAudiencePartnerInfo.builder()
                .id(details.get("partnerId"))
                .name(details.get("partnerName"))
                .status(null)
                .deliveryMechanism(Collections.emptyMap())
                .build();

        String tagsRaw = details.get("tags");
        List<String> tags;
        if (tagsRaw == null || tagsRaw.isBlank() || "null".equalsIgnoreCase(tagsRaw.trim())) {
            tags = Collections.emptyList();
        } else {
            tags = Arrays.stream(tagsRaw.split(","))
                    .map(String::trim)
                    .filter(tag -> !tag.isEmpty())
                    .collect(Collectors.toList());
        }

        return AudienceDetails.builder()
                .status(details.get("bodyStatus"))
                .id(Objects.toString(details.get("id"), ""))
                .name(details.get("name"))
                .description(details.get("description"))
                .tags(tags)
                .partnerInfo(List.of(partner))
                .scope(details.get("scope"))
                .rule(null)
                .sourcesName(null)
                .attributesName(null)
                .visibility(details.get("visibility"))
                .createdBy(details.get("createdBy"))
                .updatedBy(null)
                .createdAt(details.get("createdAt"))
                .updatedAt(details.get("updatedAt"))
                .build();
    }

    /**
     * Save/publish body from {@code audienceTestData.json} → publishWithRule.
     * Rule comes from Examples / DataTable.
     */
    public static AudienceDetails buildHardcodedPublishWithRule(AudienceRule rule) {
        return buildAudienceFromTestData(AudienceTestData.publishWithRule(), rule);
    }

    /**
     * Draft-save body from {@code audienceTestData.json} → nestedRuleDraft.
     * Rule comes from DataTable.
     */
    public static AudienceDetails buildHardcodedDraftWithNestedRule(AudienceRule rule) {
        return buildAudienceFromTestData(AudienceTestData.nestedRuleDraft(), rule);
    }

    private static AudienceDetails buildAudienceFromTestData(AudienceScenarioData scenario, AudienceRule rule) {
        CommonAudienceData common = AudienceTestData.common();
        PartnerData partnerData = AudienceTestData.partner();

        DeliveryMechanismConfig pull = new DeliveryMechanismConfig();
        pull.setActive(partnerData.isPullActive());
        pull.setRefreshCycle(null);

        Map<String, DeliveryMechanismConfig> deliveryMechanism = new HashMap<>();
        deliveryMechanism.put("PULL", pull);

        CreateAudiencePartnerInfo partner = CreateAudiencePartnerInfo.builder()
                .id(partnerData.getId())
                .name(partnerData.getName())
                .status(null)
                .deliveryMechanism(deliveryMechanism)
                .build();

        String createdAt = scenario.getCreatedAt() != null ? scenario.getCreatedAt() : common.getCreatedAt();
        String updatedAt = scenario.getUpdatedAt() != null ? scenario.getUpdatedAt() : common.getUpdatedAt();

        return AudienceDetails.builder()
                .status(common.getBodyStatus())
                .id(scenario.getId())
                .name(scenario.getName())
                .description(scenario.getDescription())
                .tags(common.getTags())
                .partnerInfo(List.of(partner))
                .scope(common.getScope())
                .rule(rule)
                .sourcesName(scenario.getSourcesName())
                .attributesName(scenario.getAttributesName())
                .visibility(common.getVisibility())
                .createdBy(common.getCreatedBy())
                .updatedBy(scenario.getUpdatedBy())
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();
    }

    /**
     * Builds nested rule from a simple DataTable.
     * <ul>
     *   <li>{@code group=root} → SINGLE_RULE directly under root RULE_GROUP</li>
     *   <li>same non-root group name → nested RULE_GROUP under root</li>
     *   <li>combinator/not for a group are taken from the first non-blank values in that group</li>
     * </ul>
     */
    public static AudienceRule buildNestedRuleFromSimpleTable(List<Map<String, String>> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("Nested rule DataTable cannot be empty");
        }

        LinkedHashMap<String, List<Map<String, String>>> rowsByGroup = new LinkedHashMap<>();
        for (Map<String, String> row : rows) {
            String group = blankToDefault(row.get("group"), "root");
            rowsByGroup.computeIfAbsent(group, key -> new ArrayList<>()).add(row);
        }

        List<Map<String, String>> rootRows = rowsByGroup.remove("root");
        if (rootRows == null || rootRows.isEmpty()) {
            throw new IllegalArgumentException("Nested rule DataTable must have at least one row with group=root");
        }

        List<AudienceRule> rootChildren = new ArrayList<>();
        for (Map<String, String> row : rootRows) {
            rootChildren.add(singleRuleFromSimpleRow(row));
        }

        for (Map.Entry<String, List<Map<String, String>>> entry : rowsByGroup.entrySet()) {
            List<Map<String, String>> groupRows = entry.getValue();
            List<AudienceRule> nestedRules = groupRows.stream()
                    .map(PublishAudiencePayloadFactory::singleRuleFromSimpleRow)
                    .collect(Collectors.toList());

            rootChildren.add(AudienceRule.builder()
                    .type("RULE_GROUP")
                    .combinator(firstNonBlank(groupRows, "combinator", "AND"))
                    .not(parseBoolean(firstNonBlank(groupRows, "not", "false"), false))
                    .rules(nestedRules)
                    .build());
        }

        return AudienceRule.builder()
                .type("RULE_GROUP")
                .combinator(firstNonBlank(rootRows, "combinator", "OR"))
                .not(parseBoolean(firstNonBlank(rootRows, "not", "false"), false))
                .rules(rootChildren)
                .build();
    }

    private static AudienceRule singleRuleFromSimpleRow(Map<String, String> row) {
        String valueType = blankToDefault(row.get("valueType"), "STRING");
        return AudienceRule.builder()
                .attributeName(row.get("attributeName"))
                .type("SINGLE_RULE")
                .operator(row.get("operator"))
                .attributeValue(AttributeValue.builder()
                        .type(valueType)
                        .value(typedAttributeValue(valueType, row.get("value")))
                        .build())
                .build();
    }

    private static String firstNonBlank(List<Map<String, String>> rows, String key, String defaultValue) {
        for (Map<String, String> row : rows) {
            String value = row.get(key);
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return defaultValue;
    }

    /**
     * Query params for publishWithRule scenario from test data file.
     */
    public static Map<String, String> publishWithRuleQueryParams() {
        return queryParamsFromScenario(AudienceTestData.publishWithRule());
    }

    /**
     * Query params for nestedRuleDraft scenario from test data file.
     */
    public static Map<String, String> nestedRuleDraftQueryParams() {
        return queryParamsFromScenario(AudienceTestData.nestedRuleDraft());
    }

    private static Map<String, String> queryParamsFromScenario(AudienceScenarioData scenario) {
        CommonAudienceData common = AudienceTestData.common();
        return publishQueryParams(
                scenario.getAudienceId(),
                common.getVisibility(),
                common.getScope(),
                scenario.getQueryStatus()
        );
    }

    /**
     * Builds RULE_GROUP from Examples rows.
     * Does not auto-generate {@code mvelValue} (curl body only has type + value).
     */
    public static AudienceRule buildAudienceRuleFromExamples(List<AudienceRuleTableRow> rows) {
        if (rows == null || rows.isEmpty()) {
            throw new IllegalArgumentException("Rule Examples/DataTable cannot be empty");
        }

        AudienceRuleTableRow first = rows.get(0);
        List<AudienceRule> singleRules = rows.stream()
                .map(PublishAudiencePayloadFactory::toSingleRuleFromExamples)
                .collect(Collectors.toList());

        return AudienceRule.builder()
                .type(blankToDefault(first.getGroupType(), "RULE_GROUP"))
                .combinator(blankToDefault(first.getCombinator(), "AND"))
                .not(parseBoolean(first.getNot(), false))
                .rules(singleRules)
                .build();
    }

    private static AudienceRule toSingleRuleFromExamples(AudienceRuleTableRow row) {
        String valueType = blankToDefault(row.getValueType(), "STRING");
        AttributeValue.AttributeValueBuilder valueBuilder = AttributeValue.builder()
                .type(valueType)
                .value(typedAttributeValue(valueType, row.getValue()));

        if (row.getMvelValue() != null && !row.getMvelValue().isBlank()) {
            valueBuilder.mvelValue(typedAttributeValue(valueType, row.getMvelValue()));
        }

        return AudienceRule.builder()
                .type(blankToDefault(row.getRuleType(), "SINGLE_RULE"))
                .operator(row.getOperator())
                .attributeName(row.getAttributeName())
                .attributeValue(valueBuilder.build())
                .build();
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
