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

  # Happu Flow using user attributes, audience list and user behaviour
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

#    Verify edit rule functionality in audience scenario
  @clm @regression
  Scenario: Create draft audience from partner and publish with rule using attributes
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

  # Negative: publish with wrong data using hardcoded values from Examples
  @clm @regression @negative
  Scenario Outline: Negative - Publish audience with wrong data should fail
    When Publish audience with wrong data with hardcoded details:
      | audienceId   | visibility   | scope   | queryStatus   | bodyStatus   | id   | name   | description   | tags   | partnerId   | partnerName   | pullStatus   | createdBy   | createdAt   | updatedAt   |
      | <audienceId> | <visibility> | <scope> | <queryStatus> | <bodyStatus> | <id> | <name> | <description> | <tags> | <partnerId> | <partnerName> | <pullStatus> | <createdBy> | <createdAt> | <updatedAt> |
    Then Audience save API should fail with errorCode <errorCode> and errorMsg "<errorMsg>"

    Examples:
      | audienceId | visibility | scope      | queryStatus | bodyStatus | id     | name      | description | tags            | partnerId                | partnerName | pullStatus | createdBy             | createdAt                      | updatedAt                      | errorCode | errorMsg                                                  |
      | VXRCss     | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRCss | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4014      | Audience is not present for this id                       |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test | udit test   | 12th            | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4020      | Minimum 2 tags are required                               |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test | udit test   |                 | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4019      | Tags cannot be empty                                      |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_xyz     | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4064      | Partner not present                                       |
      |            | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      |        | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4029      | Audience name must be unique. Kindly use a different name |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | false      | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4189      | All delivery mechanisms are inactive                      |
      | VXRC       | PRIVATE    | PERSISTENT | PUBLISHED   | DRAFT      | VXRC   | usit test | udit test   | 12th,2 wheelers | 6964d30a127d5effb761faf4 | CLM_PULL    | true       | udit.gupta@airtel.com | 2026-11-26T06:47:16.198875762Z | 2026-11-26T06:47:16.198875762Z | 4189      | All delivery mechanisms are inactive                      |
