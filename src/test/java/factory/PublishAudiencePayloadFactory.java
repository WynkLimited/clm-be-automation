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
     * Hardcoded save/publish body matching UI curl (everything except {@code rule}).
     * Rule comes from Examples / DataTable.
     */
    public static AudienceDetails buildHardcodedPublishWithRule(AudienceRule rule) {
        DeliveryMechanismConfig pull = new DeliveryMechanismConfig();
        pull.setActive(true);
        pull.setRefreshCycle(null);

        Map<String, DeliveryMechanismConfig> deliveryMechanism = new HashMap<>();
        deliveryMechanism.put("PULL", pull);

        CreateAudiencePartnerInfo partner = CreateAudiencePartnerInfo.builder()
                .id("6964d30a127d5effb761faf4")
                .name("CLM_PULL")
                .status(null)
                .deliveryMechanism(deliveryMechanism)
                .build();

        return AudienceDetails.builder()
                .status("DRAFT")
                .id("VXRC")
                .name("usit test")
                .description("udit test")
                .tags(List.of("12th", "2 wheelers"))
                .partnerInfo(List.of(partner))
                .scope("PERSISTENT")
                .rule(rule)
                .sourcesName(null)
                .attributesName(null)
                .visibility("PRIVATE")
                .createdBy("udit.gupta@airtel.com")
                .updatedBy(null)
                .createdAt("2026-11-26T06:47:16.198875762Z")
                .updatedAt("2026-11-26T06:47:16.198875762Z")
                .build();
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
                .value(row.getValue());

        if (row.getMvelValue() != null && !row.getMvelValue().isBlank()) {
            valueBuilder.mvelValue(row.getMvelValue());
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
