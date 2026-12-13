Feature: Arranger Catalog Bulk Import and Export
  As an admin
  I want to preview, bulk upsert, and export keyboard catalogs
  So that AI-generated catalog files can be imported safely without breaking references

  Background:
    Given the arranger catalog is empty

  Scenario: Preview and import a combined catalog with OTS voice resolution and unmatched OTS warning
    When I prepare an import payload for keyboard "PSR-E583" with manufacturer "Yamaha"
    And the import payload includes voice slot 1 category "Piano" name "Live! Grand Piano"
    And the import payload includes style slot 175 category "Country" name "Country Swing" genre "Country" bpmMin 110 defaultBpm 132 bpmMax 156
    And that import style includes OTS slot 1 part "R1" voice "live! grand piano"
    And that import style includes OTS slot 1 part "R2" voice "Warm Pad"
    When I preview the arranger catalog import
    Then the import preview should be valid with keyboardAction "CREATE"
    And the import preview counts should be voicesToCreate 1, voicesToUpdate 0, stylesToCreate 1, stylesToUpdate 0
    And the import preview should contain 1 warning mentioning "Warm Pad"
    When I commit the arranger catalog import
    Then keyboard "PSR-E583" should have 1 voice and 1 style
    And style "Country Swing" on "PSR-E583" should have OTS slot 1 part "R1" resolved to voice "Live! Grand Piano"
    And style "Country Swing" on "PSR-E583" should have OTS slot 1 part "R2" with unresolved voiceId and voiceName "Warm Pad"

  Scenario: Re-importing by slotNumber updates in place and preserves favorite flag and ID
    Given a catalog has been imported for "PSR-E583" with voice slot 1 category "Piano" name "Grand Pno" and style slot 10 category "Pop" name "8Beat" genre "Pop"
    And voice "Grand Pno" on "PSR-E583" is marked as favorite
    And style "8Beat" on "PSR-E583" is marked as favorite
    When I re-import "PSR-E583" with voice slot 1 category "Piano" name "Live! Grand Piano" and style slot 10 category "Pop" name "8Beat Modern" genre "Pop"
    Then the import result should have keyboardAction "UPDATE", voicesToCreate 0, voicesToUpdate 1, stylesToCreate 0, stylesToUpdate 1
    And keyboard "PSR-E583" should have 1 voice and 1 style
    And voice "Live! Grand Piano" on "PSR-E583" should retain its original ID and remain favorite
    And style "8Beat Modern" on "PSR-E583" should retain its original ID and remain favorite

  Scenario: Re-importing a tab-only keyboard without slotNumber upserts by bankCategory and name
    Given a catalog has been imported for tab-only keyboard "CVP-305" with voice category "Piano" page 1 name "Concert Grand"
    When I re-import tab-only keyboard "CVP-305" with voice category "piano" page 2 name "concert grand"
    Then the import result should have keyboardAction "UPDATE", voicesToCreate 0, voicesToUpdate 1, stylesToCreate 0, stylesToUpdate 0
    And keyboard "CVP-305" should have 1 voice and 0 styles

  Scenario: Split uploads allow importing voices first and styles second while preserving voices
    When I import voices-only for "PSR-E583" with voice slot 5 category "Organ" name "Rock Organ"
    And I import styles-only for "PSR-E583" with style slot 20 category "Rock" name "60s Rock" genre "Rock" OTS slot 1 voice "Rock Organ"
    Then keyboard "PSR-E583" should have 1 voice and 1 style
    And style "60s Rock" on "PSR-E583" should have OTS slot 1 part "" resolved to voice "Rock Organ"

  Scenario: Validation errors block commit on invalid BPM bounds, duplicate slotNumber, or invalid OTS slot
    When I prepare an import payload for keyboard "PSR-E583" with manufacturer "Yamaha"
    And the import payload includes voice slot 1 category "Piano" name "Piano A"
    And the import payload includes voice slot 1 category "Piano" name "Piano B"
    And the import payload includes style slot 10 category "Pop" name "Bad BPM" genre "Pop" bpmMin 140 defaultBpm 120 bpmMax 110
    And that import style includes OTS slot 5 part "R1" voice "Piano A"
    When I commit the arranger catalog import
    Then the import preview should be invalid with at least 3 errors
    And the catalog should contain 0 keyboards

  Scenario: Exporting a keyboard catalog strips internal IDs and sorts items cleanly
    Given a catalog has been imported for "PSR-E583" with voice slot 20 category "Strings" name "Strings" and voice slot 1 category "Piano" name "Grand Piano"
    When I export the catalog for keyboard "PSR-E583"
    Then the exported catalog should have model "PSR-E583" and 2 voices ordered by slot 1 then 20
    And the exported voice 0 should have no internal id or keyboardId
