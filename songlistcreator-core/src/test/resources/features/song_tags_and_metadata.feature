Feature: Song Tags, Tempo, and Time Signature Management
  As a musician
  I want consistent song tags, tempo, and time signature metadata
  So that I can categorize and search my song library cleanly

  Background:
    Given the song library is empty

  Scenario: Saving tempo and timeSignature and preserving untouched fields on update
    When I create a song titled "Amazing Grace" with timeSignature " 3/4 ", tempo " 72 BPM ", genre "Hymn", referenceUrl "https://example.com", and rhythm "Waltz"
    Then song "Amazing Grace" should have timeSignature "3/4" and tempo "72 BPM"
    When I update song "Amazing Grace" with timeSignature "   " and tempo "Slow" leaving genre, referenceUrl, and rhythm null
    Then song "Amazing Grace" should have empty timeSignature and tempo "Slow"
    And song "Amazing Grace" should still have genre "Hymn", referenceUrl "https://example.com", and rhythm "Waltz"

  Scenario: Tag normalization trims whitespace, deduplicates per song, and snaps case-insensitive matches to canonical library tags
    When I create a song titled "Silent Night" with tags " Christmas , 80s ,  R&B  , christmas "
    Then song "Silent Night" should have exact tags "Christmas, 80s, R&B"
    When I create a song titled "Jingle Bells" with tags "christmas,   movie   theme  "
    Then song "Jingle Bells" should have exact tags "Christmas, movie theme"

  Scenario: Listing distinct tags with song counts
    When I create a song titled "Song A" with tags "Christmas, Hymn"
    And I create a song titled "Song B" with tags "Christmas, Pop"
    And I create a song titled "Song C" with tags "Hymn"
    Then listing library tags should return:
      | name      | count |
      | Christmas | 2     |
      | Hymn      | 2     |
      | Pop       | 1     |

  Scenario: Bulk renaming and merging tags across all songs without duplicates
    When I create a song titled "Song A" with tags "Xmas, Hymn"
    And I create a song titled "Song B" with tags "Christmas, Xmas, Pop"
    When I rename tag "Xmas" to "Christmas"
    Then the bulk tag operation should update 2 songs
    And song "Song A" should have exact tags "Christmas, Hymn"
    And song "Song B" should have exact tags "Christmas, Pop"

  Scenario: Bulk deleting a tag across all songs
    When I create a song titled "Song A" with tags "4/4, Pop"
    And I create a song titled "Song B" with tags "4/4, Rock"
    When I delete tag "4/4" from the library
    Then the bulk tag operation should update 2 songs
    And song "Song A" should have exact tags "Pop"
    And song "Song B" should have exact tags "Rock"
