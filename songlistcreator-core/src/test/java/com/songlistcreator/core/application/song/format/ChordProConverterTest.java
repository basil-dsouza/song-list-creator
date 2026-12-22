package com.songlistcreator.core.application.song.format;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class ChordProConverterTest {

    private final ChordProConverter converter = new ChordProConverter();

    @Test
    void testIsChordLine() {
        assertThat(converter.isChordLine("C  G  Am  F")).isTrue();
        assertThat(converter.isChordLine("C/G  D7  Em9")).isTrue();
        assertThat(converter.isChordLine("C  |  G")).isTrue();
        assertThat(converter.isChordLine("Hello World")).isFalse();
        assertThat(converter.isChordLine("C  Hello")).isFalse();
        assertThat(converter.isChordLine("")).isFalse();
        assertThat(converter.isChordLine("   ")).isFalse();
    }

    @Test
    void testBasicConversion() {
        String input = "C            F\nHello world, how are you?";
        String expected = "[C]Hello world, [F]how are you?";
        
        assertThat(converter.convertToChordPro(input)).isEqualTo(expected);
    }
    
    @Test
    void testChordAtEnd() {
        String input = "C            F     G\nHello world";
        String expected = "[C]Hello world  [F]      [G]";
        
        assertThat(converter.convertToChordPro(input)).isEqualTo(expected);
    }
    
    @Test
    void testMultipleStanzas() {
        String input = 
            "C      G\n" +
            "Line one\n" +
            "Am     F\n" +
            "Line two\n" +
            "\n" +
            "C      G\n" +
            "Chorus time";
            
        String expected = 
            "[C]Line on[G]e\n" +
            "[Am]Line tw[F]o\n" +
            "\n" +
            "[C]Chorus [G]time";
            
        assertThat(converter.convertToChordPro(input)).isEqualTo(expected);
    }
    
    @Test
    void testInstrumentalSection() {
        String input = 
            "Intro:\n" +
            "C  G  Am  F\n" +
            "\n" +
            "Verse 1:\n" +
            "C       G\n" +
            "Singing";
            
        String expected = 
            "Intro:\n" +
            "[C]   [G]   [Am]    [F]\n" +
            "\n" +
            "Verse 1:\n" +
            "[C]Singing [G]";
            
        assertThat(converter.convertToChordPro(input)).isEqualTo(expected);
    }

    @Test
    void testPunctuationOnlyTokensDoNotEmitEmptyBrackets() {
        assertThat(converter.isChordLine("()  ,,")).isFalse();
        assertThat(converter.isChordLine("C  ()  G")).isFalse();
        assertThat(converter.convertToChordPro("()\nHello")).isEqualTo("()\nHello");
    }

    @Test
    void testPreservesTrailingBlankLinesAndExtendedChords() {
        String input = "Cadd9   Cm7b5   C7b9   C6/9\nLyrics\n\n";
        String expected = "[Cadd9]Lyrics  [Cm7b5]        [C7b9]       [C6/9]\n\n";
        assertThat(converter.convertToChordPro(input)).isEqualTo(expected);
    }
}
