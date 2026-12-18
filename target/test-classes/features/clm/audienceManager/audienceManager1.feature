Feature: CLM Audience Manager Create and Publish
  Create draft audience from partner info + tags, then publish with a DataTable-driven rule.

  Background:
    Given Generate JWT auth token for CLM APIs

  # Happy flow using user attributes
  @clm @createAndPublish @regression
  Scenario: Create draft audience from partner and publish with rule using attributes
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator | attributeName | valueType | value        | mvelValue      |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ       | si            | STRING    | 919818484290 | '919818484290' |
      | OR         | false | RULE_GROUP | SINGLE_RULE | EQ       | city          | STRING    | DELHI        | 'DELHI'        |
      | AND        | false | RULE_GROUP | SINGLE_RULE | NEQ      | si            | STRING    | 919818484291 | '919818484291' |
    Then Validate created audience is present in published audience list
    Then Validate created audience details from fetch API

  @clm @regression
  Scenario: Create draft audience from partner and publish with rule using custom file
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator | attributeName                          | valueType | value | mvelValue |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EXISTS   | CL_7874517113481660.primary_identifier | STRING    |       | ''        |
    Then Validate created audience is present in published audience list
    Then Validate created audience details from fetch API

  @clm @regression
  Scenario: Create draft audience from partner and publish with rule using derived attribute
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator | attributeName   | valueType | value      | mvelValue    |
      | OR         | false | RULE_GROUP | SINGLE_RULE | EQ       | SuperExp_toDays | STRING    | 1212323232 | '1212323232' |
    Then Validate created audience is present in published audience list
    Then Validate created audience details from fetch API

  # Happy Flow using user attributes, audience list and user behaviour
  @clm @regression
  Scenario: Create draft audience from partner and publish with rule using attributes, audience list and user behaviour
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator | attributeName    | valueType | value        | mvelValue      |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ       | si               | STRING    | 919818484290 | '919818484290' |
      | OR         | false | RULE_GROUP | SINGLE_RULE | EQ       | DERIVED_AUDIENCE | STRING    | VXRV         | 'VXRV'         |
      | OR         | false | RULE_GROUP | SINGLE_RULE | EQ       | userSegmentRule  | STRING    | delhi        | 'delhi'        |
    Then Validate created audience is present in published audience list
    Then Validate created audience details from fetch API

  @clm @regression
  Scenario: Create draft audience from partner and publish with rule using all types of attributes present
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator | attributeName                          | valueType | value        | mvelValue      |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ       | si                                     | STRING    | 919818484290 | '919818484290' |
      | OR         | false | RULE_GROUP | SINGLE_RULE | EQ       | DERIVED_AUDIENCE                       | STRING    | VXRV         | 'VXRV'         |
      | OR         | false | RULE_GROUP | SINGLE_RULE | EQ       | userSegmentRule                        | STRING    | delhi        | 'delhi'        |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EXISTS   | CL_7874517113481660.primary_identifier | STRING    |              | ''             |
      | OR         | false | RULE_GROUP | SINGLE_RULE | EQ       | SuperExp_toDays                        | STRING    | 1212323232   | '1212323232'   |
    Then Validate created audience is present in published audience list
    Then Validate created audience details from fetch API

#    Verify edit rule functionality in audience scenario
  @clm @regression
  Scenario: Create draft audience from partner and publish with rule using attributes and verify edit functionality
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator | attributeName | valueType | value        | mvelValue      |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ       | si            | STRING    | 919818484290 | '919818484290' |
    Then Validate created audience is present in published audience list
    Then Validate created audience details from fetch API
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator | attributeName | valueType | value | mvelValue |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ       | si            | STRING    | 919   | '919'     |
    Then Validate created audience details from fetch API

  @clm @regression
  Scenario: Create draft audience from partner and publish with rule using all String attribute operators
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator        | attributeName | valueType | value        | mvelValue      |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ              | si_lob        | STRING    | 919818484290 | '919818484290' |
      | OR         | false | RULE_GROUP | SINGLE_RULE | NEQ             | si_lob        | STRING    | DELHI        | 'DELHI'        |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EXISTS          | si_lob        | STRING    | 919818484291 | '919818484291' |
      | AND        | false | RULE_GROUP | SINGLE_RULE | DOES_NOT_EXISTS | si_lob        | STRING    | 919818484291 | '919818484291' |
      | AND        | false | RULE_GROUP | SINGLE_RULE | IN              | si_lob        | STRING    | 919818484291 | '919818484291' |
      | AND        | false | RULE_GROUP | SINGLE_RULE | NOT_IN          | si_lob        | STRING    | 919818484291 | '919818484291' |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQCI            | si_lob        | STRING    | 919818484291 | '919818484291' |
      | AND        | false | RULE_GROUP | SINGLE_RULE | NEQCI           | si_lob        | STRING    | 919818484291 | '919818484291' |
    Then Validate created audience is present in published audience list
    Then Validate created audience details from fetch API

  @clm @regression
  Scenario: Create draft audience from partner and publish with rule using all Number attribute operators
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator        | attributeName | valueType | value        | mvelValue    |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ              | circle_id     | NUMBER    | 919818484290 | 919818484290 |
      | OR         | false | RULE_GROUP | SINGLE_RULE | NEQ             | circle_id     | NUMBER    | 919818484290 | 919818484290 |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EXISTS          | circle_id     | NUMBER    | 919818484291 | 919818484291 |
      | AND        | false | RULE_GROUP | SINGLE_RULE | DOES_NOT_EXISTS | circle_id     | NUMBER    | 919818484291 | 919818484291 |
      | AND        | false | RULE_GROUP | SINGLE_RULE | GREATER_THAN    | circle_id     | NUMBER    | 919818484291 | 919818484291 |
      | AND        | false | RULE_GROUP | SINGLE_RULE | LESS_THAN       | circle_id     | NUMBER    | 919818484291 | 919818484291 |
      | AND        | false | RULE_GROUP | SINGLE_RULE | IN              | circle_id     | NUMBER    | 919818484291 | 919818484291 |
      | AND        | false | RULE_GROUP | SINGLE_RULE | NOT_IN          | circle_id     | NUMBER    | 919818484291 | 919818484291 |
    Then Validate created audience is present in published audience list
    Then Validate created audience details from fetch API

  @clm @regression
  Scenario: Create draft audience from partner and publish with rule using all Boolean attribute operators
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator        | attributeName   | valueType | value | mvelValue |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ              | isAirtelService | BOOLEAN   | true  | true     |
      | OR         | false | RULE_GROUP | SINGLE_RULE | NEQ             | isAirtelService | BOOLEAN   | true  | true      |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EXISTS          | isAirtelService | BOOLEAN   | false | false      |
      | AND        | false | RULE_GROUP | SINGLE_RULE | DOES_NOT_EXISTS | isAirtelService | BOOLEAN   | false | false     |
    Then Validate created audience is present in published audience list
    Then Validate created audience details from fetch API

  # Negative: publish with wrong data using values(other than rule) from Examples
  @clm @regression @negative
  Scenario Outline: Negative - Publish audience with wrong data should fail
    When Publish audience with wrong data with below details:
      | audienceId   | visibility   | scope   | queryStatus   | bodyStatus   | id   | name   | description   | tags   | partnerId   | partnerName   | pullStatus   | createdBy   | createdAt   | updatedAt   |
      | <audienceId> | <visibility> | <scope> | <queryStatus> | <bodyStatus> | <id> | <name> | <description> | <tags> | <partnerId> | <partnerName> | <pullStatus> | <createdBy> | <createdAt> | <updatedAt> |
    Then Audience save API should fail with errorCode <errorCode> and errorMsg "<errorMsg>"

    Examples:
      | audienceId | visibility | scope      | queryStatus | bodyStatus | id     | name      | description | tags            | partnerId                | partnerName | pullStatus | createdBy             | createdAt                      | updatedAt                      | errorCode | errorMsg                                                  |
      | VXRCss     | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRCss | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4014      | Audience is not present for this id                       |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   |           | usit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4005      | Audience name cannot be null                              |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test |             | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4017      | Description cannot be empty                               |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test | udit test   | 12th            | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4020      | Minimum 2 tags are required                               |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test | udit test   |                 | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4019      | Tags cannot be empty                                      |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_xyz     | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4064      | Partner not present                                       |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 |             | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4059      | Partner audience name cannot be Empty/Null                |
      |            | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      |        | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4029      | Audience name must be unique. Kindly use a different name |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | false      | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4189      | All delivery mechanisms are inactive                      |


  # Negative: publish with wrong rule via Examples
  @clm @regression @negative
  Scenario Outline: Negative - Publish audience with hardcoded data and rule from Examples should fail
    When Publish audience with hardcoded data and rule:
      | combinator   | not   | groupType   | ruleType   | operator   | attributeName   | valueType   | value   |
      | <combinator> | <not> | <groupType> | <ruleType> | <operator> | <attributeName> | <valueType> | <value> |
    Then Audience save API should fail with errorCode <errorCode> and errorMsg "<errorMsg>"

    Examples:
      | combinator | not   | groupType  | ruleType    | operator | attributeName | valueType | value        | errorCode | errorMsg                                           |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ       | s             | STRING    | 919818484290 | 4066      | One or more attribute is not present in the system |
#      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ       | s             | STRING    | 919 | TBD      | TBD |    # working now but should fail
#      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ       | s             | STRING    | kjwbjshb | TBD      | TBD |    # working now but should fail
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ       |               | STRING    | 919818484290 | 4012      | Error in saving audience                           |

    # Scenario for publishing audience without partner info
  @clm @regression @negative
  Scenario Outline: Negative - Publish audience without partnerinfo should fail
    When Publish audience without partnerinfo with below details:
      | audienceId   | visibility   | scope   | queryStatus   | bodyStatus   | id   | name   | description   | tags   | partnerId   | partnerName   | pullStatus   | createdBy   | createdAt   | updatedAt   |
      | <audienceId> | <visibility> | <scope> | <queryStatus> | <bodyStatus> | <id> | <name> | <description> | <tags> | <partnerId> | <partnerName> | <pullStatus> | <createdBy> | <createdAt> | <updatedAt> |
    Then Audience save API should fail with errorCode <errorCode> and errorMsg "<errorMsg>"

    Examples:
      | audienceId | visibility | scope      | queryStatus | bodyStatus | id   | name      | description | tags            | partnerId                | partnerName | pullStatus | createdBy             | createdAt                      | updatedAt                      | errorCode | errorMsg                |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4022      | Partner cannot be empty |

  @clm @regression @negative
  Scenario Outline: Negative - Publish audience without Delivery mechanism should fail
    When Publish audience without Delivery mechanism with below details:
      | audienceId   | visibility   | scope   | queryStatus   | bodyStatus   | id   | name   | description   | tags   | partnerId   | partnerName   | pullStatus   | createdBy   | createdAt   | updatedAt   |
      | <audienceId> | <visibility> | <scope> | <queryStatus> | <bodyStatus> | <id> | <name> | <description> | <tags> | <partnerId> | <partnerName> | <pullStatus> | <createdBy> | <createdAt> | <updatedAt> |
    Then Audience save API should fail with errorCode <errorCode> and errorMsg "<errorMsg>"

    Examples:
      | audienceId | visibility | scope      | queryStatus | bodyStatus | id   | name      | description | tags            | partnerId                | partnerName | pullStatus | createdBy             | createdAt                      | updatedAt                      | errorCode | errorMsg                                               |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4169      | Delivery Mechanism cannot be null in Audience Delivery |

  # Happy: create draft then publish with nested RULE_GROUP
  # group=root -> single rule under root; same group name -> nested RULE_GROUP under root
  @clm @regression @nestedRule
  Scenario: Create draft audience with nested rules
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with nested rule:
      | group | combinator | not   | attributeName    | operator | valueType | value        |
      | root  | OR         | false | DERIVED_AUDIENCE | EQ       | STRING    | VXS5         |
      | g1    | AND        | false | si               | EQ       | STRING    | 919818484290 |
      | g1    |            |       | city             | EQ       | STRING    | DELHI        |
      | g2    | AND        | true  | city             | NEQ      | STRING    | UP           |
    Then Validate created audience is present in published audience list
    Then Validate created audience nested rule details from fetch API
