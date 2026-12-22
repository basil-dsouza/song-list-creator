import { useState, useMemo, useDeferredValue } from 'react'

function StyleFinder({
    styles = [],
    loading = false,
    onToggleFavorite,
    onSelectStyle,
    selectedStyleId,
    initialTimeSig = '',
    initialTargetBpm = ''
}) {
    const [searchQuery, setSearchQuery] = useState('')
    const deferredSearchQuery = useDeferredValue(searchQuery)
    const [genreFilter, setGenreFilter] = useState('')
    const [subGenreFilter, setSubGenreFilter] = useState('')
    const [bankFilter, setBankFilter] = useState('')
    const [timeSigFilter, setTimeSigFilter] = useState(initialTimeSig || '')
    const [feelFilter, setFeelFilter] = useState('')
    const [classFilter, setClassFilter] = useState('')
    const [tagFilter, setTagFilter] = useState('')
    const [targetBpm, setTargetBpm] = useState(initialTargetBpm || '')
    const [favoritesOnly, setFavoritesOnly] = useState(false)
    const [expandedOtsIds, setExpandedOtsIds] = useState({})

    const options = useMemo(() => {
        const genres = new Set()
        const subGenres = new Set()
        const banks = new Set()
        const timeSigs = new Set()
        const feels = new Set()
        const classes = new Set()
        const tags = new Set()

        styles.forEach(s => {
            if (s.genre) genres.add(s.genre)
            if (s.subGenre && (!genreFilter || s.genre === genreFilter)) subGenres.add(s.subGenre)
            if (s.bankCategory) banks.add(s.bankCategory)
            if (s.timeSig) timeSigs.add(s.timeSig)
            if (s.feel) feels.add(s.feel)
            if (s.styleClass) classes.add(s.styleClass)
            s.energyTags?.forEach(t => t && tags.add(t))
        })

        const sortAlpha = (set) => Array.from(set).sort((a, b) => a.localeCompare(b))
        return {
            genres: sortAlpha(genres),
            subGenres: sortAlpha(subGenres),
            banks: sortAlpha(banks),
            timeSigs: sortAlpha(timeSigs),
            feels: sortAlpha(feels),
            classes: sortAlpha(classes),
            tags: sortAlpha(tags),
        }
    }, [styles, genreFilter])

    const filteredStyles = useMemo(() => {
        const q = deferredSearchQuery.trim().toLowerCase()
        const bpm = targetBpm.trim() !== '' ? parseInt(targetBpm, 10) : null

        return styles.filter(s => {
            if (favoritesOnly && !s.favorite) return false
            if (genreFilter && s.genre !== genreFilter) return false
            if (subGenreFilter && s.subGenre !== subGenreFilter) return false
            if (bankFilter && s.bankCategory !== bankFilter) return false
            if (timeSigFilter && s.timeSig !== timeSigFilter) return false
            if (feelFilter && s.feel !== feelFilter) return false
            if (classFilter && s.styleClass !== classFilter) return false
            if (tagFilter && !(s.energyTags || []).includes(tagFilter)) return false

            if (bpm !== null && !Number.isNaN(bpm)) {
                if (s.bpmMin != null && s.bpmMax != null) {
                    if (bpm < s.bpmMin || bpm > s.bpmMax) return false
                } else if (s.bpmMin != null) {
                    if (bpm < s.bpmMin) return false
                } else if (s.bpmMax != null) {
                    if (bpm > s.bpmMax) return false
                } else if (s.defaultBpm != null) {
                    if (Math.abs(s.defaultBpm - bpm) > 15) return false
                } else {
                    return false
                }
            }

            if (q) {
                const haystacks = [
                    s.name,
                    s.subGenre,
                    s.genre,
                    s.bankCategory,
                    s.notes,
                    s.slotNumber != null ? String(s.slotNumber) : '',
                    ...(s.energyTags || []),
                    ...(s.otsEntries || []).map(o => o.voiceName)
                ]
                const matched = haystacks.some(h => h && h.toLowerCase().includes(q))
                if (!matched) return false
            }

            return true
        })
    }, [styles, deferredSearchQuery, genreFilter, subGenreFilter, bankFilter, timeSigFilter, feelFilter, classFilter, tagFilter, targetBpm, favoritesOnly])

    const hasActiveFilters = Boolean(
        searchQuery || genreFilter || subGenreFilter || bankFilter ||
        timeSigFilter || feelFilter || classFilter || tagFilter ||
        targetBpm || favoritesOnly
    )

    const clearFilters = () => {
        setSearchQuery('')
        setGenreFilter('')
        setSubGenreFilter('')
        setBankFilter('')
        setTimeSigFilter('')
        setFeelFilter('')
        setClassFilter('')
        setTagFilter('')
        setTargetBpm('')
        setFavoritesOnly(false)
    }

    const groupOtsBySlot = (otsEntries) => {
        if (!otsEntries || otsEntries.length === 0) return []
        const bySlot = {}
        otsEntries.forEach(entry => {
            if (!bySlot[entry.slot]) bySlot[entry.slot] = []
            bySlot[entry.slot].push(entry)
        })
        return Object.keys(bySlot)
            .sort((a, b) => Number(a) - Number(b))
            .map(slot => ({ slot: Number(slot), entries: bySlot[slot] }))
    }

    const toggleOts = (styleId) => {
        setExpandedOtsIds(prev => ({ ...prev, [styleId]: !prev[styleId] }))
    }

    if (loading) {
        return <div className="text-center py-10 text-amber-200/60">Loading styles...</div>
    }

    return (
        <div className="space-y-4 text-left">
            {/* Filter Controls */}
            <div className="glass-panel p-4! space-y-3">
                <div className="flex flex-col sm:flex-row gap-2.5">
                    <input
                        type="text"
                        placeholder="Search by style name, slot #, notes, tags, or OTS voice..."
                        aria-label="Search styles"
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        className="input-field text-sm flex-1"
                    />
                    <div className="flex gap-2 shrink-0">
                        <input
                            type="number"
                            min="20"
                            max="300"
                            placeholder="Target BPM"
                            aria-label="Target BPM"
                            value={targetBpm}
                            onChange={(e) => setTargetBpm(e.target.value)}
                            className="input-field text-sm w-28"
                            title="Matches styles whose BPM range covers this tempo (or within ±15 of default BPM)"
                        />
                        <button
                            type="button"
                            onClick={() => setFavoritesOnly(!favoritesOnly)}
                            aria-pressed={favoritesOnly}
                            className={`px-3 py-2 rounded-lg text-xs sm:text-sm font-medium border transition-colors shrink-0 ${
                                favoritesOnly
                                    ? 'bg-amber-500/20 text-amber-300 border-amber-400/50'
                                    : 'bg-white/5 text-gray-300 border-amber-900/20 hover:bg-white/10'
                            }`}
                        >
                            ★ Favorites
                        </button>
                    </div>
                </div>

                <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-7 gap-2">
                    <select
                        value={genreFilter}
                        onChange={(e) => { setGenreFilter(e.target.value); setSubGenreFilter('') }}
                        aria-label="Filter by genre"
                        className="input-field text-xs p-2!"
                    >
                        <option value="">All Genres</option>
                        {options.genres.map(g => <option key={g} value={g}>{g}</option>)}
                    </select>

                    <select
                        value={subGenreFilter}
                        onChange={(e) => setSubGenreFilter(e.target.value)}
                        aria-label="Filter by sub-genre"
                        className="input-field text-xs p-2!"
                    >
                        <option value="">All Sub-Genres</option>
                        {options.subGenres.map(sg => <option key={sg} value={sg}>{sg}</option>)}
                    </select>

                    <select
                        value={bankFilter}
                        onChange={(e) => setBankFilter(e.target.value)}
                        aria-label="Filter by panel bank"
                        className="input-field text-xs p-2!"
                    >
                        <option value="">All Panel Banks</option>
                        {options.banks.map(b => <option key={b} value={b}>{b}</option>)}
                    </select>

                    <select
                        value={timeSigFilter}
                        onChange={(e) => setTimeSigFilter(e.target.value)}
                        aria-label="Filter by time signature"
                        className="input-field text-xs p-2!"
                    >
                        <option value="">All Timings</option>
                        {options.timeSigs.map(ts => <option key={ts} value={ts}>{ts}</option>)}
                    </select>

                    <select
                        value={feelFilter}
                        onChange={(e) => setFeelFilter(e.target.value)}
                        aria-label="Filter by feel"
                        className="input-field text-xs p-2!"
                    >
                        <option value="">All Feels</option>
                        {options.feels.map(f => <option key={f} value={f}>{f}</option>)}
                    </select>

                    <select
                        value={classFilter}
                        onChange={(e) => setClassFilter(e.target.value)}
                        aria-label="Filter by style class"
                        className="input-field text-xs p-2!"
                    >
                        <option value="">All Classes</option>
                        {options.classes.map(c => <option key={c} value={c}>{c}</option>)}
                    </select>

                    <select
                        value={tagFilter}
                        onChange={(e) => setTagFilter(e.target.value)}
                        aria-label="Filter by energy tag"
                        className="input-field text-xs p-2!"
                    >
                        <option value="">All Energy Tags</option>
                        {options.tags.map(t => <option key={t} value={t}>{t}</option>)}
                    </select>
                </div>

                <div className="flex justify-between items-center text-xs text-gray-400">
                    <span>Showing {filteredStyles.length} of {styles.length} styles</span>
                    {hasActiveFilters && (
                        <button
                            type="button"
                            onClick={clearFilters}
                            className="text-amber-400 hover:text-amber-300 transition-colors"
                        >
                            Clear Filters
                        </button>
                    )}
                </div>
            </div>

            {/* Results */}
            {filteredStyles.length === 0 ? (
                <div className="glass-panel text-center py-10 text-gray-500 text-sm">
                    {styles.length === 0 ? 'No styles loaded for this keyboard yet.' : 'No styles match the selected filters.'}
                </div>
            ) : (
                <div className="space-y-3">
                    {filteredStyles.map(style => {
                        const otsGroups = groupOtsBySlot(style.otsEntries)
                        const isOtsExpanded = Boolean(expandedOtsIds[style.id])
                        const isSelected = selectedStyleId && selectedStyleId === style.id

                        return (
                            <div
                                key={style.id}
                                className={`glass-panel p-4! transition-all ${
                                    isSelected ? 'border-amber-400/60! bg-amber-500/10!' : 'hover:border-amber-900/50'
                                }`}
                            >
                                <div className="flex justify-between items-start gap-3">
                                    <div className="min-w-0 flex-1">
                                        <div className="flex items-center gap-2 flex-wrap">
                                            <span className="text-xs font-mono px-2 py-0.5 rounded bg-navy-950/80 border border-amber-900/30 text-amber-300">
                                                {style.slotNumber != null ? `#${style.slotNumber} · ` : ''}
                                                {style.bankCategory}
                                                {style.bankPage != null ? ` · Pg ${style.bankPage}` : ''}
                                            </span>
                                            <h3 className="font-heading font-bold text-lg text-amber-50">{style.name}</h3>
                                            {style.styleClass && (
                                                <span className="text-[11px] px-2 py-0.5 rounded bg-white/5 border border-white/10 text-gray-300">
                                                    {style.styleClass}
                                                </span>
                                            )}
                                        </div>

                                        <div className="flex flex-wrap items-center gap-x-4 gap-y-1 mt-2 text-xs text-gray-300">
                                            <span>
                                                <span className="text-gray-500">Genre:</span> {style.genre}
                                                {style.subGenre ? ` / ${style.subGenre}` : ''}
                                            </span>
                                            {style.timeSig && (
                                                <span><span className="text-gray-500">Time:</span> {style.timeSig}</span>
                                            )}
                                            {style.feel && (
                                                <span><span className="text-gray-500">Feel:</span> {style.feel}</span>
                                            )}
                                            {(style.defaultBpm != null || style.bpmMin != null || style.bpmMax != null) && (
                                                <span className="font-mono text-amber-200/90">
                                                    {style.defaultBpm != null ? `${style.defaultBpm} BPM` : ''}
                                                    {(style.bpmMin != null || style.bpmMax != null) && (
                                                        <span className="text-gray-400">
                                                            {style.defaultBpm != null ? ' ' : ''}
                                                            ({style.bpmMin ?? '?'}–{style.bpmMax ?? '?'} BPM)
                                                        </span>
                                                    )}
                                                </span>
                                            )}
                                        </div>

                                        {style.energyTags && style.energyTags.length > 0 && (
                                            <div className="flex flex-wrap gap-1.5 mt-2">
                                                {style.energyTags.map(tag => (
                                                    <span key={tag} className="text-[11px] bg-amber-500/15 text-amber-200 px-2 py-0.5 rounded-full">
                                                        {tag}
                                                    </span>
                                                ))}
                                            </div>
                                        )}

                                        {style.notes && (
                                            <p className="text-xs text-gray-400 mt-2 italic">{style.notes}</p>
                                        )}
                                    </div>

                                    <div className="flex items-center gap-2 shrink-0">
                                        {onToggleFavorite && (
                                            <button
                                                type="button"
                                                onClick={() => onToggleFavorite(style)}
                                                aria-label={style.favorite ? `Remove ${style.name} from favorites` : `Add ${style.name} to favorites`}
                                                aria-pressed={Boolean(style.favorite)}
                                                title={style.favorite ? 'Remove from Favorites' : 'Add to Favorites'}
                                                className={`p-1.5 rounded-lg border transition-colors text-base leading-none ${
                                                    style.favorite
                                                        ? 'bg-amber-500/20 border-amber-400/50 text-amber-400'
                                                        : 'bg-white/5 border-amber-900/20 text-gray-500 hover:text-amber-300'
                                                }`}
                                            >
                                                {style.favorite ? '★' : '☆'}
                                            </button>
                                        )}
                                        {onSelectStyle && (
                                            <button
                                                type="button"
                                                onClick={() => onSelectStyle(style)}
                                                className="btn-secondary text-xs py-1.5! px-3!"
                                            >
                                                {isSelected ? 'Selected' : 'Select'}
                                            </button>
                                        )}
                                    </div>
                                </div>

                                {otsGroups.length > 0 && (
                                    <div className="mt-3 pt-2.5 border-t border-amber-900/20">
                                        <button
                                            type="button"
                                            onClick={() => toggleOts(style.id)}
                                            aria-expanded={isOtsExpanded}
                                            className="text-xs text-amber-400/90 hover:text-amber-300 transition-colors flex items-center gap-1"
                                        >
                                            <span>{isOtsExpanded ? '▾' : '▸'}</span>
                                            <span>One Touch Settings (OTS {otsGroups.map(g => g.slot).join(', ')})</span>
                                        </button>

                                        {isOtsExpanded && (
                                            <div className="mt-2 grid grid-cols-1 sm:grid-cols-2 gap-2">
                                                {otsGroups.map(group => (
                                                    <div key={group.slot} className="bg-navy-950/60 border border-amber-900/20 rounded-lg p-2 text-xs">
                                                        <span className="font-mono font-bold text-amber-400 mr-2">OTS {group.slot}:</span>
                                                        <span className="text-gray-200">
                                                            {group.entries.map((e, idx) => (
                                                                <span key={`${group.slot}-${e.part ?? ''}-${e.voiceName ?? ''}-${idx}`}>
                                                                    {idx > 0 ? ' + ' : ''}
                                                                    {e.part && <span className="text-gray-400 font-mono mr-1">[{e.part}]</span>}
                                                                    {e.voiceName}
                                                                </span>
                                                            ))}
                                                        </span>
                                                    </div>
                                                ))}
                                            </div>
                                        )}
                                    </div>
                                )}
                            </div>
                        )
                    })}
                </div>
            )}
        </div>
    )
}

export default StyleFinder
