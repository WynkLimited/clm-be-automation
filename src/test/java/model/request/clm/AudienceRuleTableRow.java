package model.request.clm;

import lombok.Data;

/**
 * One DataTable row for publish rule.
 * Group fields (combinator / not / groupType) are read from the first row;
 * each row becomes one SINGLE_RULE under that group.
 */
@Data
public class AudienceRuleTableRow {
    private String combinator;
    private String not;
    private String groupType;
    private String ruleType;
    private String operator;
    private String attributeName;
    private String valueType;
    private String value;
    private String mvelValue;
}
