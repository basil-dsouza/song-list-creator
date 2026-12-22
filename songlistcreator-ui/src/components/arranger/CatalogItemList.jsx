function CatalogItemList({
    activeTab,
    totalStyles,
    totalVoices,
    visibleStyles,
    visibleVoices,
    searchText,
    onChangeTab,
    onChangeSearch,
    onCreateStyle,
    onEditStyle,
    onDeleteStyle,
    onCreateVoice,
    onEditVoice,
    onDeleteVoice
}) {
    return (
        <div className="space-y-4">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div className="flex gap-2">
                    <button
                        type="button"
                        onClick={() => onChangeTab('styles')}
                        className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                            activeTab === 'styles'
                                ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                                : 'text-gray-400 hover:text-amber-200'
                        }`}
                    >
                        Styles ({totalStyles})
                    </button>
                    <button
                        type="button"
                        onClick={() => onChangeTab('voices')}
                        className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                            activeTab === 'voices'
                                ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                                : 'text-gray-400 hover:text-amber-200'
                        }`}
                    >
                        Voices ({totalVoices})
                    </button>
                </div>

                <div className="flex gap-2">
                    <input
                        type="text"
                        placeholder={`Filter ${activeTab}...`}
                        aria-label={`Filter ${activeTab}`}
                        value={searchText}
                        onChange={(e) => onChangeSearch(e.target.value)}
                        className="input-field text-xs !py-2 w-48 sm:w-64"
                    />
                    {activeTab === 'styles' ? (
                        <button type="button" onClick={onCreateStyle} className="btn-primary text-xs shrink-0">+ Add Style</button>
                    ) : (
                        <button type="button" onClick={onCreateVoice} className="btn-primary text-xs shrink-0">+ Add Voice</button>
                    )}
                </div>
            </div>

            {activeTab === 'styles' ? (
                <div className="glass-panel !p-3 space-y-2 max-h-[500px] overflow-y-auto custom-scrollbar">
                    {visibleStyles.length === 0 ? (
                        <p className="text-center py-6 text-gray-500 text-sm">No styles found.</p>
                    ) : visibleStyles.map(s => (
                        <div key={s.id} className="flex justify-between items-center gap-3 p-3 rounded-lg bg-white/5 border border-amber-900/15">
                            <div className="min-w-0">
                                <p className="font-medium text-sm text-amber-50 truncate">
                                    {s.slotNumber != null ? `#${s.slotNumber} · ` : ''}{s.name}
                                </p>
                                <p className="text-xs text-gray-400 truncate">
                                    {s.bankCategory}{s.bankPage != null ? ` (Pg ${s.bankPage})` : ''} · {s.genre}
                                    {s.timeSig ? ` · ${s.timeSig}` : ''}
                                    {s.defaultBpm ? ` · ${s.defaultBpm} BPM` : ''}
                                    {s.otsEntries?.length ? ` · ${s.otsEntries.length} OTS` : ''}
                                </p>
                            </div>
                            <div className="flex gap-2 shrink-0">
                                <button type="button" onClick={() => onEditStyle(s)} className="btn-secondary text-xs !py-1 !px-2.5">Edit</button>
                                <button type="button" onClick={() => onDeleteStyle(s)} className="px-2.5 py-1 rounded bg-red-900/30 hover:bg-red-900/50 text-red-300 text-xs">Delete</button>
                            </div>
                        </div>
                    ))}
                </div>
            ) : (
                <div className="glass-panel !p-3 space-y-2 max-h-[500px] overflow-y-auto custom-scrollbar">
                    {visibleVoices.length === 0 ? (
                        <p className="text-center py-6 text-gray-500 text-sm">No voices found.</p>
                    ) : visibleVoices.map(v => (
                        <div key={v.id} className="flex justify-between items-center gap-3 p-3 rounded-lg bg-white/5 border border-amber-900/15">
                            <div className="min-w-0">
                                <p className="font-medium text-sm text-amber-50 truncate">
                                    {v.slotNumber != null ? `#${v.slotNumber} · ` : ''}{v.name}
                                </p>
                                <p className="text-xs text-gray-400 truncate">
                                    {v.bankCategory}{v.bankPage != null ? ` (Pg ${v.bankPage})` : ''}
                                    {v.voiceType ? ` · ${v.voiceType}` : ''}
                                </p>
                            </div>
                            <div className="flex gap-2 shrink-0">
                                <button type="button" onClick={() => onEditVoice(v)} className="btn-secondary text-xs !py-1 !px-2.5">Edit</button>
                                <button type="button" onClick={() => onDeleteVoice(v)} className="px-2.5 py-1 rounded bg-red-900/30 hover:bg-red-900/50 text-red-300 text-xs">Delete</button>
                            </div>
                        </div>
                    ))}
                </div>
            )}
        </div>
    )
}

export default CatalogItemList
