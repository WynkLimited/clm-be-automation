package stepDefinition.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import config.ConfigLoader;
import factory.AttributePayloadBuilder;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import org.testng.Assert;
import services.clm.AttributeCatalogService;
import utilities.ExcelHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AttributeOnboardingSteps {

    private List<Map<String, String>> attributeRows;
    private final List<Response> saveResponses = new ArrayList<>();
    private final List<String> expectedKeys = new ArrayList<>();
    private Response validationResponse;

    private final AttributeCatalogService attributeCatalogService = new AttributeCatalogService();
    private final ObjectMapper objectMapper = new ObjectMapper();

    // ========== POSITIVE ==========

    @Given("I have attribute data in Excel file.")
    public void AttributeDataInExcelFile() {
        String excelPath = ConfigLoader.get("testData.attributeExcelPath");
        attributeRows = ExcelHelper.fetchDataExcel(excelPath, 0);
        Assert.assertNotNull(attributeRows);
        Assert.assertFalse(attributeRows.isEmpty());
    }

    @When("Onboard each attribute from the Excel file")
    public void OnboardAttributeFromTheExcelFile() throws Exception {
        for (Map<String, String> row : attributeRows) {
            Map<String, Object> payload = AttributePayloadBuilder.buildSavePayload(row);
            Response response = attributeCatalogService.saveAttribute(
                    objectMapper.writeValueAsString(payload), false);

            Assert.assertEquals(response.getStatusCode(), 200, response.asString());
            Assert.assertNotNull(response.jsonPath().getString("id"));
            Assert.assertNull(response.jsonPath().get("errorCode"));
        }
    }

//    @Then("each attribute should be created successfully")
//    public void eachAttributeShouldBeCreatedSuccessfully() {
//        Assert.assertEquals(saveResponses.size(), attributeRows.size());
//        for (int i = 0; i < saveResponses.size(); i++) {
//            Response r = saveResponses.get(i);
//            Assert.assertEquals(r.getStatusCode(), 200, r.asString());
//            Assert.assertNotNull(r.jsonPath().getString("id"));
//            Assert.assertEquals(r.jsonPath().getString("key"), expectedKeys.get(i));
//            Assert.assertNull(r.jsonPath().get("errorCode"));
//        }
//    }

    // ========== NEGATIVE (your Outline) ==========

    @When("Save attribute catalog with wrong data with below details:")
    public void saveAttributeCatalogWithWrongData(DataTable dataTable) throws Exception {
        Map<String, String> row = dataTable.asMaps().get(0);

        boolean missingTenant = Boolean.parseBoolean(safe(row.get("missingTenantHeader")));
        boolean duplicate = Boolean.parseBoolean(safe(row.get("duplicate")));

        if (duplicate) {
            Map<String, Object> first = toPayload(row);
            ensureValidForCreate(first);
            Response setup = attributeCatalogService.saveAttribute(
                    objectMapper.writeValueAsString(first), false);
            Assert.assertEquals(setup.getStatusCode(), 200, "Duplicate setup failed: " + setup.asString());

            Map<String, Object> second = toPayload(row);
            second.put("amTerm", first.get("amTerm"));
            second.put("sourceName", first.get("sourceName"));
            second.put("key", "dup2_" + System.currentTimeMillis());
            second.put("supportedOperators", operators("VALID", str(second.get("dataType"))));

            validationResponse = attributeCatalogService.saveAttribute(
                    objectMapper.writeValueAsString(second), false);
            return;
        }

        Map<String, Object> payload = toPayload(row);
        String body = objectMapper.writeValueAsString(payload);

        if (missingTenant) {
            validationResponse = attributeCatalogService.saveAttribute(
                    body, attributeCatalogService.headersWithoutTenant(), false);
        } else {
            validationResponse = attributeCatalogService.saveAttribute(body, false);
        }
    }

    @Then("Attribute catalog save API should fail with errorCode {int} and errorMsg {string}")
    public void attributeCatalogSaveApiShouldFail(Integer errorCode, String errorMsg) {
        Assert.assertNotNull(validationResponse, "No response");
        Assert.assertEquals(validationResponse.jsonPath().getInt("errorCode"), errorCode.intValue(),
                validationResponse.asString());
        Assert.assertEquals(validationResponse.jsonPath().getString("errorMsg"), errorMsg,
                validationResponse.asString());
    }

    // ========== map Examples row -> body ==========

    private Map<String, Object> toPayload(Map<String, String> row) {
        String key = blankToNull(row.get("key"));
        String amTerm = blankToNull(row.get("amTerm"));
        String dataType = blankToNull(row.get("dataType"));

        if (key != null) {
            key = key + "_" + System.currentTimeMillis();
        }
        if (amTerm != null) {
            amTerm = amTerm + "_" + System.currentTimeMillis();
        }

        Map<String, Object> body = new HashMap<>();
        body.put("key", key);
        body.put("amTerm", amTerm);
        body.put("description", blankToNull(row.get("description")));
        body.put("sourceName", blankToNull(row.get("sourceName")));
        body.put("parentId", null);
        body.put("dataType", dataType);
        body.put("operatorResolver", dataType);
        body.put("category", blankToNull(row.get("category")));
        body.put("type", blankToNull(row.get("type")));

        String label = blankToNull(row.get("label"));
        body.put("label", label == null ? Collections.emptyList() : List.of(label));

        String sample = blankToNull(row.get("sampleValues"));
        body.put("sampleValues", sample == null ? Collections.emptyList() : List.of(sample));

        body.put("supportedOperators", operators(safe(row.get("supportedOperators")), dataType));
        body.put("tags", null);
        body.put("options", null);
        body.put("operatorCategoryMapping", null);
        return body;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> operators(String flag, String dataType) {
        if ("EMPTY".equalsIgnoreCase(flag)) {
            return Collections.emptyList();
        }
        if ("INVALID".equalsIgnoreCase(flag)) {
            Map<String, Object> bad = new HashMap<>();
            bad.put("key", "INVALID_OP");
            bad.put("displayName", "invalid");
            bad.put("uiInputType", "TEXT");
            bad.put("arity", null);
            bad.put("type", dataType == null ? "STRING" : dataType);
            bad.put("category", null);
            return List.of(bad);
        }

        // VALID
        String type = (dataType == null || dataType.isBlank()) ? "STRING" : dataType;
        Map<String, String> temp = new HashMap<>();
        temp.put("key", "tmp");
        temp.put("amTerm", "tmp");
        temp.put("description", "d");
        temp.put("sourceName", "OPTIMUS");
        temp.put("dataType", type);
        temp.put("category", "STANDARD");
        temp.put("type", "DEFAULT");
        temp.put("label", "USER_BEHAVIOUR");
        temp.put("sampleValues", "x");
        return (List<Map<String, Object>>) AttributePayloadBuilder.buildSavePayload(temp)
                .get("supportedOperators");
    }

    private void ensureValidForCreate(Map<String, Object> payload) {
        if (payload.get("key") == null || str(payload.get("key")).isBlank()) {
            payload.put("key", "dup_" + System.currentTimeMillis());
        }
        if (payload.get("amTerm") == null || str(payload.get("amTerm")).isBlank()) {
            payload.put("amTerm", payload.get("key"));
        }
        payload.put("supportedOperators", operators("VALID", str(payload.get("dataType"))));
    }

    private String blankToNull(String v) {
        return (v == null || v.trim().isEmpty()) ? null : v.trim();
    }

    private String safe(String v) {
        return v == null ? "" : v.trim();
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}