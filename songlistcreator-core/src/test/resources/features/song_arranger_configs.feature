Feature: Song Arranger Configurations and Set List Linking
  As a musician
  I want to attach one or more keyboard arranger configurations to songs and select them in set lists
  So that I always know which style, OTS, voices, and registration to use when performing

  Background:
    Given the song library is empty
    And the arranger catalog is empty
    And there are no existing setlists
    And song arranger configs are empty

  Scenario: Default flag invariant per song and keyboard
    Given a song titled "Amazing Grace" by "John Newton" exists in the library
    And a keyboard "PSR-E583" by "Yamaha" exists in the catalog
    And a keyboard "CVP-305" by "Yamaha" exists in the catalog
    And a style "Acoustic Waltz" exists on "PSR-E583"
    And a style "Jazz Ballad" exists on "PSR-E583"
    When I add an arranger config to "Amazing Grace" for "PSR-E583" labeled "Standard" with style "Acoustic Waltz" and default false
    Then song "Amazing Grace" should have 1 arranger config
    And the arranger config labeled "Standard" on "Amazing Grace" should be marked default
    When I add an arranger config to "Amazing Grace" for "PSR-E583" labeled "Jazz Solo" with style "Jazz Ballad" and default true
    And I add an arranger config to "Amazing Grace" for "CVP-305" labeled "Clavinova" with voice "Concert Grand" and default false
    Then song "Amazing Grace" should have 3 arranger configs
    And the arranger config labeled "Standard" on "Amazing Grace" should not be marked default
    And the arranger config labeled "Jazz Solo" on "Amazing Grace" should be marked default
    And the arranger config labeled "Clavinova" on "Amazing Grace" should be marked default

  Scenario: Updating, hydrating, deleting, and graceful fallback when catalog voice is deleted
    Given a song titled "Perfect" by "Ed Sheeran" exists in the library
    And a keyboard "PSR-E583" by "Yamaha" exists in the catalog
    And a voice "Live! Grand Piano" exists on "PSR-E583"
    And a style "6/8 Modern Ballad" exists on "PSR-E583"
    When I add an arranger config to "Perfect" for "PSR-E583" labeled "Main" with style "6/8 Modern Ballad", OTS 2, voice part "R1" named "Live! Grand Piano", tempo "63", registration "Bank 1 / Reg 2", and notes "Start with Main A"
    Then the hydrated config for "Perfect" labeled "Main" should include keyboard model "PSR-E583", style "6/8 Modern Ballad", OTS 2, registration "Bank 1 / Reg 2", and resolved voice "Live! Grand Piano"
    When I delete voice "Live! Grand Piano" from "PSR-E583"
    Then the hydrated config for "Perfect" labeled "Main" should still display fallback voice name "Live! Grand Piano"
    When I delete the arranger config labeled "Main" from "Perfect"
    Then song "Perfect" should have 0 arranger configs

  Scenario: Cascade deletion on song delete and keyboard delete without deleting songs
    Given a song titled "Shallow" by "Lady Gaga" exists in the library
    And a keyboard "PSR-E583" by "Yamaha" exists in the catalog
    And a style "Piano Ballad" exists on "PSR-E583"
    And I add an arranger config to "Shallow" for "PSR-E583" labeled "Band" with style "Piano Ballad" and default true
    Then keyboard "PSR-E583" usage summary should report 1 song config
    When I delete keyboard "PSR-E583"
    Then song "Shallow" should still exist in the library
    And song "Shallow" should have 0 arranger configs
    Given a keyboard "CVP-305" by "Yamaha" exists in the catalog
    And I add an arranger config to "Shallow" for "CVP-305" labeled "Piano" with voice "Natural! Grand" and default true
    When I delete the song titled "Shallow"
    Then total song arranger configs in repository should be 0

  Scenario: Two-tier set list resolution with default keyboard, explicit override, and None suppression
    Given a song titled "Song One" by "Artist A" exists in the library
    And a song titled "Song Two" by "Artist B" exists in the library
    And a song titled "Song Three" by "Artist C" exists in the library
    And a keyboard "PSR-E583" by "Yamaha" exists in the catalog
    And a style "8BeatModern" exists on "PSR-E583"
    And a style "Piano Ballad" exists on "PSR-E583"
    And I add an arranger config to "Song One" for "PSR-E583" labeled "Default 8Beat" with style "8BeatModern" and default true
    And I add an arranger config to "Song Two" for "PSR-E583" labeled "Full Band" with style "8BeatModern" and default true
    And I add an arranger config to "Song Two" for "PSR-E583" labeled "Quiet Ballad" with style "Piano Ballad" and default false
    And I add an arranger config to "Song Three" for "PSR-E583" labeled "Default Ballad" with style "Piano Ballad" and default true
    When I create a setlist named "Sunday Set" with default keyboard "PSR-E583" containing:
      | songTitle  | mode          | label        |
      | Song One   | auto          |              |
      | Song Two   | explicit      | Quiet Ballad |
      | Song Three | none          |              |
    Then loading songs for setlist "Sunday Set" should resolve:
      | songTitle  | expectedLabel |
      | Song One   | Default 8Beat |
      | Song Two   | Quiet Ballad  |
      | Song Three | NONE          |
