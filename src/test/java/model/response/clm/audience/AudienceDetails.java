package model.response.clm.audience;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import model.request.clm.AudienceRule;
import model.request.clm.CreateAudiencePartnerInfo;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AudienceDetails {
    private String status;
    private String id;
    private String name;
    private String description;
    private List<String> tags;
    private List<CreateAudiencePartnerInfo> partnerInfo;
    private String scope;
    private AudienceRule rule;
    private Object sourcesName;
    private Object attributesName;
    private String visibility;
    private String createdBy;
    private String updatedBy;
    private String createdAt;
    private String updatedAt;
}
