package services.clm;

import config.ConfigLoader;
import io.restassured.http.ContentType;
import io.restassured.http.Header;
import io.restassured.response.Response;
import stepDefinition.api.ApiEndpoints;
import utilities.BaseServiceClient;

import java.util.Arrays;
import java.util.List;

public class AttributeCatalogService extends BaseServiceClient implements ApiEndpoints {

    private List<Header> attributeHeaders() {
        return Arrays.asList(
                new Header("x-usr-id", "1"),
                new Header("x-tenant-id", "1"),
                new Header("x-workspace-id", "3"),
                new Header("Content-Type", "application/json")
        );
    }

    /** For negative case 6026 - missing x-tenant-id */
    public List<Header> headersWithoutTenant() {
        return Arrays.asList(
                new Header("x-usr-id", "1"),
                new Header("x-workspace-id", "3"),
                new Header("Content-Type", "application/json")
        );
    }

    /** Positive Excel + most negative cases */
    public Response saveAttribute(String body, boolean checkStatus) {
        return saveAttribute(body, attributeHeaders(), checkStatus);
    }

    /** Custom headers (e.g. missing tenant) */
    public Response saveAttribute(String body, List<Header> headers, boolean checkStatus) {
        return post(
                ConfigLoader.get("api.baseUrl"),
                null,
                headers,
                body,
                ContentType.JSON,
                ATTRIBUTE_CATALOG_SAVE_ENDPOINT,
                checkStatus
        );
    }
}