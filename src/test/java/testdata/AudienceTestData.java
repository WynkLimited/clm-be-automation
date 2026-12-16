package testdata;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * Loads shared audience hardcoded values from {@code data/json/audienceTestData.json}.
 */
public final class AudienceTestData {

    private static final String RESOURCE_PATH = "data/json/audienceTestData.json";
    private static final AudienceTestDataFile DATA = load();

    private AudienceTestData() {
    }

    public static AudienceTestDataFile get() {
        return DATA;
    }

    public static PartnerData partner() {
        return DATA.getPartner();
    }

    public static CommonAudienceData common() {
        return DATA.getCommon();
    }

    public static AudienceScenarioData publishWithRule() {
        return DATA.getPublishWithRule();
    }

    public static AudienceScenarioData nestedRuleDraft() {
        return DATA.getNestedRuleDraft();
    }

    private static AudienceTestDataFile load() {
        InputStream stream = AudienceTestData.class.getClassLoader().getResourceAsStream(RESOURCE_PATH);
        if (stream == null) {
            throw new IllegalStateException("Audience test data file not found on classpath: " + RESOURCE_PATH);
        }
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            Gson gson = new GsonBuilder().create();
            AudienceTestDataFile data = gson.fromJson(reader, AudienceTestDataFile.class);
            if (data == null || data.getPartner() == null || data.getCommon() == null
                    || data.getPublishWithRule() == null || data.getNestedRuleDraft() == null) {
                throw new IllegalStateException("Audience test data file is incomplete: " + RESOURCE_PATH);
            }
            return data;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load audience test data from " + RESOURCE_PATH, e);
        }
    }

    public static final class AudienceTestDataFile {
        private PartnerData partner;
        private CommonAudienceData common;
        private AudienceScenarioData publishWithRule;
        private AudienceScenarioData nestedRuleDraft;

        public PartnerData getPartner() {
            return partner;
        }

        public CommonAudienceData getCommon() {
            return common;
        }

        public AudienceScenarioData getPublishWithRule() {
            return publishWithRule;
        }

        public AudienceScenarioData getNestedRuleDraft() {
            return nestedRuleDraft;
        }
    }

    public static final class PartnerData {
        private String id;
        private String name;
        private Boolean pullActive;

        public String getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public boolean isPullActive() {
            return pullActive == null || pullActive;
        }
    }

    public static final class CommonAudienceData {
        private String visibility;
        private String scope;
        private String bodyStatus;
        private List<String> tags;
        private String createdBy;
        private String createdAt;
        private String updatedAt;

        public String getVisibility() {
            return visibility;
        }

        public String getScope() {
            return scope;
        }

        public String getBodyStatus() {
            return bodyStatus;
        }

        public List<String> getTags() {
            return tags == null ? Collections.emptyList() : tags;
        }

        public String getCreatedBy() {
            return createdBy;
        }

        public String getCreatedAt() {
            return createdAt;
        }

        public String getUpdatedAt() {
            return updatedAt;
        }
    }

    public static final class AudienceScenarioData {
        private String audienceId;
        private String id;
        private String name;
        private String description;
        private String queryStatus;
        private String updatedBy;
        private List<String> sourcesName;
        private List<String> attributesName;
        private String createdAt;
        private String updatedAt;

        public String getAudienceId() {
            return audienceId == null ? "" : audienceId;
        }

        public String getId() {
            return id == null ? "" : id;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public String getQueryStatus() {
            return queryStatus;
        }

        public String getUpdatedBy() {
            return updatedBy;
        }

        public List<String> getSourcesName() {
            return sourcesName;
        }

        public List<String> getAttributesName() {
            return attributesName;
        }

        public String getCreatedAt() {
            return createdAt;
        }

        public String getUpdatedAt() {
            return updatedAt;
        }
    }
}
