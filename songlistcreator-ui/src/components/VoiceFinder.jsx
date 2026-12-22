import { useState, useMemo, useDeferredValue } from 'react'

function VoiceFinder({
    voices = [],
    loading = false,
    onToggleFavorite,
    onSelectVoice,
    selectedVoiceId
}) {
    const [searchQuery, setSearchQuery] = useState('')
    const deferredSearchQuery = useDeferredValue(searchQuery)
    const [bankFilter, setBankFilter] = useState('')
    const [typeFilter, setTypeFilter] = useState('')
    const [tagFilter, setTagFilter] = useState('')
    const [favoritesOnly, setFavoritesOnly] = useState(false)

    const options = useMemo(() => {
        const banks = new Set()
        const types = new Set()
        const tags = new Set()

        voices.forEach(v => {
            if (v.bankCategory) banks.add(v.bankCategory)
            if (v.voiceType) types.add(v.voiceType)
            v.tags?.forEach(t => t && tags.add(t))
        })

        const sortAlpha = (set) => Array.from(set).sort((a, b) => a.localeCompare(b))
        return {
            banks: sortAlpha(banks),
            types: sortAlpha(types),
            tags: sortAlpha(tags),
        }
    }, [voices])

    const filteredVoices = useMemo(() => {
        const q = deferredSearchQuery.trim().toLowerCase()

        return voices.filter(v => {
            if (favoritesOnly && !v.favorite) return false
            if (bankFilter && v.bankCategory !== bankFilter) return false
            if (typeFilter && v.voiceType !== typeFilter) return false
            if (tagFilter && !(v.tags || []).includes(tagFilter)) return false

            if (q) {
                const haystacks = [
                    v.name,
                    v.bankCategory,
                    v.voiceType,
                    v.notes,
                    v.slotNumber != null ? String(v.slotNumber) : '',
                    ...(v.tags || [])
                ]
                const matched = haystacks.some(h => h && h.toLowerCase().includes(q))
                if (!matched) return false
            }
            return true
        })
    }, [voices, deferredSearchQuery, bankFilter, typeFilter, tagFilter, favoritesOnly])

    const hasActiveFilters = Boolean(searchQuery || bankFilter || typeFilter || tagFilter || favoritesOnly)

    const clearFilters = () => {
        setSearchQuery('')
        setBankFilter('')
        setTypeFilter('')
        setTagFilter('')
        setFavoritesOnly(false)
    }

    if (loading) {
        return <div className="text-center py-10 text-amber-200/60">Loading voices...</div>
    }

    return (
        <div className="space-y-4 text-left">
            <div className="glass-panel p-4! space-y-3">
                <div className="flex flex-col sm:flex-row gap-2.5">
                    <input
                        type="text"
                        placeholder="Search voices by name, slot #, category, notes, or tags..."
                        aria-label="Search voices"
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                        className="input-field text-sm flex-1"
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

                <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                    <select
                        value={bankFilter}
                        onChange={(e) => setBankFilter(e.target.value)}
                        aria-label="Filter by voice category"
                        className="input-field text-xs p-2!"
                    >
                        <option value="">All Categories</option>
                        {options.banks.map(b => <option key={b} value={b}>{b}</option>)}
                    </select>

                    <select
                        value={typeFilter}
                        onChange={(e) => setTypeFilter(e.target.value)}
                        aria-label="Filter by voice type"
                        className="input-field text-xs p-2!"
                    >
                        <option value="">All Voice Types</option>
                        {options.types.map(t => <option key={t} value={t}>{t}</option>)}
                    </select>

                    <select
                        value={tagFilter}
                        onChange={(e) => setTagFilter(e.target.value)}
                        aria-label="Filter by tag"
                        className="input-field text-xs p-2!"
                    >
                        <option value="">All Tags</option>
                        {options.tags.map(t => <option key={t} value={t}>{t}</option>)}
                    </select>
                </div>

                <div className="flex justify-between items-center text-xs text-gray-400">
                    <span>Showing {filteredVoices.length} of {voices.length} voices</span>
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

            {filteredVoices.length === 0 ? (
                <div className="glass-panel text-center py-10 text-gray-500 text-sm">
                    {voices.length === 0 ? 'No voices loaded for this keyboard yet.' : 'No voices match the selected filters.'}
                </div>
            ) : (
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                    {filteredVoices.map(voice => {
                        const isSelected = selectedVoiceId && selectedVoiceId === voice.id
                        return (
                            <div
                                key={voice.id}
                                className={`glass-panel p-4! transition-all ${
                                    isSelected ? 'border-amber-400/60! bg-amber-500/10!' : 'hover:border-amber-900/50'
                                }`}
                            >
                                <div className="flex justify-between items-start gap-2">
                                    <div className="min-w-0 flex-1">
                                        <div className="flex items-center gap-2 flex-wrap">
                                            <span className="text-xs font-mono px-2 py-0.5 rounded bg-navy-950/80 border border-amber-900/30 text-amber-300">
                                                {voice.slotNumber != null ? `#${voice.slotNumber} · ` : ''}
                                                {voice.bankCategory}
                                                {voice.bankPage != null ? ` · Pg ${voice.bankPage}` : ''}
                                            </span>
                                            {voice.voiceType && (
                                                <span className="text-[11px] px-2 py-0.5 rounded bg-white/5 border border-white/10 text-gray-300">
                                                    {voice.voiceType}
                                                </span>
                                            )}
                                        </div>

                                        <h3 className="font-heading font-bold text-base sm:text-lg text-amber-50 mt-1.5">
                                            {voice.name}
                                        </h3>

                                        {voice.tags && voice.tags.length > 0 && (
                                            <div className="flex flex-wrap gap-1.5 mt-2">
                                                {voice.tags.map(tag => (
                                                    <span key={tag} className="text-[11px] bg-amber-500/15 text-amber-200 px-2 py-0.5 rounded-full">
                                                        {tag}
                                                    </span>
                                                ))}
                                            </div>
                                        )}

                                        {voice.notes && (
                                            <p className="text-xs text-gray-400 mt-2 italic">{voice.notes}</p>
                                        )}
                                    </div>

                                    <div className="flex items-center gap-2 shrink-0">
                                        {onToggleFavorite && (
                                            <button
                                                type="button"
                                                onClick={() => onToggleFavorite(voice)}
                                                aria-label={voice.favorite ? `Remove ${voice.name} from favorites` : `Add ${voice.name} to favorites`}
                                                aria-pressed={Boolean(voice.favorite)}
                                                title={voice.favorite ? 'Remove from Favorites' : 'Add to Favorites'}
                                                className={`p-1.5 rounded-lg border transition-colors text-base leading-none ${
                                                    voice.favorite
                                                        ? 'bg-amber-500/20 border-amber-400/50 text-amber-400'
                                                        : 'bg-white/5 border-amber-900/20 text-gray-500 hover:text-amber-300'
                                                }`}
                                            >
                                                {voice.favorite ? '★' : '☆'}
                                            </button>
                                        )}
                                        {onSelectVoice && (
                                            <button
                                                type="button"
                                                onClick={() => onSelectVoice(voice)}
                                                className="btn-secondary text-xs py-1.5! px-3!"
                                            >
                                                {isSelected ? 'Selected' : 'Select'}
                                            </button>
                                        )}
                                    </div>
                                </div>
                            </div>
                        )
                    })}
                </div>
            )}
        </div>
    )
}

export default VoiceFinder
