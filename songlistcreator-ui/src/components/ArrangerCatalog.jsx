import { useState, useEffect, useCallback } from 'react'
import apiClient from '../api/client'
import { useAuth } from '../context/useAuth'
import { isSafeHttpUrl } from '../utils/url'
import StyleFinder from './StyleFinder'
import VoiceFinder from './VoiceFinder'

function ArrangerCatalog() {
    const { isEditor } = useAuth()
    const [keyboards, setKeyboards] = useState([])
    const [selectedKeyboardId, setSelectedKeyboardId] = useState('')
    const [styles, setStyles] = useState([])
    const [voices, setVoices] = useState([])
    const [activeTab, setActiveTab] = useState('styles')
    const [loadingKeyboards, setLoadingKeyboards] = useState(true)
    const [keyboardsError, setKeyboardsError] = useState(null)
    const [loadingCatalog, setLoadingCatalog] = useState(false)
    const [catalogError, setCatalogError] = useState(null)

    const fetchKeyboards = useCallback(async () => {
        setLoadingKeyboards(true)
        setKeyboardsError(null)
        try {
            const res = await apiClient.get('/api/keyboards')
            setKeyboards(res.data)
            if (res.data.length > 0) {
                setSelectedKeyboardId(prev => prev || String(res.data[0].keyboard.id))
            }
        } catch (err) {
            console.error('Failed to fetch keyboards:', err)
            setKeyboardsError('Failed to load arranger keyboards. Please try again.')
        } finally {
            setLoadingKeyboards(false)
        }
    }, [])

    const fetchCatalog = useCallback(async (keyboardId) => {
        if (!keyboardId) return
        setLoadingCatalog(true)
        setCatalogError(null)
        try {
            const [stylesRes, voicesRes] = await Promise.all([
                apiClient.get(`/api/keyboards/${keyboardId}/styles`),
                apiClient.get(`/api/keyboards/${keyboardId}/voices`)
            ])
            setStyles(stylesRes.data)
            setVoices(voicesRes.data)
        } catch (err) {
            console.error('Failed to fetch keyboard catalog:', err)
            setCatalogError('Failed to load styles and voices for this keyboard. Please try again.')
        } finally {
            setLoadingCatalog(false)
        }
    }, [])

    useEffect(() => {
        let cancelled = false
        apiClient.get('/api/keyboards')
            .then(res => {
                if (cancelled) return
                setKeyboardsError(null)
                setKeyboards(res.data)
                if (res.data.length > 0) {
                    setSelectedKeyboardId(String(res.data[0].keyboard.id))
                    setLoadingCatalog(true)
                    setCatalogError(null)
                }
            })
            .catch(err => {
                console.error('Failed to fetch keyboards:', err)
                if (!cancelled) setKeyboardsError('Failed to load arranger keyboards. Please try again.')
            })
            .finally(() => {
                if (!cancelled) setLoadingKeyboards(false)
            })
        return () => { cancelled = true }
    }, [])

    useEffect(() => {
        if (!selectedKeyboardId) return
        let cancelled = false
        Promise.all([
            apiClient.get(`/api/keyboards/${selectedKeyboardId}/styles`),
            apiClient.get(`/api/keyboards/${selectedKeyboardId}/voices`)
        ])
            .then(([stylesRes, voicesRes]) => {
                if (cancelled) return
                setCatalogError(null)
                setStyles(stylesRes.data)
                setVoices(voicesRes.data)
            })
            .catch(err => {
                console.error('Failed to fetch keyboard catalog:', err)
                if (!cancelled) setCatalogError('Failed to load styles and voices for this keyboard. Please try again.')
            })
            .finally(() => {
                if (!cancelled) setLoadingCatalog(false)
            })
        return () => { cancelled = true }
    }, [selectedKeyboardId])

    const handleToggleStyleFavorite = async (style) => {
        const nextFav = !style.favorite
        setStyles(prev => prev.map(s => s.id === style.id ? { ...s, favorite: nextFav } : s))
        try {
            await apiClient.put(`/api/keyboards/${selectedKeyboardId}/styles/${style.id}/favorite`, { favorite: nextFav })
        } catch (err) {
            console.error('Failed to toggle style favorite:', err)
            setStyles(prev => prev.map(s => s.id === style.id ? { ...s, favorite: !nextFav } : s))
        }
    }

    const handleToggleVoiceFavorite = async (voice) => {
        const nextFav = !voice.favorite
        setVoices(prev => prev.map(v => v.id === voice.id ? { ...v, favorite: nextFav } : v))
        try {
            await apiClient.put(`/api/keyboards/${selectedKeyboardId}/voices/${voice.id}/favorite`, { favorite: nextFav })
        } catch (err) {
            console.error('Failed to toggle voice favorite:', err)
            setVoices(prev => prev.map(v => v.id === voice.id ? { ...v, favorite: !nextFav } : v))
        }
    }

    const selectedSummary = keyboards.find(k => String(k.keyboard.id) === String(selectedKeyboardId))
    const selectedKeyboard = selectedSummary?.keyboard

    if (loadingKeyboards) {
        return <div className="text-center py-10 text-amber-200/60">Loading arranger keyboards...</div>
    }

    return (
        <div className="max-w-5xl mx-auto px-1 sm:px-0 text-left space-y-6 pb-12">
            <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
                <div>
                    <h2 className="text-2xl sm:text-3xl font-heading font-bold text-amber-50">Arranger Catalog</h2>
                    <p className="text-sm text-gray-400 mt-1">Search styles, voices, and One Touch Settings across arranger keyboards.</p>
                </div>

                {keyboards.length > 0 && (
                    <div className="w-full sm:w-72">
                        <label className="block text-xs text-amber-200/70 mb-1">Keyboard</label>
                        <select
                            value={selectedKeyboardId}
                            onChange={(e) => {
                                setLoadingCatalog(true)
                                setCatalogError(null)
                                setSelectedKeyboardId(e.target.value)
                            }}
                            className="input-field text-sm"
                        >
                            {keyboards.map(({ keyboard, styleCount, voiceCount }) => (
                                <option key={keyboard.id} value={keyboard.id}>
                                    {keyboard.manufacturer ? `${keyboard.manufacturer} ` : ''}{keyboard.model} ({styleCount} styles, {voiceCount} voices)
                                </option>
                            ))}
                        </select>
                    </div>
                )}
            </div>

            {keyboardsError ? (
                <div className="glass-panel text-center py-10 space-y-3 border-red-500/30">
                    <p className="text-red-300 text-sm">{keyboardsError}</p>
                    <button type="button" onClick={fetchKeyboards} className="btn-secondary text-sm">
                        Retry
                    </button>
                </div>
            ) : keyboards.length === 0 ? (
                <div className="glass-panel text-center py-12 text-gray-400">
                    <p className="text-lg mb-2">No arranger keyboards in catalog yet.</p>
                    <p className="text-xs text-gray-500">Ask an admin to import or add keyboards via the management screen.</p>
                </div>
            ) : (
                <>
                    {selectedKeyboard && (
                        <div className="glass-panel p-4! flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                            <div>
                                <div className="flex items-center gap-2 flex-wrap">
                                    <h3 className="font-heading font-bold text-lg text-amber-200">
                                        {selectedKeyboard.manufacturer ? `${selectedKeyboard.manufacturer} ` : ''}{selectedKeyboard.model}
                                    </h3>
                                    {selectedKeyboard.series && (
                                        <span className="text-xs px-2 py-0.5 rounded bg-white/5 border border-amber-900/30 text-gray-300">
                                            {selectedKeyboard.series} Series
                                        </span>
                                    )}
                                </div>
                                {selectedKeyboard.notes && (
                                    <p className="text-xs text-gray-400 mt-1">{selectedKeyboard.notes}</p>
                                )}
                                {(selectedKeyboard.otsCount != null
                                    || (selectedKeyboard.styleSections && selectedKeyboard.styleSections.length > 0)
                                    || (selectedKeyboard.voiceParts && selectedKeyboard.voiceParts.length > 0)) && (
                                    <div className="flex flex-wrap gap-1.5 mt-2 text-[11px]">
                                        {selectedKeyboard.otsCount != null && (
                                            <span className="px-2 py-0.5 rounded bg-navy-950/70 border border-amber-900/30 text-amber-200 font-mono">
                                                OTS: {selectedKeyboard.otsCount === 0 ? 'None' : selectedKeyboard.otsCount}
                                            </span>
                                        )}
                                        {selectedKeyboard.styleSections && selectedKeyboard.styleSections.length > 0 && (
                                            <span className="px-2 py-0.5 rounded bg-white/5 border border-amber-900/25 text-gray-300">
                                                Sections: {selectedKeyboard.styleSections.join(', ')}
                                            </span>
                                        )}
                                        {selectedKeyboard.voiceParts && selectedKeyboard.voiceParts.length > 0 && (
                                            <span className="px-2 py-0.5 rounded bg-white/5 border border-amber-900/25 text-gray-300">
                                                Parts: {selectedKeyboard.voiceParts.join(', ')}
                                            </span>
                                        )}
                                    </div>
                                )}
                            </div>
                            {isSafeHttpUrl(selectedKeyboard.referenceUrl) && (
                                <a
                                    href={selectedKeyboard.referenceUrl}
                                    target="_blank"
                                    rel="noopener noreferrer"
                                    className="btn-secondary text-xs shrink-0 self-start sm:self-center"
                                >
                                    Reference Data List ↗
                                </a>
                            )}
                        </div>
                    )}

                    {/* Tabs */}
                    <div className="flex gap-2 border-b border-amber-900/30 pb-2">
                        <button
                            type="button"
                            onClick={() => setActiveTab('styles')}
                            className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                                activeTab === 'styles'
                                    ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                                    : 'text-gray-400 hover:text-amber-200'
                            }`}
                        >
                            Styles ({styles.length})
                        </button>
                        <button
                            type="button"
                            onClick={() => setActiveTab('voices')}
                            className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                                activeTab === 'voices'
                                    ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                                    : 'text-gray-400 hover:text-amber-200'
                            }`}
                        >
                            Voices ({voices.length})
                        </button>
                    </div>

                    {catalogError ? (
                        <div className="glass-panel text-center py-10 space-y-3 border-red-500/30">
                            <p className="text-red-300 text-sm">{catalogError}</p>
                            <button type="button" onClick={() => fetchCatalog(selectedKeyboardId)} className="btn-secondary text-sm">
                                Retry
                            </button>
                        </div>
                    ) : activeTab === 'styles' ? (
                        <StyleFinder
                            styles={styles}
                            loading={loadingCatalog}
                            onToggleFavorite={isEditor ? handleToggleStyleFavorite : undefined}
                        />
                    ) : (
                        <VoiceFinder
                            voices={voices}
                            loading={loadingCatalog}
                            onToggleFavorite={isEditor ? handleToggleVoiceFavorite : undefined}
                        />
                    )}
                </>
            )}
        </div>
    )
}

export default ArrangerCatalog
