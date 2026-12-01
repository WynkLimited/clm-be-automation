package model.request.clm;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AudienceRule {
    private String combinator;
    private String type;
    private Boolean not;
    private List<AudienceRule> rules;
    private String attributeName;
    private AttributeValue attributeValue;
    private String operator;
}
