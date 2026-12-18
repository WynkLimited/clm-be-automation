package stepDefinition.api;

public interface ApiEndpoints {


    String PARTNER_INFO_ENDPOINT = "/audience-admin/account-config/partner/v1/info";
    String AUDIENCE_SAVE_ENDPOINT = "/audience-admin/audience/v1/save";
    String AUDIENCE_LIST_ENDPOINT = "/audience-admin/audience/v1/list";
    String AUDIENCE_FETCH_ENDPOINT = "/audience-admin/audience/v1/fetch";
    String ATTRIBUTE_CATALOG_LIST_ENDPOINT = "/audience-admin/attribute/catalog/v1/list";
    String CUSTOMER_LIST_ATTRIBUTE_FETCH_ENDPOINT = "/audience-admin/customer-list/attribute/v1/fetch";
    String TAG_CATALOG_LIST_ENDPOINT = "/audience-admin/tag-catalog/v1/list";
    String BASE_URL = "https://uclm-backend-preprod.wynk.in";

}
