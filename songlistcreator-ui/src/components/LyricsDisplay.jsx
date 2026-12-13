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
                    <h4 key={i} className="text-amber-200/60 font-bold mt-4 mb-1 uppercase text-xs tracking-wider">
                        {normalized}
                    </h4>
                )
                return
            }

            renderedLines.push(
                <div key={i} className="leading-relaxed mb-0.5 whitespace-pre-wrap">
                    {stripped.replace(/[ \t]{2,}/g, ' ').trimEnd()}
                </div>
            )
        })

        return <div>{renderedLines}</div>
    }

    return (
        <div>
            {lines.map((line, i) => {
                if (line.includes('[')) {
                    const parts = line.split(/(\[[^\]]+\])/g)
                    return (
                        <div key={i} className="leading-loose mb-1 flex flex-wrap items-baseline">
                            {parts.map((part, j) => {
                                if (part.startsWith('[') && part.endsWith(']')) {
                                    const chord = part.slice(1, -1)
                                    return (
                                        <span key={j} className="text-amber-400 font-bold mr-1 relative -top-3 text-sm">
                                            {chord}
                                        </span>
                                    )
                                }
                                return <span key={j} className="whitespace-pre-wrap">{part}</span>
                            })}
                        </div>
                    )
                }

                if (isSectionHeading(line)) {
                    return (
                        <h4 key={i} className="text-amber-200/60 font-bold mt-4 mb-2 uppercase text-xs tracking-wider">
                            {line}
                        </h4>
                    )
                }

                return <div key={i} className="min-h-[1.5em]">{line}</div>
            })}
        </div>
    )
}

export default LyricsDisplay
