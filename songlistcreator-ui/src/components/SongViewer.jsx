import { useState, useEffect, useCallback, useRef } from 'react'
import { useParams, Link, useNavigate } from 'react-router-dom'
import apiClient from '../api/client'
import { useAuth } from '../context/useAuth'
import AddToSetListModal from './AddToSetListModal'
import ArrangerConfigSummary from './ArrangerConfigSummary'
import SongArrangerConfigModal from './SongArrangerConfigModal'
import LyricsDisplay from './LyricsDisplay'
import ZoomControls from './ZoomControls'
import ConfirmDialog from './ConfirmDialog'

const SELECTED_KEYBOARD_STORAGE_KEY = 'slc_selected_keyboard'

function SongViewer() {
    const { id } = useParams()
    const navigate = useNavigate()
    const { isEditor, isAdmin } = useAuth()
    const [song, setSong] = useState(null)
    const [transpose, setTranspose] = useState(0)
    const [zoom, setZoom] = useState(100)
    const [lyricsOnly, setLyricsOnly] = useState(false)
    const [showAddModal, setShowAddModal] = useState(false)
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)
    const [actionError, setActionError] = useState(null)
    const [confirmState, setConfirmState] = useState(null)
    const transposeAbortRef = useRef(null)
    const transposeSeqRef = useRef(0)

    const resolveSelectedKeyboard = (kbList, current) => {
        if (current === 'none') return 'none'
        if (current && kbList.some(k => String(k.keyboard.id) === String(current))) {
            return String(current)
        }
        return kbList.length > 0 ? String(kbList[0].keyboard.id) : ''
    }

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
        setLoading(true)
        setError(null)
        try {
            const [songRes, kbRes, cfgRes] = await Promise.all([
                apiClient.get(`/api/songs/${id}/transpose?semitones=${semitones}`),
                apiClient.get('/api/keyboards'),
                apiClient.get(`/api/songs/${id}/arranger-configs`)
            ])
            setSong(songRes.data)
            setKeyboards(kbRes.data)
            setConfigs(cfgRes.data)
            setSelectedKeyboard(prev => resolveSelectedKeyboard(kbRes.data, prev))
        } catch (err) {
            console.error(err)
            setError(err.response?.status === 404 ? 'Song not found.' : 'Failed to load song. Please try again.')
        } finally {
            setLoading(false)
        }
    }, [id])

    useEffect(() => {
        let cancelled = false
        Promise.all([
            apiClient.get(`/api/songs/${id}/transpose?semitones=0`),
            apiClient.get('/api/keyboards'),
            apiClient.get(`/api/songs/${id}/arranger-configs`)
        ])
            .then(([songRes, kbRes, cfgRes]) => {
                if (cancelled) return
                setError(null)
                setSong(songRes.data)
                setKeyboards(kbRes.data)
                setConfigs(cfgRes.data)
                setSelectedKeyboard(prev => resolveSelectedKeyboard(kbRes.data, prev))
            })
            .catch(err => {
                console.error(err)
                if (!cancelled) {
                    setError(err.response?.status === 404 ? 'Song not found.' : 'Failed to load song. Please try again.')
                }
            })
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => {
            cancelled = true
            transposeAbortRef.current?.abort()
        }
    }, [id])

    useEffect(() => {
        if (!selectedKeyboard) return
        try {
            localStorage.setItem(SELECTED_KEYBOARD_STORAGE_KEY, selectedKeyboard)
        } catch {
            // ignore storage quota errors
        }
    }, [selectedKeyboard])

    const handleTranspose = async (delta) => {
        const previousSteps = transpose
        const newSteps = previousSteps + delta
        setActionError(null)
        setTranspose(newSteps)

        transposeAbortRef.current?.abort()
        const controller = new AbortController()
        transposeAbortRef.current = controller
        const seq = ++transposeSeqRef.current

        try {
            const res = await apiClient.get(`/api/songs/${id}/transpose?semitones=${newSteps}`, {
                signal: controller.signal
            })
            if (seq === transposeSeqRef.current) {
                setSong(res.data)
            }
        } catch (err) {
            if (err.code === 'ERR_CANCELED' || err.name === 'CanceledError') return
            console.error(err)
            if (seq === transposeSeqRef.current) {
                setTranspose(previousSteps)
                setActionError('Failed to transpose song. Please try again.')
            }
        }
    }

    const handleKeyboardSelect = (value) => {
        setSelectedKeyboard(value)
    }

    const refreshConfigs = async () => {
        try {
            const res = await apiClient.get(`/api/songs/${id}/arranger-configs`)
            setConfigs(res.data)
        } catch (err) {
            console.error('Failed to refresh arranger configs:', err)
            setActionError('Failed to refresh arranger configurations.')
        }
    }

    const handleDeleteConfig = (dto) => {
        const label = dto.config?.label || dto.style?.name || 'this configuration'
        setConfirmState({
            title: 'Remove Arranger Config',
            message: `Remove arranger config "${label}" from this song?`,
            confirmLabel: 'Remove',
            destructive: true,
            onConfirm: async () => {
                setConfirmState(null)
                setActionError(null)
                try {
                    await apiClient.delete(`/api/songs/${id}/arranger-configs/${dto.config.id}`)
                    await refreshConfigs()
                } catch (err) {
                    console.error('Failed to delete arranger config:', err)
                    setActionError('Failed to remove arranger configuration. Please try again.')
                }
            }
        })
    }

    const handleDelete = () => {
        setConfirmState({
            title: 'Delete Song',
            message: `Are you sure you want to delete "${song?.title || 'this song'}"?`,
            confirmLabel: 'Delete',
            destructive: true,
            onConfirm: async () => {
                setConfirmState(null)
                setActionError(null)
                try {
                    await apiClient.delete(`/api/songs/${id}`)
                    navigate('/')
                } catch (err) {
                    console.error('[SongViewer] Error deleting song:', err)
                    setActionError('Failed to delete song. Please try again.')
                }
            }
        })
    }

    if (loading) return <div className="text-center py-10 text-amber-200/60">Loading...</div>
    if (error || !song) {
        return (
            <div className="max-w-xl mx-auto glass-panel text-center py-10 space-y-4 border-red-500/30">
                <p className="text-red-300 text-sm sm:text-base">{error || 'Song not found.'}</p>
                <div className="flex items-center justify-center gap-3">
                    <button type="button" onClick={() => loadSongAndConfigs(transpose)} className="btn-secondary text-sm">
                        Retry
                    </button>
                    <Link to="/" className="btn-primary text-sm">Back to Songs</Link>
                </div>
            </div>
        )
    }

    const visibleConfigs = selectedKeyboard === 'none'
        ? []
        : selectedKeyboard
            ? configs.filter(c => String(c.config?.keyboardId) === String(selectedKeyboard))
            : configs

    return (
        <div className="max-w-4xl mx-auto text-left relative px-1 sm:px-0">
            {actionError && (
                <div className="mb-4 flex items-center justify-between gap-3 rounded-lg border border-red-500/40 bg-red-950/50 px-4 py-2.5 text-sm text-red-200" role="alert">
                    <span>{actionError}</span>
                    <button
                        type="button"
                        onClick={() => setActionError(null)}
                        className="text-red-300 hover:text-red-100 text-xs"
                        aria-label="Dismiss error"
                    >
                        Dismiss
                    </button>
                </div>
            )}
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
            <div className="glass-panel mb-6 flex flex-wrap gap-4 sm:gap-6 items-center justify-center !p-3 sm:!p-4 sm:sticky sm:top-4 z-10 !bg-navy-900/80 backdrop-blur-md">
                {!lyricsOnly && (
                    <div className="flex gap-3 items-center">
                        <span className="text-gray-400 uppercase text-xs font-bold tracking-wider">Transpose</span>
                        <button
                            type="button"
                            onClick={() => handleTranspose(-1)}
                            aria-label="Transpose down one semitone"
                            title="Transpose down one semitone"
                            className="px-3 py-1 bg-white/5 border border-amber-900/20 rounded hover:bg-white/10 transition-colors"
                        >
                            -
                        </button>
                        <span className="w-8 text-center font-mono text-amber-400">{transpose}</span>
                        <button
                            type="button"
                            onClick={() => handleTranspose(1)}
                            aria-label="Transpose up one semitone"
                            title="Transpose up one semitone"
                            className="px-3 py-1 bg-white/5 border border-amber-900/20 rounded hover:bg-white/10 transition-colors"
                        >
                            +
                        </button>
                    </div>
                )}
                <div className="flex gap-2 items-center">
                    <span className="text-gray-400 uppercase text-xs font-bold tracking-wider">Size</span>
                    <ZoomControls zoom={zoom} onChange={setZoom} />
                </div>
                <button
                    type="button"
                    onClick={() => setLyricsOnly(prev => !prev)}
                    aria-pressed={lyricsOnly}
                    className={`px-3 py-1.5 rounded-lg text-xs sm:text-sm font-medium border transition-colors ${lyricsOnly
                        ? 'bg-amber-500/25 text-amber-200 border-amber-400/50'
                        : 'bg-white/5 text-gray-300 border-amber-900/30 hover:bg-white/10'
                    }`}
                    title="Hide chords for singers"
                >
                    Lyrics Only
                </button>
            </div>

            {/* Lyrics with staff-line background */}
            <div className="glass-panel font-mono text-base sm:text-lg whitespace-pre-wrap p-4 sm:p-8 bg-navy-950/60 staff-lines">
                <div style={{ fontSize: `${zoom}%` }}>
                    <LyricsDisplay lyrics={song.lyrics} lyricsOnly={lyricsOnly} />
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
                        refreshConfigs()
                    }}
                />
            )}

            {confirmState && (
                <ConfirmDialog
                    title={confirmState.title}
                    message={confirmState.message}
                    confirmLabel={confirmState.confirmLabel}
                    destructive={confirmState.destructive}
                    onConfirm={confirmState.onConfirm}
                    onCancel={() => setConfirmState(null)}
                />
            )}
        </div>
    )
}

export default SongViewer
