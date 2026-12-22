import { useState, useEffect, useMemo, useRef, useCallback, useDeferredValue } from 'react'
import { Link } from 'react-router-dom'
import apiClient from '../api/client'

function SongSelectionList({ mode = 'view', selectedSongIds = [], onSongClick }) {
    const [songs, setSongs] = useState([])
    const [searchQuery, setSearchQuery] = useState('')
    const deferredSearchQuery = useDeferredValue(searchQuery)
    const [selectedTags, setSelectedTags] = useState([])
    const [tagDropdownOpen, setTagDropdownOpen] = useState(false)
    const [tagSearchText, setTagSearchText] = useState('')
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)
    const tagMenuRef = useRef(null)

    const fetchSongs = useCallback(async () => {
        setLoading(true)
        setError(null)
        try {
            const response = await apiClient.get('/api/songs')
            setSongs(response.data)
        } catch (err) {
            console.error('Error fetching songs:', err)
            setError('Failed to load songs. Please try again.')
        } finally {
            setLoading(false)
        }
    }, [])

    useEffect(() => {
        let cancelled = false
        apiClient.get('/api/songs')
            .then(response => {
                if (!cancelled) {
                    setError(null)
                    setSongs(response.data)
                }
            })
            .catch(err => {
                console.error('Error fetching songs:', err)
                if (!cancelled) setError('Failed to load songs. Please try again.')
            })
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => { cancelled = true }
    }, [])

    useEffect(() => {
        const handleOutside = (e) => {
            if (tagMenuRef.current && !tagMenuRef.current.contains(e.target)) {
                setTagDropdownOpen(false)
            }
        }
        document.addEventListener('mousedown', handleOutside)
        return () => document.removeEventListener('mousedown', handleOutside)
    }, [])

    const availableTags = useMemo(() => {
        const counts = new Map()
        songs.forEach(song => {
            const seenInSong = new Set()
            song.tags?.forEach(t => {
                const trimmed = t?.trim()
                if (trimmed && !seenInSong.has(trimmed)) {
                    seenInSong.add(trimmed)
                    counts.set(trimmed, (counts.get(trimmed) || 0) + 1)
                }
            })
        })
        return Array.from(counts.entries())
            .map(([name, count]) => ({ name, count }))
            .sort((a, b) => a.name.localeCompare(b.name, undefined, { sensitivity: 'base' }))
    }, [songs])

    const selectedLowerSet = useMemo(
        () => new Set(selectedTags.map(t => t.toLowerCase())),
        [selectedTags]
    )

    const dropdownOptions = useMemo(() => {
        const q = tagSearchText.trim().toLowerCase()
        return availableTags
            .filter(item => !selectedLowerSet.has(item.name.toLowerCase()))
            .filter(item => !q || item.name.toLowerCase().includes(q))
    }, [availableTags, selectedLowerSet, tagSearchText])

    const filteredSongs = useMemo(() => {
        const query = deferredSearchQuery.toLowerCase()
        return songs.filter(song => {
            if (query) {
                const matchesTitle = song.title?.toLowerCase().includes(query)
                const matchesTags = song.tags?.some(tag => tag.toLowerCase().includes(query))
                if (!matchesTitle && !matchesTags) return false
            }

            if (selectedTags.length > 0) {
                const songTagsLower = new Set((song.tags || []).map(t => t.trim().toLowerCase()))
                const hasAll = selectedTags.every(req => songTagsLower.has(req.toLowerCase()))
                if (!hasAll) return false
            }

            return true
        })
    }, [songs, deferredSearchQuery, selectedTags])

    const addFilterTag = (tagName) => {
        if (!selectedLowerSet.has(tagName.toLowerCase())) {
            setSelectedTags(prev => [...prev, tagName])
        }
        setTagSearchText('')
        setTagDropdownOpen(false)
    }

    const removeFilterTag = (tagName) => {
        setSelectedTags(prev => prev.filter(t => t !== tagName))
    }

    if (loading) return <div className="text-center py-10 text-amber-200/60">Loading songs...</div>
    if (error) {
        return (
            <div className="text-center py-8 px-4 space-y-3 border border-red-500/30 bg-red-950/30 rounded-lg" role="alert">
                <p className="text-red-300 text-sm">{error}</p>
                <button type="button" onClick={fetchSongs} className="btn-secondary text-sm">
                    Retry
                </button>
            </div>
        )
    }

    return (
        <div className="w-full min-w-0 max-w-full">
            <div className="mb-3 sm:mb-4 space-y-2">
                <div className="flex flex-col sm:flex-row gap-2">
                    <input
                        type="text"
                        placeholder="Search songs by title or tags..."
                        className="input-field w-full text-sm flex-1"
                        value={searchQuery}
                        onChange={(e) => setSearchQuery(e.target.value)}
                    />

                    {/* Compact Tag Filter Dropdown */}
                    <div ref={tagMenuRef} className="relative shrink-0">
                        <button
                            type="button"
                            onClick={() => setTagDropdownOpen(!tagDropdownOpen)}
                            disabled={availableTags.length === 0}
                            className={`w-full sm:w-auto px-3 py-2.5 rounded-lg text-xs sm:text-sm border transition-colors flex items-center justify-between gap-2 disabled:opacity-50 ${
                                selectedTags.length > 0
                                    ? 'bg-amber-500/15 border-amber-500/40 text-amber-200'
                                    : 'bg-navy-900/80 border-amber-900/20 text-gray-300 hover:border-amber-500/40'
                            }`}
                        >
                            <span>Filter by Tags{selectedTags.length > 0 ? ` (${selectedTags.length})` : ''}</span>
                            <span className="text-[10px]">▾</span>
                        </button>

                        {tagDropdownOpen && (
                            <div className="absolute right-0 mt-1 w-64 bg-navy-900 border border-amber-900/40 rounded-lg shadow-2xl z-30 p-2 space-y-2 text-left">
                                <input
                                    type="text"
                                    value={tagSearchText}
                                    onChange={(e) => setTagSearchText(e.target.value)}
                                    placeholder="Type to find tag..."
                                    className="input-field text-xs p-1.5!"
                                    autoFocus
                                />
                                <div className="max-h-48 overflow-y-auto custom-scrollbar space-y-0.5">
                                    {dropdownOptions.length === 0 ? (
                                        <p className="text-xs text-gray-500 px-2 py-2 text-center">No matching tags</p>
                                    ) : (
                                        dropdownOptions.map(item => (
                                            <button
                                                key={item.name}
                                                type="button"
                                                onClick={() => addFilterTag(item.name)}
                                                className="w-full text-left px-2.5 py-1.5 rounded text-xs hover:bg-amber-500/15 text-gray-200 flex justify-between items-center transition-colors"
                                            >
                                                <span className="truncate">{item.name}</span>
                                                <span className="text-[11px] font-mono text-gray-500 ml-2">{item.count}</span>
                                            </button>
                                        ))
                                    )}
                                </div>
                            </div>
                        )}
                    </div>
                </div>

                {selectedTags.length > 0 && (
                    <div className="flex flex-wrap items-center gap-1.5 text-xs">
                        <span className="text-amber-200/70 font-medium">Matching all tags:</span>
                        {selectedTags.map(tag => (
                            <span
                                key={tag}
                                className="inline-flex items-center gap-1 bg-amber-500/20 text-amber-200 border border-amber-500/30 px-2 py-0.5 rounded-full"
                            >
                                <span>{tag}</span>
                                <button
                                    type="button"
                                    onClick={() => removeFilterTag(tag)}
                                    className="text-amber-300/70 hover:text-amber-100 leading-none"
                                    aria-label={`Remove tag filter ${tag}`}
                                >
                                    ×
                                </button>
                            </span>
                        ))}
                        <button
                            type="button"
                            onClick={() => setSelectedTags([])}
                            className="text-amber-400 hover:text-amber-300 ml-1"
                        >
                            Clear
                        </button>
                    </div>
                )}
            </div>

            <div className="space-y-2 max-h-[380px] sm:max-h-[500px] overflow-y-auto overflow-x-hidden pr-1 sm:pr-2 custom-scrollbar">
                {filteredSongs.length === 0 ? (
                    <div className="text-center py-8 text-gray-500 border border-amber-900/15 rounded-lg text-sm">
                        {songs.length === 0 ? 'No songs available.' : 'No songs match your search.'}
                    </div>
                ) : (
                    filteredSongs.map(song => (
                        <div
                            key={song.id}
                            onClick={() => mode === 'select' && onSongClick && onSongClick(song)}
                            role={mode === 'select' ? 'button' : undefined}
                            tabIndex={mode === 'select' ? 0 : undefined}
                            aria-pressed={mode === 'select' ? selectedSongIds.includes(song.id) : undefined}
                            onKeyDown={(e) => {
                                if (mode === 'select' && onSongClick && (e.key === 'Enter' || e.key === ' ')) {
                                    e.preventDefault()
                                    onSongClick(song)
                                }
                            }}
                            className={`
                                group p-2.5 sm:p-4 rounded-lg border transition-all relative w-full min-w-0
                                ${mode === 'select'
                                    ? (selectedSongIds.includes(song.id)
                                        ? 'cursor-pointer bg-amber-600/15 border-amber-500/40 hover:bg-amber-600/25'
                                        : 'cursor-pointer bg-white/5 border-amber-900/10 hover:bg-white/10 hover:border-amber-900/30')
                                    : 'bg-white/5 border-amber-900/10 hover:bg-white/10 hover:border-amber-900/30'
                                }
                            `}
                        >
                            <div className="flex justify-between items-start gap-2 min-w-0 w-full">
                                <div className="flex-1 min-w-0 overflow-hidden text-left">
                                    {mode === 'view' ? (
                                        <Link to={`/song/${song.id}`} className="block truncate">
                                            <h3 className="font-bold text-sm sm:text-lg group-hover:text-amber-400 transition-colors truncate">{song.title}</h3>
                                        </Link>
                                    ) : (
                                        <h3 className="font-bold text-sm sm:text-lg group-hover:text-amber-400 transition-colors truncate">{song.title}</h3>
                                    )}
                                    <p className="text-xs sm:text-sm text-gray-400 truncate mt-0.5">{song.artist || 'Unknown Artist'}</p>

                                    <div className="flex gap-1 sm:gap-2 mt-1.5 sm:mt-2 flex-wrap min-w-0 max-w-full">
                                        {song.key && (
                                            <span className="text-[10px] sm:text-xs bg-navy-900/60 border border-amber-900/20 px-1.5 py-0.5 rounded text-amber-200/70 shrink-0">
                                                Key: {song.key}
                                            </span>
                                        )}
                                        {song.tags?.map(tag => (
                                            <span key={tag} className="text-[10px] sm:text-xs bg-amber-500/15 text-amber-200 px-1.5 py-0.5 rounded truncate max-w-[120px]">
                                                {tag}
                                            </span>
                                        ))}
                                    </div>
                                </div>

                                {mode === 'select' && (
                                    <div className={`
                                        w-5 h-5 sm:w-6 sm:h-6 rounded-full border flex items-center justify-center transition-colors shrink-0 mt-0.5
                                        ${selectedSongIds.includes(song.id)
                                            ? 'bg-amber-500 border-amber-500 text-navy-900'
                                            : 'border-white/30 text-transparent group-hover:border-amber-500/50'
                                        }
                                    `}>
                                        <svg xmlns="http://www.w3.org/2000/svg" className="h-3 w-3 sm:h-4 sm:w-4" viewBox="0 0 20 20" fill="currentColor">
                                            <path fillRule="evenodd" d="M16.707 5.293a1 1 0 010 1.414l-8 8a1 1 0 01-1.414 0l-4-4a1 1 0 011.414-1.414L8 12.586l7.293-7.293a1 1 0 011.414 0z" clipRule="evenodd" />
                                        </svg>
                                    </div>
                                )}
                            </div>
                        </div>
                    ))
                )}
            </div>
        </div>
    )
}

export default SongSelectionList
