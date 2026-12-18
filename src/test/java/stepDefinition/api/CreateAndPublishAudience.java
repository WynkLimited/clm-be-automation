package stepDefinition.api;

import factory.CreateAudiencePayloadFactory;
import factory.PublishAudiencePayloadFactory;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.DataTableType;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import model.request.clm.AudienceListRequest;
import model.request.clm.AudienceRule;
import model.request.clm.AudienceRuleTableRow;
import model.request.clm.AttributeValue;
import model.request.clm.CreateAudiencePartnerInfo;
import model.request.clm.CreateAudienceRequest;
import model.response.clm.audience.AudienceDetails;
import model.response.clm.audience.AudienceSaveResponse;
import model.response.clm.partner.PartnerInfoItem;
import model.response.clm.partner.PartnerInfoResponse;
import model.response.clm.tag.TagCatalogItem;
import model.response.clm.tag.TagCatalogResponse;
import net.serenitybdd.annotations.Steps;
import net.serenitybdd.core.Serenity;
import org.apache.commons.lang3.ObjectUtils;
import services.clm.AudienceManagerService;
import utilities.BaseAssertion;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static helpers.ApiHelper.parseResponse;
import static helpers.ApiHelper.parseToJson;

/**
 * Steps for create-draft-then-publish audience flow.
 * Kept separate from {@link AudienceManager} so the existing scenario stays unchanged.
 */
public class CreateAndPublishAudience extends BaseAssertion {

    @Steps
    AudienceManagerService audienceService;

    private PartnerInfoItem selectedPartner;
    private List<String> audienceTags;
    private CreateAudienceRequest createAudienceRequest;
    private AudienceDetails draftAudience;
    private AudienceRule publishedRule;
    private List<AudienceRuleTableRow> publishedRuleRows;
    private Response lastSaveResponse;

    /**
     * Required by Cucumber 7+: registers how a DataTable row Map becomes AudienceRuleTableRow.
     * Without this, ruleTable.asList(AudienceRuleTableRow.class) throws UndefinedDataTableTypeException.
     */
    @DataTableType
    public AudienceRuleTableRow audienceRuleTableRow(Map<String, String> entry) {
        AudienceRuleTableRow row = new AudienceRuleTableRow();
        row.setCombinator(entry.get("combinator"));
        row.setNot(entry.get("not"));
        row.setGroupType(entry.get("groupType"));
        row.setRuleType(entry.get("ruleType"));
        row.setOperator(entry.get("operator"));
        row.setAttributeName(entry.get("attributeName"));
        row.setValueType(entry.get("valueType"));
        row.setValue(entry.get("value"));
        row.setMvelValue(entry.get("mvelValue"));
        return row;
    }

    @When("Fetch partner {string} from audience manager partner info API")
    public void fetchPartnerFromAudienceManagerPartnerInfoApi(String partnerKey) {
        Response partnerInfoResponse = audienceService.getPartnerInfo(true);
        String responseBody = partnerInfoResponse.asString();
        Serenity.recordReportData().withTitle("Partner info response")
                .andContents(responseBody);

        assertTrue(responseBody.contains(partnerKey),
                "Partner key/value not found in partner info response: " + partnerKey
                        + "\nResponse: " + responseBody);

        PartnerInfoResponse partnerInfo = parseResponse(partnerInfoResponse, PartnerInfoResponse.class);
        assertFalse(ObjectUtils.isEmpty(partnerInfo.getData()), "Partner info data is null/empty");
        assertFalse(ObjectUtils.isEmpty(partnerInfo.getData().getPartnerInfo()), "partnerInfo list is null/empty");

        selectedPartner = partnerInfo.getData().getPartnerInfo().stream()
                .filter(item -> matchesPartner(item, partnerKey))
                .findFirst()
                .orElse(null);

        assertNotNull(selectedPartner,
                "Partner present in response text but no matching partner object for: " + partnerKey);
        assertFalse(ObjectUtils.isEmpty(selectedPartner.getId()), "Selected partner id is null/empty");

        Serenity.recordReportData().withTitle("Partner selected")
                .andContents("requested=" + partnerKey
                        + ", partnerKey=" + selectedPartner.getPartnerKey()
                        + ", id=" + selectedPartner.getId()
                        + ", displayName=" + selectedPartner.getDisplayName());
    }

    @When("Fetch first 2 tags from audience tag catalog API")
    public void fetchFirst2TagsFromAudienceTagCatalogApi() {
        Response tagCatalogResponse = audienceService.getTagCatalog(true);
        Serenity.recordReportData().withTitle("Tag catalog response")
                .andContents(tagCatalogResponse.asString());

        TagCatalogResponse tagCatalog = parseResponse(tagCatalogResponse, TagCatalogResponse.class);
        assertFalse(ObjectUtils.isEmpty(tagCatalog.getData()), "Tag catalog data is null/empty");
        assertFalse(ObjectUtils.isEmpty(tagCatalog.getData().getTags()), "Tag catalog tags list is null/empty");

        audienceTags = tagCatalog.getData().getTags().stream()
                .map(TagCatalogItem::getKey)
                .filter(key -> key != null && !key.isBlank())
                .limit(2)
                .collect(Collectors.toList());

        assertTrue(audienceTags.size() >= 2,
                "Expected at least 2 tags from tag catalog, found: " + audienceTags.size());
        Serenity.recordReportData().withTitle("Tags selected for create audience")
                .andContents(audienceTags.toString());
    }

    @When("Create draft audience using selected partner and tags")
    public void createDraftAudienceUsingSelectedPartnerAndTags() {
        assertNotNull(selectedPartner, "Partner not loaded. Fetch partner info first.");
        assertFalse(ObjectUtils.isEmpty(audienceTags), "Audience tags not loaded. Fetch tag catalog first.");

        createAudienceRequest = CreateAudiencePayloadFactory.buildRequest(selectedPartner, audienceTags);
        String requestBody = parseToJson(createAudienceRequest);
        Map<String, String> query = CreateAudiencePayloadFactory.saveQueryParams();

        Serenity.recordReportData().withTitle("Create draft audience request").andContents(requestBody);
        Serenity.recordReportData().withTitle("Partner used for draft")
                .andContents(selectedPartner.getPartnerKey() + "=" + selectedPartner.getId());

        Response createAudienceResponse = audienceService.createAudience(requestBody, query, true);
        Serenity.recordReportData().withTitle("Create draft audience response")
                .andContents(createAudienceResponse.asString());

        assertResponseContains(createAudienceResponse, createAudienceRequest.getName());

        draftAudience = extractAudienceDetails(createAudienceResponse);
        assertNotNull(draftAudience, "Draft audience details could not be parsed from save response");
        assertFalse(ObjectUtils.isEmpty(draftAudience.getId()), "Draft audience id is null/empty in save response");

        Serenity.setSessionVariable("audienceId").to(draftAudience.getId());
        Serenity.recordReportData().withTitle("Draft audience id")
                .andContents(draftAudience.getId());
    }

    @When("Publish draft audience with rule:")
    public void publishDraftAudienceWithRule(DataTable ruleTable) {
        assertNotNull(draftAudience, "Draft audience not available. Create draft audience first.");
        assertFalse(ObjectUtils.isEmpty(draftAudience.getId()), "Draft audience id is null/empty");

        List<AudienceRuleTableRow> ruleRows = ruleTable.asList(AudienceRuleTableRow.class);
        assertFalse(ObjectUtils.isEmpty(ruleRows), "Rule DataTable is empty");

        AudienceListRequest catalogRequest = PublishAudiencePayloadFactory.attributeCatalogListRequest();
        String catalogBody = parseToJson(catalogRequest);
        Map<String, String> catalogQuery = PublishAudiencePayloadFactory.attributeCatalogQueryParams();

        Serenity.recordReportData().withTitle("Attribute catalog request").andContents(catalogBody);
        Response catalogResponse = audienceService.listAttributeCatalog(catalogBody, catalogQuery, true);
        String catalogResponseBody = catalogResponse.asString();
        Serenity.recordReportData().withTitle("Attribute catalog response")
                .andContents(catalogResponseBody);

        // For customer-list attributes (attributeName used as fetch id), append fetch responses
        // so later contains() checks can find those ids in catalogResponseBody.
        StringBuilder combinedCatalogBody = new StringBuilder(catalogResponseBody);
        for (AudienceRuleTableRow row : ruleRows) {
            String attributeName = row.getAttributeName();
            assertFalse(ObjectUtils.isEmpty(attributeName), "attributeName is required in rule DataTable");
            if (attributeName.startsWith("CL_")) {
                Response customerListAttrResponse =
                        audienceService.fetchCustomerListAttribute(attributeName.split("\\.")[0], true);
                String customerListAttrBody = customerListAttrResponse.asString();
                Serenity.recordReportData()
                        .withTitle("Customer list attribute fetch response for id=" + attributeName)
                        .andContents(customerListAttrBody);
                combinedCatalogBody.append('\n').append(customerListAttrBody);
            }
        }
        catalogResponseBody = combinedCatalogBody.toString();
        Serenity.recordReportData().withTitle("Combined attribute catalog + customer-list fetch response")
                .andContents(catalogResponseBody);

        for (AudienceRuleTableRow row : ruleRows) {
            assertFalse(ObjectUtils.isEmpty(row.getAttributeName()),
                    "attributeName is required in rule DataTable");
            if(!row.getAttributeName().contains("DERIVED_AUDIENCE") && !row.getAttributeName().startsWith("CL_")) {
                assertTrue(catalogResponseBody.contains(row.getAttributeName()),
                        "Attribute not found in attribute catalog response: " + row.getAttributeName()
                                + "\nResponse: " + catalogResponseBody);
            }
        }

        publishedRuleRows = ruleRows;
        publishedRule = PublishAudiencePayloadFactory.buildAudienceRuleFromTable(ruleRows);
        AudienceDetails publishRequest = PublishAudiencePayloadFactory.buildPublishRequest(draftAudience, publishedRule);
        String requestBody = parseToJson(publishRequest);
        Map<String, String> query = PublishAudiencePayloadFactory.publishQueryParams(draftAudience.getId());

        Serenity.recordReportData().withTitle("Publish rule used").andContents(parseToJson(publishedRule));
        Serenity.recordReportData().withTitle("Publish audience request").andContents(requestBody);
        Serenity.recordReportData().withTitle("Publish query params").andContents(query.toString());

        Response publishResponse = audienceService.createAudience(requestBody, query, true);
        Serenity.recordReportData().withTitle("Publish audience response")
                .andContents(publishResponse.asString());

        assertResponseContains(publishResponse, draftAudience.getId());
        assertTrue(
                publishResponse.asString().contains("PUBLISHED")
                        || publishResponse.asString().contains(draftAudience.getName()),
                "Publish response did not confirm audience publish. Body: " + publishResponse.asString()
        );
    }

    @When("Publish audience with wrong data with below details:")
    public void publishAudienceWithoutRuleWithHardcodedDetails(DataTable detailsTable) {
        List<Map<String, String>> rows = detailsTable.asMaps(String.class, String.class);
        assertFalse(ObjectUtils.isEmpty(rows), "Hardcoded details DataTable is empty");
        Map<String, String> details = rows.get(0);
        AudienceDetails body = PublishAudiencePayloadFactory.buildPublishWithoutRule(details);
        String requestBody = parseToJson(body);
        Map<String, String> query = PublishAudiencePayloadFactory.publishQueryParams(
                Objects.toString(details.get("audienceId"), ""),
                details.get("visibility"),
                details.get("scope"),
                details.get("queryStatus")
        );

        Serenity.recordReportData().withTitle("Negative publish without rule - request").andContents(requestBody);
        Serenity.recordReportData().withTitle("Negative publish without rule - query").andContents(query.toString());

        // checkStatus=false so negative (4xx/5xx) responses are not auto-failed by ApiHelper
        lastSaveResponse = audienceService.createAudience(requestBody, query, false);
        Serenity.recordReportData().withTitle("Negative publish without rule - response")
                .andContents("status=" + lastSaveResponse.getStatusCode()
                        + "\nbody=" + lastSaveResponse.asString());
    }

    @When("Publish audience without partnerinfo with below details:")
    public void publishAudienceWithoutPartnerinfoWithBelowDetails(DataTable detailsTable) {
        List<Map<String, String>> rows = detailsTable.asMaps(String.class, String.class);
        assertFalse(ObjectUtils.isEmpty(rows), "Hardcoded details DataTable is empty");
        Map<String, String> details = rows.get(0);
        AudienceDetails body = PublishAudiencePayloadFactory.buildPublishWithoutPartneringo(details);
        String requestBody = parseToJson(body);
        Map<String, String> query = PublishAudiencePayloadFactory.publishQueryParams(
                Objects.toString(details.get("audienceId"), ""),
                details.get("visibility"),
                details.get("scope"),
                details.get("queryStatus")
        );

        Serenity.recordReportData().withTitle("Negative publish without partner info - request").andContents(requestBody);
        Serenity.recordReportData().withTitle("Negative publish without partner info - query").andContents(query.toString());

        // checkStatus=false so negative (4xx/5xx) responses are not auto-failed by ApiHelper
        lastSaveResponse = audienceService.createAudience(requestBody, query, false);
        Serenity.recordReportData().withTitle("Negative publish without rule - response")
                .andContents("status=" + lastSaveResponse.getStatusCode()
                        + "\nbody=" + lastSaveResponse.asString());
    }

    @When("Publish audience without Delivery mechanism with below details:")
    public void publishAudienceWithoutDeliveryMechanismWithBelowDetails(DataTable detailsTable) {
        List<Map<String, String>> rows = detailsTable.asMaps(String.class, String.class);
        assertFalse(ObjectUtils.isEmpty(rows), "Hardcoded details DataTable is empty");
        Map<String, String> details = rows.get(0);
        AudienceDetails body = PublishAudiencePayloadFactory.buildPublishWithoutDeliveryMechanism(details);
        String requestBody = parseToJson(body);
        Map<String, String> query = PublishAudiencePayloadFactory.publishQueryParams(
                Objects.toString(details.get("audienceId"), ""),
                details.get("visibility"),
                details.get("scope"),
                details.get("queryStatus")
        );

        Serenity.recordReportData().withTitle("Negative publish without DeliveryMechanism in partner info - request").andContents(requestBody);
        Serenity.recordReportData().withTitle("Negative publish without DeliveryMechanism in partner info - query").andContents(query.toString());

        // checkStatus=false so negative (4xx/5xx) responses are not auto-failed by ApiHelper
        lastSaveResponse = audienceService.createAudience(requestBody, query, false);
        Serenity.recordReportData().withTitle("Negative publish without rule - response")
                .andContents("status=" + lastSaveResponse.getStatusCode()
                        + "\nbody=" + lastSaveResponse.asString());
    }

    @When("Publish audience with hardcoded data and rule:")
    public void publishAudienceWithHardcodedDataAndRule(DataTable ruleTable) {
        List<AudienceRuleTableRow> ruleRows = ruleTable.asList(AudienceRuleTableRow.class);
        assertFalse(ObjectUtils.isEmpty(ruleRows), "Rule DataTable/Examples is empty");

        AudienceRule rule = PublishAudiencePayloadFactory.buildAudienceRuleFromExamples(ruleRows);
        AudienceDetails body = PublishAudiencePayloadFactory.buildHardcodedPublishWithRule(rule);
        String requestBody = parseToJson(body);
        Map<String, String> query = PublishAudiencePayloadFactory.publishWithRuleQueryParams();

        Serenity.recordReportData().withTitle("Hardcoded publish with rule - request").andContents(requestBody);
        Serenity.recordReportData().withTitle("Hardcoded publish with rule - query").andContents(query.toString());
        Serenity.recordReportData().withTitle("Hardcoded publish with rule - rule").andContents(parseToJson(rule));

        // checkStatus=false so negative (4xx/5xx) responses are not auto-failed by ApiHelper
        lastSaveResponse = audienceService.createAudience(requestBody, query, false);
        Serenity.recordReportData().withTitle("Hardcoded publish with rule - response")
                .andContents("status=" + lastSaveResponse.getStatusCode()
                        + "\nbody=" + lastSaveResponse.asString());
    }

    @When("Publish draft audience with nested rule:")
    public void publishDraftAudienceWithNestedRule(DataTable nestedRuleTable) {
        assertNotNull(draftAudience, "Draft audience not available. Create draft audience first.");
        assertFalse(ObjectUtils.isEmpty(draftAudience.getId()), "Draft audience id is null/empty");

        List<Map<String, String>> rows = nestedRuleTable.asMaps(String.class, String.class);
        assertFalse(ObjectUtils.isEmpty(rows), "Nested rule DataTable is empty");

        publishedRule = PublishAudiencePayloadFactory.buildNestedRuleFromSimpleTable(rows);
        AudienceDetails publishRequest = PublishAudiencePayloadFactory.buildPublishRequest(draftAudience, publishedRule);
        String requestBody = parseToJson(publishRequest);
        Map<String, String> query = PublishAudiencePayloadFactory.publishQueryParams(draftAudience.getId());

        Serenity.recordReportData().withTitle("Nested rule publish - request").andContents(requestBody);
        Serenity.recordReportData().withTitle("Nested rule publish - query").andContents(query.toString());
        Serenity.recordReportData().withTitle("Nested rule publish - rule").andContents(parseToJson(publishedRule));

        lastSaveResponse = audienceService.createAudience(requestBody, query, true);
        Serenity.recordReportData().withTitle("Nested rule publish - response")
                .andContents("status=" + lastSaveResponse.getStatusCode()
                        + "\nbody=" + lastSaveResponse.asString());

        assertResponseContains(lastSaveResponse, draftAudience.getId());
        assertTrue(
                lastSaveResponse.asString().contains("PUBLISHED")
                        || lastSaveResponse.asString().contains(draftAudience.getName()),
                "Publish response did not confirm audience publish. Body: " + lastSaveResponse.asString()
        );
    }

    @Then("Audience save API should fail with errorCode {int} and errorMsg {string}")
    public void audienceSaveApiShouldFailWithErrorCodeAndErrorMsg(Integer expectedErrorCode, String expectedErrorMsg) {
        assertNotNull(lastSaveResponse, "No audience save response available. Run publish step first.");

        int statusCode = lastSaveResponse.getStatusCode();
        String responseBody = lastSaveResponse.asString();
        List<Integer> successCodes = List.of(200, 201, 202, 204);

        assertFalse(successCodes.contains(statusCode),
                "Expected audience save to FAIL for negative case, but got success."
                        + "\nStatus: " + statusCode
                        + "\nBody: " + responseBody);

        Integer actualErrorCode = lastSaveResponse.jsonPath().getInt("errorCode");
        String actualErrorMsg = lastSaveResponse.jsonPath().getString("errorMsg");

        assertEquals(actualErrorCode, expectedErrorCode, "errorCode mismatch");
        assertEquals(actualErrorMsg, expectedErrorMsg, "errorMsg mismatch");

        Serenity.recordReportData().withTitle("Negative publish verification")
                .andContents("Save API failed as expected."
                        + "\nHTTP status=" + statusCode
                        + "\nerrorCode=" + actualErrorCode
                        + "\nerrorMsg=" + actualErrorMsg);
    }

    @Then("Validate created audience is present in published audience list")
    public void validateCreatedAudienceIsPresentInPublishedAudienceList() {
        assertNotNull(draftAudience, "Draft/published audience not available. Create and publish first.");
        assertFalse(ObjectUtils.isEmpty(draftAudience.getId()), "Audience id is null/empty");

        String expectedId = draftAudience.getId();
        String expectedName = draftAudience.getName() != null
                ? draftAudience.getName()
                : (createAudienceRequest != null ? createAudienceRequest.getName() : null);

        AudienceListRequest listRequest = PublishAudiencePayloadFactory.publishedAudienceListRequest();
        String requestBody = parseToJson(listRequest);
        Map<String, String> query = PublishAudiencePayloadFactory.listQueryParams();

        Serenity.recordReportData().withTitle("Audience list request").andContents(requestBody);
        Serenity.recordReportData().withTitle("Audience list query params").andContents(query.toString());

        Response listResponse = audienceService.listAudiences(requestBody, query, true);
        Serenity.recordReportData().withTitle("Audience list response")
                .andContents(listResponse.asString());

        String listBody = listResponse.asString();
        boolean foundById = listBody.contains(expectedId);
        boolean foundByName = expectedName != null && listBody.contains(expectedName);

        assertTrue(foundById || foundByName,
                "Created audience not found in published list (page 0)."
                        + "\nExpected id: " + expectedId
                        + "\nExpected name: " + expectedName
                        + "\nList response: " + listBody);

        Serenity.recordReportData().withTitle("Audience list verification")
                .andContents("Found created audience in list. id=" + expectedId
                        + ", name=" + expectedName
                        + ", matchedById=" + foundById
                        + ", matchedByName=" + foundByName);
    }

    @Then("Validate created audience details from fetch API")
    public void validateCreatedAudienceDetailsFromFetchApi() {
        assertNotNull(draftAudience, "Audience not available. Create and publish first.");
        assertFalse(ObjectUtils.isEmpty(draftAudience.getId()), "Audience id is null/empty");
        assertNotNull(createAudienceRequest, "Create audience request not available");
        assertNotNull(publishedRule, "Published rule not available. Publish step must run first.");
        assertFalse(ObjectUtils.isEmpty(publishedRuleRows), "Published rule rows not available");

        Response fetchResponse = audienceService.fetchAudience(draftAudience.getId(), true);
        Serenity.recordReportData().withTitle("Fetch audience response")
                .andContents(fetchResponse.asString());

        AudienceDetails fetched = extractAudienceDetails(fetchResponse);
        assertNotNull(fetched, "Could not parse audience details from fetch API response");

        // Basic fields used at create/publish time (assertEquals(actual, expected, message))
        assertEquals(fetched.getId(), draftAudience.getId(), "Audience id mismatch");
        assertEquals(fetched.getName(), createAudienceRequest.getName(), "Audience name mismatch");
        assertEquals(fetched.getDescription(), createAudienceRequest.getDescription(), "Audience description mismatch");
        assertEquals(fetched.getStatus(), "PUBLISHED", "Audience status mismatch");
        assertEquals(fetched.getScope(), "PERSISTENT", "Audience scope mismatch");
        assertEquals(fetched.getVisibility(), "PRIVATE", "Audience visibility mismatch");

        // Tags
        assertFalse(ObjectUtils.isEmpty(fetched.getTags()), "Fetched audience tags are null/empty");
        assertTrue(fetched.getTags().containsAll(audienceTags),
                "Fetched tags do not contain tags used at create time."
                        + "\nExpected tags: " + audienceTags
                        + "\nActual tags: " + fetched.getTags());

        // Partner
        assertFalse(ObjectUtils.isEmpty(fetched.getPartnerInfo()), "Fetched partnerInfo is null/empty");
        CreateAudiencePartnerInfo fetchedPartner = fetched.getPartnerInfo().get(0);
        assertNotNull(fetchedPartner, "Fetched partner is null");
        String expectedPartnerKey = selectedPartner.getPartnerKey();
        String actualPartnerIdentity = fetchedPartner.getPartnerKey() != null
                ? fetchedPartner.getPartnerKey()
                : fetchedPartner.getName();
        assertTrue(
                expectedPartnerKey.equalsIgnoreCase(actualPartnerIdentity)
                        || expectedPartnerKey.equalsIgnoreCase(fetchedPartner.getName())
                        || expectedPartnerKey.equalsIgnoreCase(fetchedPartner.getDisplayName()),
                "Partner mismatch."
                        + "\nExpected partnerKey: " + expectedPartnerKey
                        + "\nActual partnerKey/name/displayName: "
                        + fetchedPartner.getPartnerKey() + "/" + fetchedPartner.getName()
                        + "/" + fetchedPartner.getDisplayName()
        );

        // Rule group
        AudienceRule fetchedRule = fetched.getRule();
        assertNotNull(fetchedRule, "Fetched audience rule is null");
        assertEquals(fetchedRule.getType(), publishedRule.getType(), "Rule group type mismatch");
        assertEquals(fetchedRule.getCombinator(), publishedRule.getCombinator(), "Rule combinator mismatch");
        assertEquals(fetchedRule.getNot(), publishedRule.getNot(), "Rule not-flag mismatch");
        assertFalse(ObjectUtils.isEmpty(fetchedRule.getRules()), "Fetched rule.rules is null/empty");
        assertEquals(fetchedRule.getRules().size(), publishedRuleRows.size(),
                "Rule count mismatch between DataTable and fetch response");

        // Each SINGLE_RULE from DataTable
        for (int i = 0; i < publishedRuleRows.size(); i++) {
            AudienceRuleTableRow expectedRow = publishedRuleRows.get(i);
            AudienceRule actualSingle = fetchedRule.getRules().get(i);

            String expectedRuleType = expectedRow.getRuleType() == null || expectedRow.getRuleType().isBlank()
                    ? "SINGLE_RULE" : expectedRow.getRuleType();
            assertEquals(actualSingle.getType(), expectedRuleType, "Rule[" + i + "] type mismatch");
            assertEquals(actualSingle.getOperator(), expectedRow.getOperator(),
                    "Rule[" + i + "] operator mismatch");
            assertEquals(actualSingle.getAttributeName(), expectedRow.getAttributeName(),
                    "Rule[" + i + "] attributeName mismatch");

            AttributeValue actualValue = actualSingle.getAttributeValue();
            assertNotNull(actualValue, "Rule[" + i + "] attributeValue is null");
            String valueType = expectedRow.getValueType();
            assertEquals(actualValue.getType(), valueType,
                    "Rule[" + i + "] attributeValue.type mismatch");
            Object expectedTypedValue = PublishAudiencePayloadFactory.typedAttributeValue(
                    valueType, expectedRow.getValue());
            Object expectedTypedMvel = PublishAudiencePayloadFactory.typedAttributeValue(
                    valueType, expectedRow.getMvelValue());
            assertTrue(
                    PublishAudiencePayloadFactory.attributeDataEquals(
                            valueType, actualValue.getValue(), expectedTypedValue),
                    "Rule[" + i + "] attributeValue.value mismatch"
                            + "\nExpected : " + expectedTypedValue
                            + "\nActual   : " + actualValue.getValue());
            assertTrue(
                    PublishAudiencePayloadFactory.attributeDataEquals(
                            valueType, actualValue.getMvelValue(), expectedTypedMvel),
                    "Rule[" + i + "] attributeValue.mvelValue mismatch"
                            + "\nExpected : " + expectedTypedMvel
                            + "\nActual   : " + actualValue.getMvelValue());
        }

        Serenity.recordReportData().withTitle("Fetch audience verification")
                .andContents("Validated id, name, description, status, scope, visibility, tags, partner and "
                        + publishedRuleRows.size() + " rule(s) for audienceId=" + draftAudience.getId());
    }

    @Then("Validate created audience nested rule details from fetch API")
    public void validateCreatedAudienceNestedRuleDetailsFromFetchApi() {
        assertNotNull(draftAudience, "Audience not available. Create and publish first.");
        assertFalse(ObjectUtils.isEmpty(draftAudience.getId()), "Audience id is null/empty");
        assertNotNull(createAudienceRequest, "Create audience request not available");
        assertNotNull(publishedRule, "Published nested rule not available. Publish nested rule step must run first.");

        Response fetchResponse = audienceService.fetchAudience(draftAudience.getId(), true);
        Serenity.recordReportData().withTitle("Fetch audience response (nested rule)")
                .andContents(fetchResponse.asString());

        AudienceDetails fetched = extractAudienceDetails(fetchResponse);
        assertNotNull(fetched, "Could not parse audience details from fetch API response");

        assertEquals(fetched.getId(), draftAudience.getId(), "Audience id mismatch");
        assertEquals(fetched.getName(), createAudienceRequest.getName(), "Audience name mismatch");
        assertEquals(fetched.getDescription(), createAudienceRequest.getDescription(), "Audience description mismatch");
        assertEquals(fetched.getStatus(), "PUBLISHED", "Audience status mismatch");
        assertEquals(fetched.getScope(), "PERSISTENT", "Audience scope mismatch");
        assertEquals(fetched.getVisibility(), "PRIVATE", "Audience visibility mismatch");

        assertFalse(ObjectUtils.isEmpty(fetched.getTags()), "Fetched audience tags are null/empty");
        assertTrue(fetched.getTags().containsAll(audienceTags),
                "Fetched tags do not contain tags used at create time."
                        + "\nExpected tags: " + audienceTags
                        + "\nActual tags: " + fetched.getTags());

        assertFalse(ObjectUtils.isEmpty(fetched.getPartnerInfo()), "Fetched partnerInfo is null/empty");
        CreateAudiencePartnerInfo fetchedPartner = fetched.getPartnerInfo().get(0);
        assertNotNull(fetchedPartner, "Fetched partner is null");
        String expectedPartnerKey = selectedPartner.getPartnerKey();
        String actualPartnerIdentity = fetchedPartner.getPartnerKey() != null
                ? fetchedPartner.getPartnerKey()
                : fetchedPartner.getName();
        assertTrue(
                expectedPartnerKey.equalsIgnoreCase(actualPartnerIdentity)
                        || expectedPartnerKey.equalsIgnoreCase(fetchedPartner.getName())
                        || expectedPartnerKey.equalsIgnoreCase(fetchedPartner.getDisplayName()),
                "Partner mismatch."
                        + "\nExpected partnerKey: " + expectedPartnerKey
                        + "\nActual partnerKey/name/displayName: "
                        + fetchedPartner.getPartnerKey() + "/" + fetchedPartner.getName()
                        + "/" + fetchedPartner.getDisplayName()
        );

        AudienceRule fetchedRule = fetched.getRule();
        assertNotNull(fetchedRule, "Fetched audience rule is null");
        assertAudienceRuleTreeEquals(fetchedRule, publishedRule, "rule");

        Serenity.recordReportData().withTitle("Fetch audience nested rule verification")
                .andContents("Validated id, name, description, status, scope, visibility, tags, partner and "
                        + "nested rule tree for audienceId=" + draftAudience.getId());
    }

    /**
     * Recursively compares expected vs actual rule trees (supports nested RULE_GROUP).
     */
    private void assertAudienceRuleTreeEquals(AudienceRule actual, AudienceRule expected, String path) {
        assertNotNull(actual, path + " is null in fetch response");
        assertNotNull(expected, path + " expected rule is null");

        String expectedType = expected.getType() == null || expected.getType().isBlank()
                ? (expected.getAttributeName() != null ? "SINGLE_RULE" : "RULE_GROUP")
                : expected.getType();
        assertEquals(actual.getType(), expectedType, path + " type mismatch");

        if ("RULE_GROUP".equalsIgnoreCase(expectedType)) {
            assertEquals(actual.getCombinator(), expected.getCombinator(), path + " combinator mismatch");
            assertEquals(actual.getNot(), expected.getNot(), path + " not-flag mismatch");
            assertFalse(ObjectUtils.isEmpty(actual.getRules()), path + ".rules is null/empty");
            assertFalse(ObjectUtils.isEmpty(expected.getRules()), path + " expected rules is null/empty");
            assertEquals(actual.getRules().size(), expected.getRules().size(),
                    path + " nested rule count mismatch");

            for (int i = 0; i < expected.getRules().size(); i++) {
                assertAudienceRuleTreeEquals(
                        actual.getRules().get(i),
                        expected.getRules().get(i),
                        path + ".rules[" + i + "]"
                );
            }
            return;
        }

        assertEquals(actual.getOperator(), expected.getOperator(), path + " operator mismatch");
        assertEquals(actual.getAttributeName(), expected.getAttributeName(), path + " attributeName mismatch");

        AttributeValue actualValue = actual.getAttributeValue();
        AttributeValue expectedValue = expected.getAttributeValue();
        assertNotNull(actualValue, path + " attributeValue is null");
        assertNotNull(expectedValue, path + " expected attributeValue is null");
        String valueType = expectedValue.getType();
        assertEquals(actualValue.getType(), valueType, path + " attributeValue.type mismatch");
        assertTrue(
                PublishAudiencePayloadFactory.attributeDataEquals(
                        valueType, actualValue.getValue(), expectedValue.getValue()),
                path + " attributeValue.value mismatch"
                        + "\nExpected : " + expectedValue.getValue()
                        + "\nActual   : " + actualValue.getValue());
        if (expectedValue.getMvelValue() != null) {
            assertTrue(
                    PublishAudiencePayloadFactory.attributeDataEquals(
                            valueType, actualValue.getMvelValue(), expectedValue.getMvelValue()),
                    path + " attributeValue.mvelValue mismatch"
                            + "\nExpected : " + expectedValue.getMvelValue()
                            + "\nActual   : " + actualValue.getMvelValue());
        }
    }

    private boolean matchesPartner(PartnerInfoItem item, String partnerKey) {
        if (item == null || partnerKey == null) {
            return false;
        }
        return partnerKey.equalsIgnoreCase(item.getPartnerKey())
                || partnerKey.equalsIgnoreCase(item.getDisplayName())
                || (item.getPartnerKey() != null && item.getPartnerKey().contains(partnerKey))
                || (item.getDisplayName() != null && item.getDisplayName().contains(partnerKey));
    }

    /**
     * Supports both wrapped ({@code data.id}) and root-level ({@code id}) save responses.
     */
    private AudienceDetails extractAudienceDetails(Response response) {
        AudienceSaveResponse wrapped = parseResponse(response, AudienceSaveResponse.class);
        if (wrapped != null && wrapped.getData() != null
                && wrapped.getData().getId() != null && !wrapped.getData().getId().isBlank()) {
            return wrapped.getData();
        }

        AudienceDetails root = parseResponse(response, AudienceDetails.class);
        if (root != null && root.getId() != null && !root.getId().isBlank()) {
            return root;
        }

        String idFromPath = response.jsonPath().getString("data.id");
        if (idFromPath == null || idFromPath.isBlank()) {
            idFromPath = response.jsonPath().getString("id");
        }
        if (idFromPath != null && !idFromPath.isBlank()) {
            return AudienceDetails.builder()
                    .id(idFromPath)
                    .name(createAudienceRequest != null ? createAudienceRequest.getName() : null)
                    .description(createAudienceRequest != null ? createAudienceRequest.getDescription() : null)
                    .tags(createAudienceRequest != null ? createAudienceRequest.getTags() : null)
                    .partnerInfo(createAudienceRequest != null ? createAudienceRequest.getPartnerInfo() : null)
                    .status("DRAFT")
                    .scope("PERSISTENT")
                    .visibility("PRIVATE")
                    .build();
        }
        return null;
    }
}
