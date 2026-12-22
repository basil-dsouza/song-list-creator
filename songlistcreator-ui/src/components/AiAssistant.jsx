import { useState, useEffect, useMemo, useCallback, useRef } from 'react'
import apiClient from '../api/client'
import AiPreviewPanel from './AiPreviewPanel'

const MAX_UPLOAD_BYTES = 5 * 1024 * 1024

const MODES = [
    { id: 'METADATA', label: 'Song Metadata' },
    { id: 'TAG_CLEANUP', label: 'Tag Cleanup & Suggestions' },
    { id: 'ARRANGER_CONFIG', label: 'Arranger Config Selection' }
]

const METADATA_FIELDS = [
    { id: 'artist', label: 'Artist' },
    { id: 'genre', label: 'Genre' },
    { id: 'key', label: 'Key' },
    { id: 'timeSignature', label: 'Time Sig' },
    { id: 'tempo', label: 'Tempo' },
    { id: 'tags', label: 'Tags' }
]

function stripCodeFences(raw) {
    const trimmed = (raw || '').trim()
    const match = trimmed.match(/^```(?:json)?\s*([\s\S]*?)\s*```$/i)
    return match ? match[1].trim() : trimmed
}

function isBlank(v) {
    return v === null || v === undefined || String(v).trim() === ''
}

function AiAssistant({ initialSongId }) {
    const [mode, setMode] = useState('METADATA')
    const [songs, setSongs] = useState([])
    const [tags, setTags] = useState([])
    const [keyboards, setKeyboards] = useState([])
    const [loadingData, setLoadingData] = useState(true)

    // Song selection & filters
    const [selectedSongIds, setSelectedSongIds] = useState(() =>
        initialSongId ? [String(initialSongId)] : []
    )
    const [searchQuery, setSearchQuery] = useState('')
    const [tagFilter, setTagFilter] = useState('')
    const [quickFilters, setQuickFilters] = useState({
        missingTempo: false,
        missingTimeSig: false,
        missingGenre: false,
        missingTags: false,
        noConfig: false
    })
    const [lyricsMode, setLyricsMode] = useState('SUMMARY')

    // Mode 1: Metadata options
    const [metadataFields, setMetadataFields] = useState(['artist', 'genre', 'timeSignature', 'tempo', 'tags'])
    const [onlyIfEmpty, setOnlyIfEmpty] = useState(true)
    const [showFieldOverrides, setShowFieldOverrides] = useState(false)
    const [fieldOnlyIfEmpty, setFieldOnlyIfEmpty] = useState({})

    // Mode 2: Tag cleanup options
    const [includeTaxonomyCleanup, setIncludeTaxonomyCleanup] = useState(true)
    const [includeSongSuggestions, setIncludeSongSuggestions] = useState(Boolean(initialSongId))
    const [suggestRemovals, setSuggestRemovals] = useState(false)
    const [onlySongsWithoutTags, setOnlySongsWithoutTags] = useState(false)

    // Mode 3: Arranger config options
    const [keyboardId, setKeyboardId] = useState('')
    const [styles, setStyles] = useState([])
    const [voices, setVoices] = useState([])
    const [songIdsWithConfig, setSongIdsWithConfig] = useState([])
    const [onlySongsWithoutConfig, setOnlySongsWithoutConfig] = useState(true)
    const [stylePool, setStylePool] = useState('ALL')
    const [styleCategories, setStyleCategories] = useState([])
    const [voicePool, setVoicePool] = useState('OTS_ONLY')
    const [voiceCategories, setVoiceCategories] = useState([])

    // Prompt & response state
    const [generating, setGenerating] = useState(false)
    const [promptResult, setPromptResult] = useState(null)
    const [promptText, setPromptText] = useState('')
    const [copied, setCopied] = useState(false)
    const [promptError, setPromptError] = useState(null)

    const [responseText, setResponseText] = useState('')
    const [parseError, setParseError] = useState(null)
    const [parsedData, setParsedData] = useState(null)
    const [parseNonce, setParseNonce] = useState(0)

    const [applying, setApplying] = useState(false)
    const [applyResult, setApplyResult] = useState(null)
    const copyTimerRef = useRef(null)

    useEffect(() => () => {
        if (copyTimerRef.current) clearTimeout(copyTimerRef.current)
    }, [])

    const loadBaseData = useCallback(async () => {
        try {
            const [songsRes, tagsRes, kbRes] = await Promise.all([
                apiClient.get('/api/songs'),
                apiClient.get('/api/songs/tags'),
                apiClient.get('/api/keyboards')
            ])
            setSongs(songsRes.data || [])
            setTags(tagsRes.data || [])
            const kbList = kbRes.data || []
            setKeyboards(kbList)
            setKeyboardId(prev => {
                if (prev && kbList.some(k => String(k.keyboard.id) === String(prev))) {
                    return String(prev)
                }
                return kbList.length > 0 ? String(kbList[0].keyboard.id) : ''
            })
        } catch (err) {
            console.error('Failed to load AI assistant data:', err)
        } finally {
            setLoadingData(false)
        }
    }, [])

    useEffect(() => {
        let cancelled = false
        Promise.all([
            apiClient.get('/api/songs'),
            apiClient.get('/api/songs/tags'),
            apiClient.get('/api/keyboards')
        ])
            .then(([songsRes, tagsRes, kbRes]) => {
                if (cancelled) return
                setSongs(songsRes.data || [])
                setTags(tagsRes.data || [])
                const kbList = kbRes.data || []
                setKeyboards(kbList)
                setKeyboardId(prev => {
                    if (prev && kbList.some(k => String(k.keyboard.id) === String(prev))) {
                        return String(prev)
                    }
                    return kbList.length > 0 ? String(kbList[0].keyboard.id) : ''
                })
            })
            .catch(err => console.error('Failed to load AI assistant data:', err))
            .finally(() => {
                if (!cancelled) setLoadingData(false)
            })
        return () => { cancelled = true }
    }, [])

    const loadKeyboardData = useCallback(async (kbId) => {
        if (!kbId) {
            setStyles([])
            setVoices([])
            setSongIdsWithConfig([])
            return
        }
        try {
            const [stylesRes, voicesRes, statusRes] = await Promise.all([
                apiClient.get(`/api/keyboards/${kbId}/styles`),
                apiClient.get(`/api/keyboards/${kbId}/voices`),
                apiClient.get(`/api/admin/ai/song-config-status?keyboardId=${kbId}`)
            ])
            setStyles(stylesRes.data || [])
            setVoices(voicesRes.data || [])
            setSongIdsWithConfig((statusRes.data?.songIdsWithConfig || []).map(String))
        } catch (err) {
            console.error('Failed to load keyboard catalog:', err)
        }
    }, [])

    useEffect(() => {
        let cancelled = false
        if (!keyboardId) {
            Promise.resolve().then(() => {
                if (cancelled) return
                setStyles([])
                setVoices([])
                setSongIdsWithConfig([])
            })
            return () => { cancelled = true }
        }
        Promise.all([
            apiClient.get(`/api/keyboards/${keyboardId}/styles`),
            apiClient.get(`/api/keyboards/${keyboardId}/voices`),
            apiClient.get(`/api/admin/ai/song-config-status?keyboardId=${keyboardId}`)
        ])
            .then(([stylesRes, voicesRes, statusRes]) => {
                if (cancelled) return
                setStyles(stylesRes.data || [])
                setVoices(voicesRes.data || [])
                setSongIdsWithConfig((statusRes.data?.songIdsWithConfig || []).map(String))
            })
            .catch(err => console.error('Failed to load keyboard catalog:', err))
        return () => { cancelled = true }
    }, [keyboardId])

    const songsById = useMemo(() => {
        const map = new Map()
        songs.forEach(s => map.set(String(s.id), s))
        return map
    }, [songs])

    const configIdSet = useMemo(() => new Set(songIdsWithConfig.map(String)), [songIdsWithConfig])

    const availableStyleCategories = useMemo(() => {
        const set = new Set()
        styles.forEach(s => {
            if (s.bankCategory) set.add(s.bankCategory)
        })
        return Array.from(set).sort()
    }, [styles])

    const availableVoiceCategories = useMemo(() => {
        const set = new Set()
        voices.forEach(v => {
            if (v.bankCategory) set.add(v.bankCategory)
        })
        return Array.from(set).sort()
    }, [voices])

    const filteredSongs = useMemo(() => {
        const q = searchQuery.trim().toLowerCase()
        return songs.filter(s => {
            if (q) {
                const hay = `${s.title || ''} ${s.artist || ''}`.toLowerCase()
                if (!hay.includes(q)) return false
            }
            if (tagFilter) {
                const songTags = (s.tags || []).map(t => t.toLowerCase())
                if (!songTags.includes(tagFilter.toLowerCase())) return false
            }
            if (quickFilters.missingTempo && !isBlank(s.tempo)) return false
            if (quickFilters.missingTimeSig && !isBlank(s.timeSignature)) return false
            if (quickFilters.missingGenre && !isBlank(s.genre)) return false
            if (quickFilters.missingTags && Array.isArray(s.tags) && s.tags.length > 0) return false
            if (quickFilters.noConfig && keyboardId && configIdSet.has(String(s.id))) return false
            return true
        })
    }, [songs, searchQuery, tagFilter, quickFilters, keyboardId, configIdSet])

    const selectedSet = useMemo(() => new Set(selectedSongIds.map(String)), [selectedSongIds])

    const toggleSong = (id) => {
        const key = String(id)
        setSelectedSongIds(prev => prev.includes(key) ? prev.filter(x => x !== key) : [...prev, key])
    }

    const selectAllFiltered = () => {
        const merged = new Set(selectedSongIds)
        filteredSongs.forEach(s => merged.add(String(s.id)))
        setSelectedSongIds(Array.from(merged))
    }

    const clearSelection = () => setSelectedSongIds([])

    const toggleMetadataField = (fieldId) => {
        setMetadataFields(prev =>
            prev.includes(fieldId) ? prev.filter(f => f !== fieldId) : [...prev, fieldId]
        )
    }

    const toggleCategory = (list, setList, cat) => {
        setList(list.includes(cat) ? list.filter(c => c !== cat) : [...list, cat])
    }

    const handleModeSwitch = (nextMode) => {
        setMode(nextMode)
        setPromptResult(null)
        setPromptText('')
        setPromptError(null)
        setParsedData(null)
        setParseError(null)
        setApplyResult(null)
    }

    const handleGeneratePrompt = async () => {
        setPromptError(null)
        setApplyResult(null)
        setGenerating(true)
        try {
            const payload = {
                mode,
                songIds: selectedSongIds.map(Number),
                lyricsMode
            }
            if (mode === 'METADATA') {
                payload.fields = metadataFields
                payload.onlyIfEmpty = onlyIfEmpty
                payload.fieldOnlyIfEmpty = fieldOnlyIfEmpty
            } else if (mode === 'TAG_CLEANUP') {
                payload.includeTaxonomyCleanup = includeTaxonomyCleanup
                payload.includeSongSuggestions = includeSongSuggestions
                payload.suggestRemovals = suggestRemovals
                payload.onlySongsWithoutTags = onlySongsWithoutTags
            } else if (mode === 'ARRANGER_CONFIG') {
                payload.keyboardId = keyboardId ? Number(keyboardId) : null
                payload.onlySongsWithoutConfig = onlySongsWithoutConfig
                payload.stylePool = stylePool
                payload.styleCategories = styleCategories
                payload.voicePool = voicePool
                payload.voiceCategories = voiceCategories
            }
            const res = await apiClient.post('/api/admin/ai/prompt', payload)
            setPromptResult(res.data)
            setPromptText(res.data.prompt || '')
        } catch (err) {
            setPromptError(err.response?.data?.error || 'Failed to generate prompt.')
        } finally {
            setGenerating(false)
        }
    }

    const handleCopyPrompt = async () => {
        if (!promptText) return
        try {
            await navigator.clipboard.writeText(promptText)
            setCopied(true)
            if (copyTimerRef.current) clearTimeout(copyTimerRef.current)
            copyTimerRef.current = setTimeout(() => setCopied(false), 2000)
        } catch (err) {
            console.error('Clipboard copy failed:', err)
        }
    }

    const handleUploadJson = (e) => {
        const file = e.target.files?.[0]
        if (!file) return
        if (file.size > MAX_UPLOAD_BYTES) {
            setParseError('File is too large. Please upload a JSON file smaller than 5 MB.')
            e.target.value = ''
            return
        }
        const reader = new FileReader()
        reader.onload = () => {
            setResponseText(String(reader.result || ''))
            setParseError(null)
        }
        reader.readAsText(file)
        e.target.value = ''
    }

    const handleParsePreview = () => {
        setParseError(null)
        setApplyResult(null)
        setParsedData(null)

        const cleaned = stripCodeFences(responseText)
        if (!cleaned) {
            setParseError('Paste a JSON response or upload a .json file first.')
            return
        }

        let obj
        try {
            obj = JSON.parse(cleaned)
        } catch (err) {
            setParseError(`Invalid JSON: ${err.message}`)
            return
        }

        if (!obj || typeof obj !== 'object') {
            setParseError('Response must be a JSON object.')
            return
        }

        if (obj.mode && String(obj.mode).toUpperCase() !== mode) {
            setParseError(`JSON mode "${obj.mode}" does not match the active tab "${mode}".`)
            return
        }

        if (mode === 'METADATA' && !Array.isArray(obj.suggestions)) {
            setParseError('Expected a "suggestions" array for METADATA mode.')
            return
        }
        if (mode === 'TAG_CLEANUP' && !Array.isArray(obj.taxonomyActions) && !Array.isArray(obj.songTagChanges)) {
            setParseError('Expected "taxonomyActions" and/or "songTagChanges" arrays for TAG_CLEANUP mode.')
            return
        }
        if (mode === 'ARRANGER_CONFIG' && !Array.isArray(obj.suggestions)) {
            setParseError('Expected a "suggestions" array for ARRANGER_CONFIG mode.')
            return
        }

        setParsedData(obj)
        setParseNonce(n => n + 1)
    }

    const handleApply = async (payload) => {
        setApplying(true)
        setApplyResult(null)
        try {
            const endpoint =
                mode === 'METADATA'
                    ? '/api/admin/ai/apply/metadata'
                    : mode === 'TAG_CLEANUP'
                        ? '/api/admin/ai/apply/tags'
                        : '/api/admin/ai/apply/arranger-configs'
            const res = await apiClient.post(endpoint, payload)
            setApplyResult(res.data)
            await loadBaseData()
            if (keyboardId) {
                await loadKeyboardData(keyboardId)
            }
        } catch (err) {
            setApplyResult({
                updated: 0,
                created: 0,
                skipped: 0,
                errors: [err.response?.data?.error || 'Failed to apply approved changes.'],
                details: []
            })
        } finally {
            setApplying(false)
        }
    }

    const showSongSelector =
        mode !== 'TAG_CLEANUP' || includeSongSuggestions
    const softCap = mode === 'ARRANGER_CONFIG' ? 10 : 20

    if (loadingData) {
        return <div className="text-center py-10 text-amber-200/60">Loading AI Assistant...</div>
    }

    return (
        <div className="space-y-6">
            {/* Header & Mode Switcher */}
            <div className="glass-panel space-y-4">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                    <div>
                        <h3 className="text-lg font-heading font-bold text-amber-100">AI Assistant (Prompt Builder &amp; JSON Apply)</h3>
                        <p className="text-xs text-gray-400">
                            Part 1 workflow ($0 API cost): build a tailored prompt, run it in your external AI tool, paste the JSON back, review diffs, and selectively apply.
                        </p>
                    </div>
                    <span className="text-[10px] font-mono uppercase px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-300 border border-emerald-500/30 self-start sm:self-auto shrink-0">
                        Admin Only
                    </span>
                </div>

                <div className="flex flex-wrap gap-2">
                    {MODES.map(m => (
                        <button
                            key={m.id}
                            type="button"
                            onClick={() => handleModeSwitch(m.id)}
                            className={`px-3.5 py-2 rounded-lg text-xs sm:text-sm font-medium border transition-colors ${
                                mode === m.id
                                    ? 'bg-amber-500/20 text-amber-200 border-amber-400/50'
                                    : 'bg-white/5 text-gray-400 border-amber-900/20 hover:text-amber-200 hover:bg-white/10'
                            }`}
                        >
                            {m.label}
                        </button>
                    ))}
                </div>
            </div>

            {/* Mode-Specific Options */}
            <div className="glass-panel space-y-4">
                <h4 className="text-xs uppercase tracking-wider font-bold text-amber-200/80">1. Configure Options</h4>

                {mode === 'METADATA' && (
                    <div className="space-y-3">
                        <div>
                            <p className="text-xs text-gray-400 mb-2">Fields to suggest:</p>
                            <div className="flex flex-wrap gap-2">
                                {METADATA_FIELDS.map(f => (
                                    <label key={f.id} className={`flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg border text-xs cursor-pointer ${
                                        metadataFields.includes(f.id)
                                            ? 'bg-amber-500/20 text-amber-100 border-amber-400/40'
                                            : 'bg-white/5 text-gray-400 border-amber-900/20'
                                    }`}>
                                        <input
                                            type="checkbox"
                                            checked={metadataFields.includes(f.id)}
                                            onChange={() => toggleMetadataField(f.id)}
                                            className="accent-amber-500"
                                        />
                                        {f.label}
                                    </label>
                                ))}
                            </div>
                        </div>

                        <div className="flex flex-wrap items-center gap-4 pt-1">
                            <label className="flex items-center gap-2 text-xs text-gray-200 cursor-pointer">
                                <input
                                    type="checkbox"
                                    checked={onlyIfEmpty}
                                    onChange={e => setOnlyIfEmpty(e.target.checked)}
                                    className="accent-amber-500"
                                />
                                Only fill if empty (default — avoids overwriting existing values)
                            </label>
                            <button
                                type="button"
                                onClick={() => setShowFieldOverrides(v => !v)}
                                className="text-xs text-amber-300 hover:text-amber-200 underline"
                            >
                                {showFieldOverrides ? 'Hide per-field overrides' : 'Per-field overrides'}
                            </button>
                        </div>

                        {showFieldOverrides && (
                            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2 pt-1">
                                {metadataFields.map(fid => {
                                    const val = fieldOnlyIfEmpty[fid] ?? onlyIfEmpty
                                    const meta = METADATA_FIELDS.find(x => x.id === fid)
                                    return (
                                        <label key={fid} className="flex items-center gap-2 px-2.5 py-1.5 rounded bg-navy-950/50 border border-amber-900/20 text-xs text-gray-300 cursor-pointer">
                                            <input
                                                type="checkbox"
                                                checked={val}
                                                onChange={e => setFieldOnlyIfEmpty(prev => ({ ...prev, [fid]: e.target.checked }))}
                                                className="accent-amber-500"
                                            />
                                            {meta?.label}: empty only
                                        </label>
                                    )
                                })}
                            </div>
                        )}
                    </div>
                )}

                {mode === 'TAG_CLEANUP' && (
                    <div className="space-y-2.5 text-xs text-gray-200">
                        <label className="flex items-center gap-2 cursor-pointer">
                            <input
                                type="checkbox"
                                checked={includeTaxonomyCleanup}
                                onChange={e => setIncludeTaxonomyCleanup(e.target.checked)}
                                className="accent-amber-500"
                            />
                            Library-wide taxonomy cleanup (rename / merge / delete redundant tags across {tags.length} existing tags)
                        </label>
                        <label className="flex items-center gap-2 cursor-pointer">
                            <input
                                type="checkbox"
                                checked={includeSongSuggestions}
                                onChange={e => setIncludeSongSuggestions(e.target.checked)}
                                className="accent-amber-500"
                            />
                            Per-song tag audit &amp; suggestions
                        </label>
                        {includeSongSuggestions && (
                            <div className="pl-6 flex flex-wrap gap-4 pt-1">
                                <label className="flex items-center gap-2 cursor-pointer text-gray-300">
                                    <input
                                        type="checkbox"
                                        checked={suggestRemovals}
                                        onChange={e => setSuggestRemovals(e.target.checked)}
                                        className="accent-amber-500"
                                    />
                                    Suggest tag removals
                                </label>
                                <label className="flex items-center gap-2 cursor-pointer text-gray-300">
                                    <input
                                        type="checkbox"
                                        checked={onlySongsWithoutTags}
                                        onChange={e => setOnlySongsWithoutTags(e.target.checked)}
                                        className="accent-amber-500"
                                    />
                                    Only suggest for songs with no tags
                                </label>
                            </div>
                        )}
                    </div>
                )}

                {mode === 'ARRANGER_CONFIG' && (
                    <div className="space-y-3">
                        <div className="flex flex-wrap items-center gap-3">
                            <label className="text-xs text-gray-400">Target Keyboard:</label>
                            <select
                                value={keyboardId}
                                onChange={e => {
                                    setKeyboardId(e.target.value)
                                    setStyleCategories([])
                                    setVoiceCategories([])
                                }}
                                className="input-field text-xs py-1.5! px-2.5! w-auto min-w-[220px]"
                            >
                                {keyboards.length === 0 && <option value="">No keyboards in catalog</option>}
                                {keyboards.map(({ keyboard }) => (
                                    <option key={keyboard.id} value={keyboard.id}>
                                        {keyboard.manufacturer ? `${keyboard.manufacturer} ` : ''}{keyboard.model}
                                    </option>
                                ))}
                            </select>
                            <span className="text-xs text-gray-400">
                                {styles.length} styles · {voices.length} voices
                            </span>
                        </div>

                        <label className="flex items-center gap-2 text-xs text-gray-200 cursor-pointer">
                            <input
                                type="checkbox"
                                checked={onlySongsWithoutConfig}
                                onChange={e => setOnlySongsWithoutConfig(e.target.checked)}
                                className="accent-amber-500"
                            />
                            Only suggest/apply for songs without a config for this keyboard
                        </label>

                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pt-1">
                            <div className="space-y-2">
                                <label className="block text-xs text-gray-400">Style Pool in Prompt</label>
                                <select
                                    value={stylePool}
                                    onChange={e => setStylePool(e.target.value)}
                                    className="input-field text-xs py-1.5! px-2.5!"
                                >
                                    <option value="ALL">Full Compact Catalog ({styles.length})</option>
                                    <option value="FAVORITES">Favorites Only ({styles.filter(s => s.favorite).length})</option>
                                    <option value="MATCH_TIME_SIG">Match Selected Songs&apos; Time Signature</option>
                                    <option value="CATEGORIES">Filter by Category</option>
                                </select>
                                {stylePool === 'CATEGORIES' && (
                                    <div className="flex flex-wrap gap-1.5 pt-1">
                                        {availableStyleCategories.map(cat => (
                                            <button
                                                key={cat}
                                                type="button"
                                                onClick={() => toggleCategory(styleCategories, setStyleCategories, cat)}
                                                className={`px-2 py-0.5 rounded-full text-[11px] border ${
                                                    styleCategories.includes(cat)
                                                        ? 'bg-amber-500/25 text-amber-200 border-amber-400/50'
                                                        : 'bg-white/5 text-gray-400 border-white/10'
                                                }`}
                                            >
                                                {cat}
                                            </button>
                                        ))}
                                    </div>
                                )}
                            </div>

                            <div className="space-y-2">
                                <label className="block text-xs text-gray-400">Voice Pool in Prompt</label>
                                <select
                                    value={voicePool}
                                    onChange={e => setVoicePool(e.target.value)}
                                    className="input-field text-xs py-1.5! px-2.5!"
                                >
                                    <option value="OTS_ONLY">Use Style&apos;s Built-in OTS Only</option>
                                    <option value="FAVORITES">Favorites Only ({voices.filter(v => v.favorite).length})</option>
                                    <option value="CATEGORIES">Filter by Voice Category</option>
                                    <option value="ALL">Full Compact Catalog ({voices.length})</option>
                                </select>
                                {voicePool === 'CATEGORIES' && (
                                    <div className="flex flex-wrap gap-1.5 pt-1">
                                        {availableVoiceCategories.map(cat => (
                                            <button
                                                key={cat}
                                                type="button"
                                                onClick={() => toggleCategory(voiceCategories, setVoiceCategories, cat)}
                                                className={`px-2 py-0.5 rounded-full text-[11px] border ${
                                                    voiceCategories.includes(cat)
                                                        ? 'bg-amber-500/25 text-amber-200 border-amber-400/50'
                                                        : 'bg-white/5 text-gray-400 border-white/10'
                                                }`}
                                            >
                                                {cat}
                                            </button>
                                        ))}
                                    </div>
                                )}
                            </div>
                        </div>
                    </div>
                )}

                {showSongSelector && (
                    <div className="pt-2 border-t border-amber-900/20 flex flex-wrap items-center gap-3 text-xs">
                        <span className="text-gray-400">Lyrics context:</span>
                        {[
                            { id: 'SUMMARY', label: 'Title/Artist/Chords Summary' },
                            { id: 'SNIPPET', label: 'Lyrics Snippet (~20 lines)' },
                            { id: 'FULL', label: 'Full Lyrics' }
                        ].map(opt => (
                            <label key={opt.id} className="flex items-center gap-1.5 text-gray-300 cursor-pointer">
                                <input
                                    type="radio"
                                    name="lyricsMode"
                                    value={opt.id}
                                    checked={lyricsMode === opt.id}
                                    onChange={() => setLyricsMode(opt.id)}
                                    className="accent-amber-500"
                                />
                                {opt.label}
                            </label>
                        ))}
                    </div>
                )}
            </div>

            {/* Song Selector */}
            {showSongSelector && (
                <div className="glass-panel space-y-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                        <h4 className="text-xs uppercase tracking-wider font-bold text-amber-200/80">
                            2. Select Songs ({selectedSongIds.length} selected)
                        </h4>
                        <div className="flex gap-2">
                            <button type="button" onClick={selectAllFiltered} className="btn-secondary text-xs py-1! px-2.5!">
                                Select Filtered ({filteredSongs.length})
                            </button>
                            <button type="button" onClick={clearSelection} className="btn-secondary text-xs py-1! px-2.5!">
                                Clear
                            </button>
                        </div>
                    </div>

                    {selectedSongIds.length > softCap && (
                        <div className="p-2 rounded bg-amber-500/15 border border-amber-500/30 text-amber-200 text-xs">
                            Tip: You have {selectedSongIds.length} songs selected. Batches of {softCap} or fewer tend to produce more reliable JSON without truncation.
                        </div>
                    )}

                    <div className="flex flex-col sm:flex-row gap-2">
                        <input
                            type="text"
                            value={searchQuery}
                            onChange={e => setSearchQuery(e.target.value)}
                            placeholder="Search songs by title or artist..."
                            className="input-field text-xs py-1.5! flex-1"
                        />
                        <select
                            value={tagFilter}
                            onChange={e => setTagFilter(e.target.value)}
                            className="input-field text-xs py-1.5! w-auto min-w-[160px]"
                        >
                            <option value="">All tags</option>
                            {tags.map(t => (
                                <option key={t.name} value={t.name}>{t.name} ({t.count})</option>
                            ))}
                        </select>
                    </div>

                    <div className="flex flex-wrap gap-1.5">
                        {[
                            { key: 'missingTempo', label: 'Missing Tempo' },
                            { key: 'missingTimeSig', label: 'Missing Time Sig' },
                            { key: 'missingGenre', label: 'Missing Genre' },
                            { key: 'missingTags', label: 'Missing Tags' },
                            ...(mode === 'ARRANGER_CONFIG' && keyboardId ? [{ key: 'noConfig', label: 'No Config for Keyboard' }] : [])
                        ].map(chip => (
                            <button
                                key={chip.key}
                                type="button"
                                onClick={() => setQuickFilters(prev => ({ ...prev, [chip.key]: !prev[chip.key] }))}
                                className={`px-2.5 py-1 rounded-full text-[11px] border transition-colors ${
                                    quickFilters[chip.key]
                                        ? 'bg-amber-500/25 text-amber-200 border-amber-400/50'
                                        : 'bg-white/5 text-gray-400 border-white/10 hover:text-gray-200'
                                }`}
                            >
                                {chip.label}
                            </button>
                        ))}
                    </div>

                    <div className="max-h-60 overflow-y-auto rounded-lg border border-amber-900/20 divide-y divide-white/5 bg-navy-950/40">
                        {filteredSongs.length === 0 ? (
                            <p className="p-4 text-xs text-gray-500 italic text-center">No songs match the current filters.</p>
                        ) : (
                            filteredSongs.map(s => {
                                const hasConfig = keyboardId && configIdSet.has(String(s.id))
                                return (
                                    <label
                                        key={s.id}
                                        className="flex items-center justify-between gap-2 px-3 py-2 text-xs hover:bg-white/5 cursor-pointer"
                                    >
                                        <div className="flex items-center gap-2 min-w-0">
                                            <input
                                                type="checkbox"
                                                checked={selectedSet.has(String(s.id))}
                                                onChange={() => toggleSong(s.id)}
                                                className="accent-amber-500 shrink-0"
                                            />
                                            <span className="font-medium text-amber-50 truncate">{s.title}</span>
                                            {s.artist && <span className="text-gray-400 truncate">— {s.artist}</span>}
                                        </div>
                                        <div className="flex items-center gap-1 shrink-0">
                                            {isBlank(s.tempo) && <span className="px-1.5 py-0.5 rounded bg-white/5 text-gray-400 text-[10px]">no tempo</span>}
                                            {isBlank(s.timeSignature) && <span className="px-1.5 py-0.5 rounded bg-white/5 text-gray-400 text-[10px]">no meter</span>}
                                            {(!s.tags || s.tags.length === 0) && <span className="px-1.5 py-0.5 rounded bg-white/5 text-gray-400 text-[10px]">no tags</span>}
                                            {mode === 'ARRANGER_CONFIG' && hasConfig && (
                                                <span className="px-1.5 py-0.5 rounded bg-emerald-500/15 text-emerald-300 text-[10px]">has config</span>
                                            )}
                                        </div>
                                    </label>
                                )
                            })
                        )}
                    </div>
                </div>
            )}

            {/* Generate & Copy Prompt */}
            <div className="glass-panel space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                    <h4 className="text-xs uppercase tracking-wider font-bold text-amber-200/80">
                        {showSongSelector ? '3.' : '2.'} Generate Prompt
                    </h4>
                    <div className="flex gap-2">
                        <button
                            type="button"
                            onClick={handleGeneratePrompt}
                            disabled={generating}
                            className="btn-primary text-xs sm:text-sm disabled:opacity-50"
                        >
                            {generating ? 'Generating...' : 'Generate Prompt'}
                        </button>
                        {promptText && (
                            <button
                                type="button"
                                onClick={handleCopyPrompt}
                                className="btn-secondary text-xs sm:text-sm"
                            >
                                {copied ? 'Copied!' : 'Copy Prompt'}
                            </button>
                        )}
                    </div>
                </div>

                {promptError && (
                    <div className="p-2.5 rounded-lg bg-red-500/15 border border-red-500/30 text-red-200 text-xs">
                        {promptError}
                    </div>
                )}

                {promptResult && (
                    <div className="space-y-2">
                        <div className="flex flex-wrap gap-2 text-[11px] font-mono">
                            <span className="px-2 py-0.5 rounded bg-white/5 text-gray-300">songs: {promptResult.songCount}</span>
                            {promptResult.skippedSongCount > 0 && (
                                <span className="px-2 py-0.5 rounded bg-amber-500/15 text-amber-200">skipped: {promptResult.skippedSongCount}</span>
                            )}
                            {mode === 'ARRANGER_CONFIG' && (
                                <>
                                    <span className="px-2 py-0.5 rounded bg-white/5 text-gray-300">styles: {promptResult.styleCount}</span>
                                    <span className="px-2 py-0.5 rounded bg-white/5 text-gray-300">voices: {promptResult.voiceCount}</span>
                                </>
                            )}
                            <span className="px-2 py-0.5 rounded bg-amber-500/15 text-amber-200">~{promptResult.estimatedTokens.toLocaleString()} tokens</span>
                        </div>
                        {(promptResult.warnings || []).map((w, i) => (
                            <div key={i} className="p-2 rounded bg-amber-500/15 border border-amber-500/30 text-amber-200 text-xs">
                                {w}
                            </div>
                        ))}
                        <textarea
                            value={promptText}
                            onChange={e => setPromptText(e.target.value)}
                            rows={10}
                            className="input-field font-mono text-xs"
                        />
                    </div>
                )}
            </div>

            {/* Paste / Upload JSON & Preview */}
            <div className="glass-panel space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                    <h4 className="text-xs uppercase tracking-wider font-bold text-amber-200/80">
                        {showSongSelector ? '4.' : '3.'} Paste Response JSON &amp; Preview
                    </h4>
                    <div className="flex gap-2">
                        <label className="btn-secondary text-xs cursor-pointer">
                            Upload .json
                            <input
                                type="file"
                                accept=".json,application/json,text/plain"
                                onChange={handleUploadJson}
                                className="hidden"
                            />
                        </label>
                        <button
                            type="button"
                            onClick={handleParsePreview}
                            className="btn-primary text-xs sm:text-sm"
                        >
                            Parse &amp; Preview
                        </button>
                    </div>
                </div>

                <textarea
                    value={responseText}
                    onChange={e => setResponseText(e.target.value)}
                    rows={8}
                    placeholder="Paste the strict JSON output from your AI tool here (markdown ```json fences are stripped automatically)..."
                    className="input-field font-mono text-xs"
                />

                {parseError && (
                    <div className="p-2.5 rounded-lg bg-red-500/15 border border-red-500/30 text-red-200 text-xs">
                        {parseError}
                    </div>
                )}

                {applyResult && (
                    <div className={`p-3 rounded-lg border text-xs space-y-1.5 ${
                        (applyResult.errors || []).length > 0
                            ? 'bg-amber-500/10 border-amber-500/30 text-amber-100'
                            : 'bg-emerald-500/15 border-emerald-500/30 text-emerald-100'
                    }`}>
                        <div className="font-medium">
                            Apply complete — Updated: {applyResult.updated} · Created: {applyResult.created} · Skipped: {applyResult.skipped}
                            {(applyResult.errors || []).length > 0 ? ` · Errors: ${applyResult.errors.length}` : ''}
                        </div>
                        {(applyResult.details || []).length > 0 && (
                            <ul className="list-disc pl-5 space-y-0.5 text-gray-200">
                                {applyResult.details.map((d, i) => <li key={i}>{d}</li>)}
                            </ul>
                        )}
                        {(applyResult.errors || []).length > 0 && (
                            <ul className="list-disc pl-5 space-y-0.5 text-red-300">
                                {applyResult.errors.map((e, i) => <li key={i}>{e}</li>)}
                            </ul>
                        )}
                    </div>
                )}

                {parsedData && (
                    <div className="pt-3 border-t border-amber-900/20">
                        <AiPreviewPanel
                            key={parseNonce}
                            mode={mode}
                            parsed={parsedData}
                            songsById={songsById}
                            existingTags={tags}
                            keyboardId={keyboardId}
                            styles={styles}
                            voices={voices}
                            songIdsWithConfig={songIdsWithConfig}
                            onlyIfEmpty={onlyIfEmpty}
                            fieldOnlyIfEmpty={fieldOnlyIfEmpty}
                            skipExisting={onlySongsWithoutConfig}
                            applying={applying}
                            onApply={handleApply}
                        />
                    </div>
                )}
            </div>
        </div>
    )
}

export default AiAssistant
