Feature: CLM Audience Manager Create and Publish
  Create draft audience from partner info + tags, then publish with a DataTable-driven rule.

  Background:
    Given Generate JWT auth token for CLM APIs

  # Happy flow
  @clm @createAndPublish
  Scenario: Create draft audience from partner and publish with rule
    When Fetch partner "CLM_PULL" from audience manager partner info API
    When Fetch first 2 tags from audience tag catalog API
    When Create draft audience using selected partner and tags
    When Publish draft audience with rule:
      | combinator | not   | groupType  | ruleType    | operator | attributeName | valueType | value        | mvelValue        |
      | AND        | false | RULE_GROUP | SINGLE_RULE | EQ       | si            | STRING    | 919818484290 | '919818484290'   |
      | OR        | false | RULE_GROUP | SINGLE_RULE | EQ       | city          | STRING    | DELHI        | 'DELHI'          |
      | AND        | false | RULE_GROUP | SINGLE_RULE | NEQ       | si          | STRING    | 919818484291        | '919818484291'          |
    Then Validate created audience is present in published audience list
    Then Validate created audience details from fetch API
