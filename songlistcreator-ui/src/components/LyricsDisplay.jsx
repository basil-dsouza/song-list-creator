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
    if (!lyrics) {
        return <p className="text-gray-500 italic">No lyrics provided.</p>
    }

    const lines = lyrics.split('\n')

    const isSectionHeading = (text) => {
        const trimmed = text.trim()
        return trimmed.startsWith('Chorus') || trimmed.startsWith('Verse') || trimmed.startsWith('Bridge')
    }

    if (lyricsOnly) {
        const renderedLines = []
        lines.forEach((line, i) => {
            const hadBrackets = /\[[^\]]*\]/.test(line)
            const stripped = line.replace(/\[[^\]]*\]/g, '')
            const normalized = stripped.replace(/[ \t]{2,}/g, ' ').trim()

            // Collapse lines that contained only chords and whitespace
            if (hadBrackets && normalized === '') {
                return
            }

            // Preserve intentional blank lines
            if (line.trim() === '') {
                renderedLines.push(<div key={i} className="min-h-[1em]" />)
                return
            }

            if (isSectionHeading(normalized)) {
                renderedLines.push(
                    <h4 key={i} className="text-amber-200/60 font-bold mt-[1em] mb-[0.25em] uppercase text-[0.75em] tracking-wider">
                        {normalized}
                    </h4>
                )
                return
            }

            renderedLines.push(
                <div key={i} className="leading-relaxed mb-[0.15em] whitespace-pre-wrap">
                    {stripped.replace(/[ \t]{2,}/g, ' ').trim()}
                </div>
            )
        })

        return <div>{renderedLines}</div>
    }

    return (
        <div>
            {lines.map((line, i) => {
                if (line.includes('[')) {
                    const groups = parseChordLineIntoWordGroups(line)
                    return (
                        <div key={i} className="flex flex-wrap items-end gap-y-[0.35em] mb-[0.4em]">
                            {groups.map((group, gIdx) => (
                                <span key={gIdx} className="inline-flex items-end whitespace-nowrap">
                                    {group.map((unit, uIdx) => (
                                        <ChordLyricUnit key={uIdx} chord={unit.chord} text={unit.text} />
                                    ))}
                                </span>
                            ))}
                        </div>
                    )
                }

                if (isSectionHeading(line)) {
                    return (
                        <h4 key={i} className="text-amber-200/60 font-bold mt-[1em] mb-[0.5em] uppercase text-[0.75em] tracking-wider">
                            {line}
                        </h4>
                    )
                }

                return <div key={i} className="min-h-[1.5em] leading-[1.4]">{line}</div>
            })}
        </div>
    )
}

export default LyricsDisplay
