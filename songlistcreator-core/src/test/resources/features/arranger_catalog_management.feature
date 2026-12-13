Feature: Arranger Catalog Management
  As an admin or musician
  I want to manage arranger keyboards, styles, and voices
  So that each keyboard catalog is accurately maintained

  Background:
    Given the arranger catalog is empty

  Scenario: Creating a keyboard and rejecting duplicate models case-insensitively
    When I create a keyboard with manufacturer "Yamaha", model "PSR-E583", and series "PSR-E"
    Then the catalog should contain 1 keyboard
    And the keyboard "PSR-E583" should have manufacturer "Yamaha" and series "PSR-E"
    When I attempt to create a duplicate keyboard with model "psr-e583"
    Then the keyboard action should fail with an error containing "already exists"
    And the catalog should contain 1 keyboard

  Scenario: Updating keyboard metadata
    Given a keyboard "PSR-E583" by "Yamaha" exists in the catalog
    When I update keyboard "PSR-E583" with series "PSR-E New" and notes "61-key arranger"
    Then the keyboard "PSR-E583" should have series "PSR-E New" and notes "61-key arranger"

  Scenario: Adding, updating, favoriting, and deleting voices on a keyboard
    Given a keyboard "PSR-E583" by "Yamaha" exists in the catalog
    When I add a voice to "PSR-E583" with slot 1, category "Piano", name "Live! Grand Piano", and type "Live!"
    Then keyboard "PSR-E583" should have 1 voice
    When I update voice "Live! Grand Piano" on "PSR-E583" to name "Live! Concert Grand" and tags "warm, ballad"
    And I mark voice "Live! Concert Grand" on "PSR-E583" as favorite
    Then voice "Live! Concert Grand" on "PSR-E583" should be marked as favorite with tags "warm, ballad"
    When I delete voice "Live! Concert Grand" from "PSR-E583"
    Then keyboard "PSR-E583" should have 0 voices

  Scenario: Adding, updating with layered OTS entries, favoriting, and deleting styles
    Given a keyboard "CVP-305" by "Yamaha" exists in the catalog
    When I add a style to "CVP-305" with category "Country", page 2, name "Country Swing", genre "Country", and timeSig "4/4"
    And I update style "Country Swing" on "CVP-305" with OTS slot 1 part "R1" voice "Live! Grand Piano" and OTS slot 1 part "R2" voice "Strings"
    And I mark style "Country Swing" on "CVP-305" as favorite
    Then keyboard "CVP-305" should have 1 style
    And style "Country Swing" on "CVP-305" should be marked as favorite with 2 OTS entries
    When I delete style "Country Swing" from "CVP-305"
    Then keyboard "CVP-305" should have 0 styles

  Scenario: Deleting a keyboard cascades deletion to its styles and voices
    Given a keyboard "PSR-E583" by "Yamaha" exists in the catalog
    And a voice "Rock Organ" exists on "PSR-E583"
    And a style "8BeatModern" exists on "PSR-E583"
    When I delete keyboard "PSR-E583"
    Then the catalog should contain 0 keyboards
    And total voices across all keyboards should be 0
    And total styles across all keyboards should be 0
