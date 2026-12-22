import { useState, useEffect, useCallback } from 'react'
import { useParams, Link, useNavigate } from 'react-router-dom'
import axios from 'axios'
import { useAuth } from '../context/useAuth'
import AddToSetListModal from './AddToSetListModal'
import ArrangerConfigSummary from './ArrangerConfigSummary'
import SongArrangerConfigModal from './SongArrangerConfigModal'
import LyricsDisplay from './LyricsDisplay'
import ZoomControls from './ZoomControls'

const SELECTED_KEYBOARD_STORAGE_KEY = 'slc_selected_keyboard'

function SongViewer() {
    const { id } = useParams()
    const navigate = useNavigate()
    const { isEditor, isAdmin } = useAuth()
    const [song, setSong] = useState(null)
    const [transpose, setTranspose] = useState(0)
    const [zoom, setZoom] = useState(100)
    const [showAddModal, setShowAddModal] = useState(false)
    const [loading, setLoading] = useState(true)

    // Arranger configs & device-remembered keyboard selection
    const [keyboards, setKeyboards] = useState([])
    const [configs, setConfigs] = useState([])
    const [selectedKeyboard, setSelectedKeyboard] = useState(() => {
        try {
            return localStorage.getItem(SELECTED_KEYBOARD_STORAGE_KEY) || ''
        } catch {
            return ''
        }
    })
    const [configModalState, setConfigModalState] = useState(null) // { existingDto: ... }

    const loadSongAndConfigs = useCallback(async (semitones) => {
        try {
            const [songRes, kbRes, cfgRes] = await Promise.all([
                axios.get(`/api/songs/${id}/transpose?semitones=${semitones}`),
                axios.get('/api/keyboards'),
                axios.get(`/api/songs/${id}/arranger-configs`)
            ])
            setSong(songRes.data)
            setKeyboards(kbRes.data)
            setConfigs(cfgRes.data)
            setSelectedKeyboard(prev => {
                if (prev === 'none') return 'none'
                if (prev && kbRes.data.some(k => String(k.keyboard.id) === String(prev))) {
                    return String(prev)
                }
                if (kbRes.data.length > 0) {
                    const firstId = String(kbRes.data[0].keyboard.id)
                    try { localStorage.setItem(SELECTED_KEYBOARD_STORAGE_KEY, firstId) } catch { /* ignore */ }
                    return firstId
                }
                return ''
            })
        } catch (err) {
            console.error(err)
        } finally {
            setLoading(false)
        }
    }, [id])

    useEffect(() => {
        let cancelled = false
        Promise.all([
            axios.get(`/api/songs/${id}/transpose?semitones=0`),
            axios.get('/api/keyboards'),
            axios.get(`/api/songs/${id}/arranger-configs`)
        ])
            .then(([songRes, kbRes, cfgRes]) => {
                if (cancelled) return
                setSong(songRes.data)
                setKeyboards(kbRes.data)
                setConfigs(cfgRes.data)
                setSelectedKeyboard(prev => {
                    if (prev === 'none') return 'none'
                    if (prev && kbRes.data.some(k => String(k.keyboard.id) === String(prev))) {
                        return String(prev)
                    }
                    if (kbRes.data.length > 0) {
                        const firstId = String(kbRes.data[0].keyboard.id)
                        try { localStorage.setItem(SELECTED_KEYBOARD_STORAGE_KEY, firstId) } catch { /* ignore */ }
                        return firstId
                    }
                    return ''
                })
            })
            .catch(err => console.error(err))
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => { cancelled = true }
    }, [id])

    const handleTranspose = async (delta) => {
        const newSteps = transpose + delta
        setTranspose(newSteps)
        try {
            const res = await axios.get(`/api/songs/${id}/transpose?semitones=${newSteps}`)
            setSong(res.data)
        } catch (err) {
            console.error(err)
        }
    }

    const handleKeyboardSelect = (value) => {
        setSelectedKeyboard(value)
        try {
            localStorage.setItem(SELECTED_KEYBOARD_STORAGE_KEY, value)
        } catch {
            // ignore storage quota errors
        }
    }

    const refreshConfigs = async () => {
        try {
            const res = await axios.get(`/api/songs/${id}/arranger-configs`)
            setConfigs(res.data)
        } catch (err) {
            console.error('Failed to refresh arranger configs:', err)
        }
    }

    const handleDeleteConfig = async (dto) => {
        const label = dto.config?.label || dto.style?.name || 'this configuration'
        if (!window.confirm(`Remove arranger config "${label}" from this song?`)) return
        try {
            await axios.delete(`/api/songs/${id}/arranger-configs/${dto.config.id}`)
            await refreshConfigs()
        } catch (err) {
            console.error('Failed to delete arranger config:', err)
        }
    }

    const handleDelete = async () => {
        if (confirm('Are you sure you want to delete this song?')) {
            try {
                console.log(`[SongViewer] Deleting song ${id}`)
                await axios.delete(`/api/songs/${id}`)
                console.log(`[SongViewer] Deleted song ${id}`)
                navigate('/')
            } catch (error) {
                console.error('[SongViewer] Error deleting song:', error)
            }
        }
    }

    if (loading || !song) return <div className="text-center py-10 text-amber-200/60">Loading...</div>

    const visibleConfigs = selectedKeyboard === 'none'
        ? []
        : selectedKeyboard
            ? configs.filter(c => String(c.config?.keyboardId) === String(selectedKeyboard))
            : configs

    return (
        <div className="max-w-4xl mx-auto text-left relative px-1 sm:px-0">
            {/* Header — stacks on mobile */}
            <div className="mb-6 flex flex-col sm:flex-row sm:justify-between sm:items-start gap-4">
                <div className="min-w-0">
                    <h1 className="text-2xl sm:text-4xl font-heading font-bold mb-2 text-amber-50">{song.title}</h1>
                    <h2 className="text-lg sm:text-xl text-gray-400">{song.artist} — Key: {song.key}</h2>
                    {(song.timeSignature || song.tempo) && (
                        <div className="flex gap-4 mt-1.5 text-xs text-gray-400 font-mono flex-wrap">
                            {song.timeSignature && <span>Time: {song.timeSignature}</span>}
                            {song.tempo && <span>Tempo: {song.tempo}</span>}
                        </div>
                    )}
                    <div className="mt-2 flex gap-2 flex-wrap">
                        {song.tags?.map(tag => (
                            <span key={tag} className="text-xs bg-amber-900/30 border border-amber-800/30 px-2 py-1 rounded-full text-amber-200/80">{tag}</span>
                        ))}
                        {transpose !== 0 && (
                            <span className="text-xs bg-amber-900/40 border border-amber-500/30 px-2 py-1 rounded-full text-amber-200">
                                Transposed {transpose > 0 ? '+' : ''}{transpose}
                            </span>
                        )}
                    </div>
                </div>

                {(isEditor || isAdmin) && (
                    <div className="flex gap-2 shrink-0 flex-wrap sm:flex-nowrap">
                        {isAdmin && (
                            <Link
                                to={`/manage?tab=ai&songId=${id}`}
                                className="px-3 sm:px-4 py-2 bg-emerald-900/30 border border-emerald-500/30 rounded-lg hover:bg-emerald-900/50 text-emerald-200 text-xs sm:text-sm transition-colors"
                                title="Open AI Assistant for this song"
                            >
                                AI Suggest
                            </Link>
                        )}
                        {isEditor && (
                            <>
                                <button
                                    onClick={() => setShowAddModal(true)}
                                    className="btn-secondary text-xs sm:text-sm"
                                >
                                    + Set List
                                </button>
                                <Link to={`/edit/${id}`} className="px-3 sm:px-4 py-2 bg-white/5 border border-amber-900/20 rounded-lg hover:bg-white/10 text-sm transition-colors">Edit</Link>
                                <button onClick={handleDelete} className="px-3 sm:px-4 py-2 bg-red-900/30 hover:bg-red-900/50 rounded-lg text-red-300 text-sm transition-colors">Delete</button>
                            </>
                        )}
                    </div>
                )}
            </div>

            {/* Arranger Configs Panel */}
            <div className="glass-panel mb-6 !p-3 sm:!p-4 space-y-3">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                    <div className="flex items-center gap-2 flex-wrap">
                        <span className="text-gray-400 uppercase text-xs font-bold tracking-wider">Arranger</span>
                        <select
                            value={selectedKeyboard}
                            onChange={(e) => handleKeyboardSelect(e.target.value)}
                            className="input-field text-xs sm:text-sm !py-1.5 !px-2.5 w-auto min-w-[180px]"
                            aria-label="Select arranger keyboard"
                        >
                            {keyboards.map(({ keyboard }) => (
                                <option key={keyboard.id} value={keyboard.id}>
                                    {keyboard.manufacturer ? `${keyboard.manufacturer} ` : ''}{keyboard.model}
                                </option>
                            ))}
                            <option value="none">No Keyboard (Hide)</option>
                        </select>
                    </div>

                    {isEditor && keyboards.length > 0 && (
                        <button
                            type="button"
                            onClick={() => setConfigModalState({ existingDto: null })}
                            className="btn-secondary text-xs !py-1.5 !px-3 self-start sm:self-auto"
                        >
                            + Add Config
                        </button>
                    )}
                </div>

                {selectedKeyboard !== 'none' && (
                    visibleConfigs.length === 0 ? (
                        <p className="text-xs text-gray-500 italic">
                            {keyboards.length === 0
                                ? 'No arranger keyboards in catalog yet.'
                                : 'No arranger config assigned for this keyboard yet.'}
                        </p>
                    ) : (
                        <div className="space-y-2">
                            {visibleConfigs.map(dto => (
                                <div key={dto.config.id} className="flex flex-col sm:flex-row sm:items-start justify-between gap-2">
                                    <div className="flex-1 min-w-0">
                                        <ArrangerConfigSummary dto={dto} />
                                    </div>
                                    {isEditor && (
                                        <div className="flex gap-1.5 shrink-0">
                                            <button
                                                type="button"
                                                onClick={() => setConfigModalState({ existingDto: dto })}
                                                className="btn-secondary text-xs !py-1 !px-2.5"
                                            >
                                                Edit
                                            </button>
                                            <button
                                                type="button"
                                                onClick={() => handleDeleteConfig(dto)}
                                                className="px-2.5 py-1 rounded bg-red-900/30 hover:bg-red-900/50 text-red-300 text-xs"
                                            >
                                                Delete
                                            </button>
                                        </div>
                                    )}
                                </div>
                            ))}
                        </div>
                    )
                )}
            </div>

            {/* Transposition & zoom controls */}
            <div className="glass-panel mb-6 flex flex-wrap gap-4 sm:gap-6 items-center justify-center !p-3 sm:!p-4">
                <div className="flex gap-3 items-center">
                    <span className="text-gray-400 uppercase text-xs font-bold tracking-wider">Transpose</span>
                    <button onClick={() => handleTranspose(-1)} className="px-3 py-1 bg-white/5 border border-amber-900/20 rounded hover:bg-white/10 transition-colors">-</button>
                    <span className="w-8 text-center font-mono text-amber-400">{transpose}</span>
                    <button onClick={() => handleTranspose(1)} className="px-3 py-1 bg-white/5 border border-amber-900/20 rounded hover:bg-white/10 transition-colors">+</button>
                </div>
                <div className="flex gap-2 items-center">
                    <span className="text-gray-400 uppercase text-xs font-bold tracking-wider">Size</span>
                    <ZoomControls zoom={zoom} onChange={setZoom} />
                </div>
            </div>

            {/* Lyrics with staff-line background */}
            <div className="glass-panel font-mono text-base sm:text-lg whitespace-pre-wrap p-4 sm:p-8 bg-navy-950/60 staff-lines">
                <div style={{ fontSize: `${zoom}%` }}>
                    <LyricsDisplay lyrics={song.lyrics} lyricsOnly={false} />
                </div>
            </div>

            {showAddModal && <AddToSetListModal songId={song.id} onClose={() => setShowAddModal(false)} />}

            {configModalState && (
                <SongArrangerConfigModal
                    song={song}
                    keyboards={keyboards}
                    initialKeyboardId={selectedKeyboard}
                    existingConfigDto={configModalState.existingDto}
                    onClose={() => setConfigModalState(null)}
                    onSaved={() => {
                        setConfigModalState(null)
                        loadSongAndConfigs(transpose)
                    }}
                />
            )}
        </div>
    )
}

export default SongViewer
