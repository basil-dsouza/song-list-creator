Feature: User Roles, Allowlist Management, and Audit Tracking

  Scenario: Resolve roles for anonymous, viewer, allowlisted editor, and configured admin
    Given configured admins are "LeadAdmin@Example.com, coAdmin@example.com"
    And the allowlist contains "editor@example.com" with note "Guitarist" added by "leadadmin@example.com"
    Then resolving role for "" returns "ANONYMOUS"
    And resolving role for "random.visitor@example.com" returns "VIEWER"
    And resolving role for "  EDITOR@example.com " returns "EDITOR"
    And resolving role for "leadadmin@example.com" returns "ADMIN"
    And resolving role for "COADMIN@EXAMPLE.COM" returns "ADMIN"

  Scenario: Admin precedence even if also present in allowlist
    Given configured admins are "leadadmin@example.com"
    And the allowlist contains "leadadmin@example.com" with note "Also in allowlist" added by "leadadmin@example.com"
    Then resolving role for "leadadmin@example.com" returns "ADMIN"

  Scenario: Add, update, list, and remove allowlisted users
    Given configured admins are "admin@example.com"
    When I add "  Musician@Example.com " to the allowlist with note "Keyboardist" as "Admin@Example.com"
    And I add "bandmate@example.com" to the allowlist with note "   " as "admin@example.com"
    Then the allowlist contains 2 users sorted by email:
      | email                | note        | addedBy           |
      | bandmate@example.com |             | admin@example.com |
      | musician@example.com | Keyboardist | admin@example.com |
    When I add "musician@example.com" to the allowlist with note "Worship Lead" as "admin@example.com"
    Then the allowlist user "musician@example.com" has note "Worship Lead" and a preserved addedAt timestamp
    When I remove "MUSICIAN@example.com" from the allowlist
    Then resolving role for "musician@example.com" returns "VIEWER"
    And removing "missing@example.com" from the allowlist returns false

  Scenario: Reject invalid emails when adding to allowlist
    When I attempt to add "not-an-email" to the allowlist as "admin@example.com"
    Then adding to the allowlist fails with an error

  Scenario: Track createdBy and modifiedBy audit fields on songs and set lists
    When actor "Creator@Example.com" creates a song titled "Grace"
    Then song "Grace" has createdBy "creator@example.com" and modifiedBy "creator@example.com"
    When actor "SecondEditor@Example.com" updates song "Grace" to title "Grace Updated"
    Then song "Grace Updated" has createdBy "creator@example.com" and modifiedBy "secondeditor@example.com"
    When actor "Creator@Example.com" creates a set list named "Sunday Set"
    Then set list "Sunday Set" has createdBy "creator@example.com" and modifiedBy "creator@example.com"
    When actor "SecondEditor@Example.com" updates set list "Sunday Set" to name "Sunday Evening"
    Then set list "Sunday Evening" has createdBy "creator@example.com" and modifiedBy "secondeditor@example.com"
