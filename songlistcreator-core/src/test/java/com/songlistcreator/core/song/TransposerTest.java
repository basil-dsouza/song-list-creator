package com.songlistcreator.core.song;

import com.songlistcreator.core.domain.song.Transposer;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class TransposerTest {

    private Transposer transposer = new Transposer();

    @Test
    public void testTransposeMajorChords() {
        String input = "Hello [C] World [G]";
        // Transpose C (0) -> D (2 semitones)
        // C - C# - D
        String output = transposer.transpose(input, "C", 2);
        assertEquals("Hello [D] World [A]", output);
    }

    @Test
    public void testTransposeMinorsAndSharps() {
        String input = "[Am] [F#m]";
        // Up 1 semitone: Am -> A#m (or Bbm), F#m -> Gm
        String output = transposer.transpose(input, "C", 1);
        // My simple logic preserves sharp/flat preference of the source note
        // A -> A# (Sharp list), F# -> G (Sharp list)
        assertEquals("[A#m] [Gm]", output);
    }

    @Test
    public void testSlashChords() {
        String input = "[C/G]";
        // Up 2 semitones: C->D, G->A
        String output = transposer.transpose(input, "C", 2);
        assertEquals("[D/A]", output);
    }

    @Test
    public void testLyricsUntouched() {
        String input = "Just some words";
        String output = transposer.transpose(input, "C", 5);
        assertEquals("Just some words", output);
    }

    @Test
    public void testNullAndEmptyLyrics() {
        assertNull(transposer.transpose(null, "C", 2));
        assertEquals("", transposer.transpose("", "C", 2));
        assertEquals("[C]", transposer.transpose("[C]", "C", 12));
        assertEquals("[C]", transposer.transpose("[C]", "C", -12));
    }

    @Test
    public void testMalformedAndSpecialCharactersDoNotCrash() {
        assertEquals("[]", transposer.transpose("[]", "C", 2));
        assertEquals("[C/]", transposer.transpose("[C/]", "C", 2));
        assertEquals("[/G]", transposer.transpose("[/G]", "C", 2));
        assertEquals("[$1] [\\] [foo$bar]", transposer.transpose("[$1] [\\] [foo$bar]", "C", 2));
    }

    @Test
    public void testNonChordBracketsAreUntouched() {
        String input = "[Chorus]\n[Bridge]\n[Verse 1]\n[A capella]\n[C]Hello [G]world";
        String expected = "[Chorus]\n[Bridge]\n[Verse 1]\n[A capella]\n[D]Hello [A]world";
        assertEquals(expected, transposer.transpose(input, "C", 2));
    }

    @Test
    public void testExtendedAndSlashChordsAndNegativeSteps() {
        assertEquals("[D6/9] [Dadd9/F#] [Dm7b5]", transposer.transpose("[C6/9] [Cadd9/E] [Cm7b5]", "C", 2));
        assertEquals("[B] [G]", transposer.transpose("[Db] [A]", "C", -2));
        assertEquals("[A#] [G]", transposer.transpose("[C] [A]", "C", -2));
    }
}
