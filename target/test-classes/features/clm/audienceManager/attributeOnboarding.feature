@attribute @clm
Feature: Attribute catalog onboarding

  # -----------------------------
  # POSITIVE - Excel driven
  # -----------------------------
  @smoke @onboarding @clm
  Scenario: Onboard attributes from Excel and verify success
    Given I have attribute data in Excel file.
    When Onboard each attribute from the Excel file
#    Then each attribute should be created successfully

  # -----------------------------
  # NEGATIVE - Scenario Outline (same style as audience)
  # -----------------------------
  @validation @clm
  Scenario Outline: Negative - Attribute catalog save with wrong data should fail
    When Save attribute catalog with wrong data with below details:
      | key   | amTerm   | description   | sourceName   | dataType   | category   | type   | label   | sampleValues   | supportedOperators   | missingTenantHeader   | duplicate   |
      | <key> | <amTerm> | <description> | <sourceName> | <dataType> | <category> | <type> | <label> | <sampleValues> | <supportedOperators> | <missingTenantHeader> | <duplicate> |
    Then Attribute catalog save API should fail with errorCode <errorCode> and errorMsg "<errorMsg>"

    Examples:
      | key         | amTerm      | description | sourceName | dataType | category | type    | label          | sampleValues | supportedOperators | missingTenantHeader | duplicate | errorCode | errorMsg                                               |
      |             | auto_am_01  | desc        | OPTIMUS    | STRING   | STANDARD | DEFAULT | USER_BEHAVIOUR | Mobility     | VALID              | false               | false     | 6041      | Attribute catalog key cannot be null or  empty         |
      | auto_key_01 |             | desc        | OPTIMUS    | STRING   | STANDARD | DEFAULT | USER_BEHAVIOUR | Mobility     | VALID              | false               | false     | 6047      | Am term cannot be null or  empty                       |
      | auto_key_02 | auto_am_02  |             | OPTIMUS    | STRING   | STANDARD | DEFAULT | USER_BEHAVIOUR | Mobility     | VALID              | false               | false     | 6048      | Description cannot be null or  empty                   |
      | auto_key_03 | auto_am_03  | desc        |            | STRING   | STANDARD | DEFAULT | USER_BEHAVIOUR | Mobility     | VALID              | false               | false     | 6042      | Source name cannot be empty                            |
      | auto_key_04 | auto_am_04  | desc        | OPTIMUS    | STRING   | STANDARD | DEFAULT | USER_BEHAVIOUR |              | VALID              | false               | false     | 6034      | Sample values cannot be null or empty                  |
      | auto_key_05 | auto_am_05  | desc        | OPTIMUS    | STRING   | STANDARD | DEFAULT | USER_BEHAVIOUR | Mobility     | EMPTY              | false               | false     | 6035      | Supported operators cannot be null or empty            |
      | auto_key_06 | auto_am_06  | desc        | OPTIMUS    | STRING   | STANDARD | DEFAULT | USER_BEHAVIOUR | Mobility     | VALID              | false               | true      | 6061      | Am Term and source name combination already exists     |
      | auto_key_07 | auto_am_07  | desc        | OPTIMUS    | STRING   | STANDARD | DEFAULT | USER_BEHAVIOUR | Mobility     | VALID              | true                | false     | 6026      | Request cannot be null or empty                        |
      | auto_key_08 | auto_am_08  | desc        | OPTIMUS    |          | STANDARD | DEFAULT | USER_BEHAVIOUR | Mobility     | VALID              | false               | false     | 6063      | Data type cannot be null or empty                      |
      | auto_key_09 | auto_am_09  | desc        | OPTIMUS    | STRING   | STANDARD | DEFAULT |                | Mobility     | VALID              | false               | false     | 6064      | Label cannot be null or empty                          |
      | auto_key_10 | auto_am_10  | desc        | OPTIMUS    | STRING   |          | DEFAULT | USER_BEHAVIOUR | Mobility     | VALID              | false               | false     | 6065      | Category cannot be null or empty                       |
      | auto_key_11 | auto_am_11  | desc        | OPTIMUS    | STRING   | STANDARD |         | USER_BEHAVIOUR | Mobility     | VALID              | false               | false     | 6049      | Attribute type cannot be null or  empty                |
#      | auto_key_12 | auto_am_12  | desc        | OPTIMUS    | STRING   | STANDARD | DEFAULT | USER_BEHAVIOUR | Mobility     | INVALID            | false               | false     | 6002      | Error occurred while creating attribute catalog                             |