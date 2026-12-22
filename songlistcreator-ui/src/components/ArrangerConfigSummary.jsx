function ArrangerConfigSummary({ dto, compact = false }) {
    if (!dto || !dto.config) return null

    const { config, keyboardModel, style, voices } = dto
    const selectedOtsEntries = (style?.otsEntries && config.otsSlot)
        ? style.otsEntries.filter(o => o.slot === config.otsSlot)
        : []

    return (
        <div className={`rounded-lg border border-amber-500/20 bg-navy-950/60 ${compact ? 'p-2.5 text-xs' : 'p-3.5 text-xs sm:text-sm'} space-y-1.5 text-left`}>
            <div className="flex items-center gap-2 flex-wrap">
                {keyboardModel && (
                    <span className="font-mono text-[11px] px-2 py-0.5 rounded bg-amber-500/15 text-amber-300 border border-amber-500/30">
                        {keyboardModel}
                    </span>
                )}
                {config.label && (
                    <span className="font-semibold text-amber-100">{config.label}</span>
                )}
                {config.default && (
                    <span className="text-[10px] px-1.5 py-0.5 rounded bg-green-500/15 text-green-300 border border-green-500/25">
                        Default
                    </span>
                )}
                {config.tempo && (
                    <span className="font-mono text-amber-200/80">Tempo: {config.tempo}</span>
                )}
                {config.registration && (
                    <span className="font-mono text-gray-300">Reg: {config.registration}</span>
                )}
            </div>

            {style && (
                <div className="text-gray-200 flex flex-wrap items-center gap-x-2 gap-y-1">
                    <span className="text-amber-400/80 font-medium">Style:</span>
                    <span className="font-semibold text-amber-50">{style.name}</span>
                    <span className="font-mono text-[11px] text-gray-400">
                        ({style.slotNumber != null ? `#${style.slotNumber} · ` : ''}{style.bankCategory}{style.bankPage != null ? ` · Pg ${style.bankPage}` : ''})
                    </span>
                    {config.otsSlot && (
                        <span className="font-mono text-[11px] px-1.5 py-0.5 rounded bg-white/5 border border-amber-900/30 text-amber-200">
                            OTS {config.otsSlot}
                            {selectedOtsEntries.length > 0 && (
                                <span className="text-gray-300 ml-1">
                                    ({selectedOtsEntries.map(o => `${o.part ? `[${o.part}] ` : ''}${o.voiceName}`).join(' + ')})
                                </span>
                            )}
                        </span>
                    )}
                </div>
            )}

            {!style && config.otsSlot && (
                <div className="text-gray-300">
                    <span className="text-amber-400/80 font-medium">OTS:</span> Slot {config.otsSlot}
                </div>
            )}

            {voices && voices.length > 0 && (
                <div className="text-gray-200 flex flex-wrap items-center gap-x-3 gap-y-1">
                    <span className="text-amber-400/80 font-medium">Voices:</span>
                    {voices.map((v, idx) => (
                        <span key={`${v.voiceId ?? v.voiceName ?? 'voice'}-${v.part ?? ''}-${idx}`} className="inline-flex items-center gap-1">
                            {v.part && <span className="font-mono text-[11px] text-amber-300/90">[{v.part}]</span>}
                            <span>{v.voiceName}</span>
                            {(v.slotNumber != null || v.bankCategory) && (
                                <span className="font-mono text-[11px] text-gray-400">
                                    ({v.slotNumber != null ? `#${v.slotNumber}` : ''}{v.slotNumber != null && v.bankCategory ? ' · ' : ''}{v.bankCategory || ''}{v.bankPage != null ? ` · Pg ${v.bankPage}` : ''})
                                </span>
                            )}
                        </span>
                    ))}
                </div>
            )}

            {config.notes && (
                <p className="text-gray-400 italic">{config.notes}</p>
            )}
        </div>
    )
}

export default ArrangerConfigSummary
