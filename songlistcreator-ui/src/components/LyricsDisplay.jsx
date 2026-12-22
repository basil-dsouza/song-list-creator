import { memo, useMemo } from 'react'

const SECTION_HEADING_RE = /^(chorus|verse|bridge|intro|outro|pre-chorus|prechorus|tag|refrain|solo|instrumental|interlude|ending|coda|turnaround|vamp)\b/i

function isSectionHeading(text) {
    return SECTION_HEADING_RE.test(text.trim())
}

function parseChordLineIntoWordGroups(line) {
    // Step 1: split line into [{ chord, text }] segments where each [Chord] attaches to the text after it.
    const rawParts = line.split(/(\[[^\]]+\])/g)
    const segments = []
    let pendingChord = null

    for (const part of rawParts) {
        if (!part) continue
        if (part.startsWith('[') && part.endsWith(']')) {
            if (pendingChord !== null) {
                // Consecutive chord like [C][G]
                segments.push({ chord: pendingChord, text: '' })
            }
            pendingChord = part.slice(1, -1)
        } else {
            segments.push({ chord: pendingChord, text: part })
            pendingChord = null
        }
    }
    if (pendingChord !== null) {
        segments.push({ chord: pendingChord, text: '' })
    }

    // Step 2: group segments into word groups so mid-word chords (e.g. Ama[F]zing) never split across lines.
    const groups = []
    let currentWord = []

    const flushWord = () => {
        if (currentWord.length > 0) {
            groups.push(currentWord)
            currentWord = []
        }
    }

    for (const seg of segments) {
        if (seg.text === '') {
            // Standalone chord with no following text (consecutive or end-of-line)
            if (currentWord.length > 0 && seg.chord !== null) {
                currentWord.push({ chord: seg.chord, text: '' })
            } else {
                groups.push([{ chord: seg.chord, text: '' }])
            }
            continue
        }

        const chunks = seg.text.split(/(\s+)/)
        let usedChord = false

        for (const chunk of chunks) {
            if (!chunk) continue
            const chord = usedChord ? null : seg.chord
            usedChord = true

            if (/^\s+$/.test(chunk)) {
                flushWord()
                groups.push([{ chord, text: chunk }])
            } else {
                currentWord.push({ chord, text: chunk })
            }
        }
    }
    flushWord()

    return groups
}

function ChordLyricUnit({ chord, text }) {
    const hasChord = chord !== null && chord !== ''
    return (
        <span className="inline-flex flex-col items-start align-bottom leading-none">
            <span
                className={`text-amber-400 font-bold text-[0.8em] leading-[1.2] min-h-[1.2em] whitespace-pre ${
                    hasChord ? 'pr-1' : ''
                }`}
            >
                {hasChord ? chord : '\u00A0'}
            </span>
            <span className="leading-[1.4] whitespace-pre">
                {text !== '' ? text : '\u00A0'}
            </span>
        </span>
    )
}

function LyricsDisplay({ lyrics, lyricsOnly = false }) {
    const parsedLines = useMemo(() => {
        if (!lyrics) return []
        return lyrics.split('\n').map((line) => {
            if (lyricsOnly) {
                const hadBrackets = /\[[^\]]*\]/.test(line)
                const stripped = line.replace(/\[[^\]]*\]/g, '')
                const normalized = stripped.replace(/[ \t]{2,}/g, ' ').trim()
                if (hadBrackets && normalized === '') {
                    return { kind: 'skip' }
                }
                if (line.trim() === '') {
                    return { kind: 'blank' }
                }
                if (isSectionHeading(normalized)) {
                    return { kind: 'heading', text: normalized }
                }
                return { kind: 'text', text: normalized }
            }
            if (line.includes('[')) {
                return { kind: 'chordLine', groups: parseChordLineIntoWordGroups(line) }
            }
            if (isSectionHeading(line)) {
                return { kind: 'heading', text: line }
            }
            return { kind: 'plain', text: line }
        })
    }, [lyrics, lyricsOnly])

    if (!lyrics) {
        return <p className="text-gray-500 italic">No lyrics provided.</p>
    }

    if (lyricsOnly) {
        return (
            <div>
                {parsedLines.map((item, i) => {
                    if (item.kind === 'skip') return null
                    if (item.kind === 'blank') return <div key={`b-${i}`} className="min-h-[1em]" />
                    if (item.kind === 'heading') {
                        return (
                            <h4 key={`h-${i}`} className="text-amber-200/60 font-bold mt-[1em] mb-[0.25em] uppercase text-[0.75em] tracking-wider">
                                {item.text}
                            </h4>
                        )
                    }
                    return (
                        <div key={`t-${i}`} className="leading-relaxed mb-[0.15em] whitespace-pre-wrap">
                            {item.text}
                        </div>
                    )
                })}
            </div>
        )
    }

    return (
        <div>
            {parsedLines.map((item, i) => {
                if (item.kind === 'chordLine') {
                    return (
                        <div key={`c-${i}`} className="flex flex-wrap items-end gap-y-[0.35em] mb-[0.4em]">
                            {item.groups.map((group, gIdx) => (
                                <span key={`g-${gIdx}`} className="inline-flex items-end whitespace-nowrap">
                                    {group.map((unit, uIdx) => (
                                        <ChordLyricUnit key={`u-${uIdx}`} chord={unit.chord} text={unit.text} />
                                    ))}
                                </span>
                            ))}
                        </div>
                    )
                }
                if (item.kind === 'heading') {
                    return (
                        <h4 key={`h-${i}`} className="text-amber-200/60 font-bold mt-[1em] mb-[0.5em] uppercase text-[0.75em] tracking-wider">
                            {item.text}
                        </h4>
                    )
                }
                return <div key={`p-${i}`} className="min-h-[1.5em] leading-[1.4]">{item.text}</div>
            })}
        </div>
    )
}

export default memo(LyricsDisplay)
