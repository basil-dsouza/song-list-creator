Feature: SetList Management
  As a gigging musician
  I want to create and manage setlists
  So that I have an organized list of songs for my performance

  Scenario: Creating an empty setlist
    Given there are no existing setlists
    When I create a new setlist named "Summer Gig 2026"
    Then the system should have a setlist named "Summer Gig 2026"
    And the setlist "Summer Gig 2026" should be empty

  Scenario: Adding songs to a setlist
    Given there are no existing setlists
    And the song library is empty
    And a setlist named "Acoustic Night" exists
    And a song titled "Wonderwall" by "Oasis" exists in the library
    And a song titled "Fast Car" by "Tracy Chapman" exists in the library
    When I add the song "Wonderwall" to the setlist "Acoustic Night"
    And I add the song "Fast Car" to the setlist "Acoustic Night"
    Then the setlist "Acoustic Night" should contain exactly 2 songs
    And the setlist songs should include "Wonderwall"

  Scenario: Removing a song from a setlist
    Given there are no existing setlists
    And the song library is empty
    And a setlist named "Rock Show" exists
    And a song titled "Everlong" by "Foo Fighters" exists in the library
    And I add the song "Everlong" to the setlist "Rock Show"
    When I remove the song "Everlong" from the setlist "Rock Show"
    Then the setlist "Rock Show" should be empty
