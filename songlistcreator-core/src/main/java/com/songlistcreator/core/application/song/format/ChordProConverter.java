package com.songlistcreator.core.application.song.format;

import com.songlistcreator.core.domain.song.Transposer;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChordProConverter {

    private static final Pattern CHORD_PATTERN = Pattern.compile(Transposer.VALID_CHORD_REGEX);
    private static final Pattern TOKEN_PATTERN = Pattern.compile("\\S+");
    private static final Pattern PUNCTUATION_PATTERN = Pattern.compile("[(),]");

    public String convertToChordPro(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }

        String[] lines = input.split("\r?\n", -1);
        List<String> outputLines = new ArrayList<>();

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            
            if (isChordLine(line)) {
                // If it's a chord line, we peek at the next line
                if (i + 1 < lines.length && !isChordLine(lines[i + 1]) && !lines[i + 1].trim().isEmpty()) {
                    // Next line is a non-empty lyric line, merge them
                    String lyricLine = lines[i + 1];
                    String merged = mergeChordsIntoLyrics(line, lyricLine);
                    outputLines.add(merged);
                    i++; // skip the next line as it's been merged
                } else {
                    // It's a chord line but no lyric line follows (e.g. instrumental or end of text)
                    // We just format it as inline chords on its own line
                    outputLines.add(mergeChordsIntoLyrics(line, ""));
                }
            } else {
                // Not a chord line, just add it as is
                outputLines.add(line);
            }
        }

        return String.join("\n", outputLines);
    }

    boolean isChordLine(String line) {
        if (line.trim().isEmpty()) {
            return false;
        }
        String[] tokens = line.trim().split("\\s+");
        int validChords = 0;
        for (String token : tokens) {
            // Remove some common punctuation from tokens just in case
            String cleanToken = PUNCTUATION_PATTERN.matcher(token).replaceAll("");
            if (cleanToken.isEmpty()) {
                return false;
            }
            if (CHORD_PATTERN.matcher(cleanToken).matches()) {
                validChords++;
            } else if (!cleanToken.equals("|") && !cleanToken.equals("-")) {
                // Allow bar lines or dashes, but any other text means it's a lyric line
                return false;
            }
        }
        return validChords > 0;
    }

    private String mergeChordsIntoLyrics(String chordLine, String lyricLine) {
        StringBuilder result = new StringBuilder();
        
        int lyricIndex = 0;
        Matcher m = TOKEN_PATTERN.matcher(chordLine);
        
        while (m.find()) {
            String chord = m.group();
            int chordStartIndex = m.start();
            
            // Append lyrics up to the chord start index
            while (lyricIndex < chordStartIndex && lyricIndex < lyricLine.length()) {
                result.append(lyricLine.charAt(lyricIndex));
                lyricIndex++;
            }
            
            // If lyric line is shorter than chord index, pad with spaces
            while (lyricIndex < chordStartIndex) {
                result.append(" ");
                lyricIndex++;
            }
            
            // Clean up the chord if it has punctuation before wrapping
            String cleanChord = PUNCTUATION_PATTERN.matcher(chord).replaceAll("");
            
            // Append the chord in ChordPro format
            if (!cleanChord.isEmpty() && !cleanChord.equals("|") && !cleanChord.equals("-")) {
                result.append("[").append(cleanChord).append("]");
            } else {
                result.append(chord).append(" ");
            }
        }
        
        // Append the rest of the lyric line
        if (lyricIndex < lyricLine.length()) {
            result.append(lyricLine.substring(lyricIndex));
        }
        
        return result.toString();
    }
}
