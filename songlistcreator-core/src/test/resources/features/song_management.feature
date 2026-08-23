Feature: Song Management
  As a musician
  I want to manage songs in my library
  So that I can use them in my setlists

  Scenario: Creating a new song
    Given the song library is empty
    When I create a new song titled "Midnight City" by "M83" with key "Bm" and tempo 105
    Then the song library should contain exactly 1 song
    And the retrieved song should have the title "Midnight City" and artist "M83"

  Scenario: Searching for a song
    Given the song library is empty
    And a song titled "Midnight City" by "M83" exists in the library
    And a song titled "Electric Feel" by "MGMT" exists in the library
    When I search for songs with the query "Midnight"
    Then the search results should contain exactly 1 song titled "Midnight City"

  Scenario: Deleting a song
    Given the song library is empty
    And a song titled "Toxic" by "Britney Spears" exists in the library
    When I delete the song titled "Toxic"
    Then the song "Toxic" should no longer exist in the library
