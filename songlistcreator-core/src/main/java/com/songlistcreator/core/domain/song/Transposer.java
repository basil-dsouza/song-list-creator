package com.songlistcreator.core.domain.song;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Transposer {

    private static final List<String> CHROMATIC_SHARP = Arrays.asList(
            "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B");
    private static final List<String> CHROMATIC_FLAT = Arrays.asList(
            "C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B");

    // Regex to find bracketed segments like [Am], [C#m7], [G/B], [Chorus]
    private static final Pattern CHORD_PATTERN = Pattern.compile("\\[(.*?)\\]");

    // Strict chord pattern so non-chord bracketed text ([Chorus], [Bridge], [], etc.) is left untouched
    public static final String VALID_CHORD_REGEX =
            "^([A-G][#b]?)((?:maj|min|m|M|dim|aug|\\+|°|ø|Δ)?(?:6/9|2|4|5|6|7|9|11|13)?(?:sus[24]?|add(?:2|4|6|9|11|13)|maj(?:7|9|11|13)?|min(?:7|9|11|13)?|dim7?|[#b](?:5|9|11|13)|no[35])*)(?:/([A-G][#b]?))?$";
    private static final Pattern VALID_CHORD_PATTERN = Pattern.compile(VALID_CHORD_REGEX);

    public String transpose(String lyrics, String fromKey, int semitones) {
        if (lyrics == null || lyrics.isEmpty() || semitones == 0) {
            return lyrics;
        }

        // Normalize to 0..11
        int steps = Math.floorMod(semitones, 12);
        if (steps == 0) {
            return lyrics;
        }

        StringBuilder sb = new StringBuilder();
        Matcher matcher = CHORD_PATTERN.matcher(lyrics);

        while (matcher.find()) {
            String candidate = matcher.group(1);
            String transposedChord = transposeChord(candidate, steps);
            matcher.appendReplacement(sb, Matcher.quoteReplacement("[" + transposedChord + "]"));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private String transposeChord(String chord, int steps) {
        if (chord == null || chord.isEmpty()) {
            return chord == null ? "" : chord;
        }
        Matcher m = VALID_CHORD_PATTERN.matcher(chord);
        if (!m.matches()) {
            return chord;
        }

        String root = m.group(1);
        String quality = m.group(2) != null ? m.group(2) : "";
        String bass = m.group(3);

        String result = transposeRoot(root, steps) + quality;
        if (bass != null) {
            result = result + "/" + transposeRoot(bass, steps);
        }
        return result;
    }

    private String transposeRoot(String root, int steps) {
        int index;
        boolean useSharps;

        switch (root) {
            case "Cb":
                index = 11;
                useSharps = false;
                break;
            case "Fb":
                index = 4;
                useSharps = false;
                break;
            case "E#":
                index = 5;
                useSharps = true;
                break;
            case "B#":
                index = 0;
                useSharps = true;
                break;
            default:
                index = CHROMATIC_SHARP.indexOf(root);
                useSharps = true;
                if (index == -1) {
                    index = CHROMATIC_FLAT.indexOf(root);
                    useSharps = false;
                }
                break;
        }

        if (index == -1) {
            return root;
        }

        int newIndex = (index + steps) % 12;
        return useSharps ? CHROMATIC_SHARP.get(newIndex) : CHROMATIC_FLAT.get(newIndex);
    }
}
