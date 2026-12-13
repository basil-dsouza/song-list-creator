import { useState, useEffect, useCallback } from 'react'
import axios from 'axios'

const EMPTY_KEYBOARD = {
    manufacturer: '',
    model: '',
    series: '',
    referenceUrl: '',
    notes: ''
}

const EMPTY_STYLE = {
    slotNumber: '',
    bankCategory: '',
    bankPage: '',
    name: '',
    styleClass: '',
    genre: '',
    subGenre: '',
    timeSig: '',
    feel: '',
    defaultBpm: '',
    bpmMin: '',
    bpmMax: '',
    energyTags: '',
    notes: '',
    otsEntries: []
}

const EMPTY_VOICE = {
    slotNumber: '',
    bankCategory: '',
    bankPage: '',
    name: '',
    voiceType: '',
    tags: '',
    notes: ''
}

function ArrangerManager() {
    const [keyboards, setKeyboards] = useState([])
    const [selectedKeyboardId, setSelectedKeyboardId] = useState('')
    const [styles, setStyles] = useState([])
    const [voices, setVoices] = useState([])
    const [loading, setLoading] = useState(true)
    const [activeTab, setActiveTab] = useState('styles')
    const [searchText, setSearchText] = useState('')

    // Keyboard Modal
    const [keyboardModal, setKeyboardModal] = useState(null) // { mode: 'create'|'edit', data }
    const [keyboardForm, setKeyboardForm] = useState(EMPTY_KEYBOARD)

    // Style Modal
    const [styleModal, setStyleModal] = useState(null)
    const [styleForm, setStyleForm] = useState(EMPTY_STYLE)

    // Voice Modal
    const [voiceModal, setVoiceModal] = useState(null)
    const [voiceForm, setVoiceForm] = useState(EMPTY_VOICE)

    // Bulk JSON Import
    const [showImport, setShowImport] = useState(false)
    const [importJsonText, setImportJsonText] = useState('')
    const [importPreview, setImportPreview] = useState(null)
    const [importError, setImportError] = useState(null)
    const [importMessage, setImportMessage] = useState(null)
    const [importing, setImporting] = useState(false)

    const fetchKeyboards = useCallback(async (preferredId) => {
        try {
            const res = await axios.get('/api/keyboards')
            setKeyboards(res.data)
            setSelectedKeyboardId(prev => {
                const targetId = preferredId !== undefined ? preferredId : prev
                if (targetId && res.data.some(k => String(k.keyboard.id) === String(targetId))) {
                    return String(targetId)
                }
                if (res.data.length > 0) {
                    return String(res.data[0].keyboard.id)
                }
                setStyles([])
                setVoices([])
                return ''
            })
        } catch (err) {
            console.error('Failed to load keyboards:', err)
        } finally {
            setLoading(false)
        }
    }, [])

    const fetchCatalog = useCallback(async (keyboardId) => {
        try {
            const [stylesRes, voicesRes] = await Promise.all([
                axios.get(`/api/keyboards/${keyboardId}/styles`),
                axios.get(`/api/keyboards/${keyboardId}/voices`)
            ])
            setStyles(stylesRes.data)
            setVoices(voicesRes.data)
        } catch (err) {
            console.error('Failed to load styles/voices:', err)
        }
    }, [])

    useEffect(() => {
        let cancelled = false
        axios.get('/api/keyboards')
            .then(res => {
                if (cancelled) return
                setKeyboards(res.data)
                if (res.data.length > 0) {
                    setSelectedKeyboardId(String(res.data[0].keyboard.id))
                }
            })
            .catch(err => console.error('Failed to load keyboards:', err))
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => { cancelled = true }
    }, [])

    useEffect(() => {
        if (!selectedKeyboardId) return
        let cancelled = false
        Promise.all([
            axios.get(`/api/keyboards/${selectedKeyboardId}/styles`),
            axios.get(`/api/keyboards/${selectedKeyboardId}/voices`)
        ])
            .then(([stylesRes, voicesRes]) => {
                if (cancelled) return
                setStyles(stylesRes.data)
                setVoices(voicesRes.data)
            })
            .catch(err => console.error('Failed to load styles/voices:', err))
        return () => { cancelled = true }
    }, [selectedKeyboardId])

    const selectedSummary = keyboards.find(k => String(k.keyboard.id) === String(selectedKeyboardId))
    const selectedKeyboard = selectedSummary?.keyboard

    // ── Keyboard CRUD ──
    const openCreateKeyboard = () => {
        setKeyboardForm(EMPTY_KEYBOARD)
        setKeyboardModal({ mode: 'create' })
    }

    const openEditKeyboard = () => {
        if (!selectedKeyboard) return
        setKeyboardForm({
            manufacturer: selectedKeyboard.manufacturer || '',
            model: selectedKeyboard.model || '',
            series: selectedKeyboard.series || '',
            referenceUrl: selectedKeyboard.referenceUrl || '',
            notes: selectedKeyboard.notes || ''
        })
        setKeyboardModal({ mode: 'edit', id: selectedKeyboard.id })
    }

    const handleSaveKeyboard = async (e) => {
        e.preventDefault()
        const payload = {
            manufacturer: keyboardForm.manufacturer.trim() || null,
            model: keyboardForm.model.trim(),
            series: keyboardForm.series.trim() || null,
            referenceUrl: keyboardForm.referenceUrl.trim() || null,
            notes: keyboardForm.notes.trim() || null
        }
        try {
            let savedId = keyboardModal.id
            if (keyboardModal.mode === 'create') {
                const res = await axios.post('/api/admin/keyboards', payload)
                savedId = res.data.id
            } else {
                await axios.put(`/api/admin/keyboards/${keyboardModal.id}`, payload)
            }
            setKeyboardModal(null)
            await fetchKeyboards(savedId)
        } catch (err) {
            alert(err.response?.data?.error || 'Failed to save keyboard.')
        }
    }

    const handleDeleteKeyboard = async () => {
        if (!selectedKeyboard) return
        let songConfigCount = selectedSummary?.songConfigCount ?? 0
        try {
            const usageRes = await axios.get(`/api/admin/keyboards/${selectedKeyboard.id}/usage`)
            songConfigCount = usageRes.data.songConfigCount ?? songConfigCount
        } catch {
            // fallback to summary count
        }

        const cascadeNote = songConfigCount > 0
            ? `\n\nWARNING: ${songConfigCount} song arranger config(s) referencing this keyboard will also be cascade-deleted (the songs themselves will NOT be deleted).`
            : ''
        const msg = `Delete "${selectedKeyboard.model}" and all ${styles.length} styles and ${voices.length} voices on it?${cascadeNote}`
        if (!window.confirm(msg)) return
        try {
            await axios.delete(`/api/admin/keyboards/${selectedKeyboard.id}`)
            await fetchKeyboards('')
        } catch (err) {
            console.error('Failed to delete keyboard:', err)
            alert('Failed to delete keyboard.')
        }
    }

    const handleExportJson = () => {
        if (!selectedKeyboard) return
        const base = axios.defaults.baseURL || ''
        window.location.href = `${base}/api/admin/keyboards/${selectedKeyboard.id}/export`
    }

    // ── Bulk Import ──
    const handleFileSelected = (e) => {
        const file = e.target.files?.[0]
        if (!file) return
        const reader = new FileReader()
        reader.onload = (ev) => {
            setImportJsonText(String(ev.target?.result || ''))
            setImportPreview(null)
            setImportError(null)
            setImportMessage(null)
        }
        reader.readAsText(file)
    }

    const parseImportPayload = () => {
        try {
            const parsed = JSON.parse(importJsonText)
            setImportError(null)
            return parsed
        } catch (err) {
            setImportError(`Invalid JSON syntax: ${err.message}`)
            return null
        }
    }

    const handlePreviewImport = async () => {
        const payload = parseImportPayload()
        if (!payload) return
        setImporting(true)
        setImportMessage(null)
        try {
            const res = await axios.post('/api/admin/keyboards/import/preview', payload)
            setImportPreview(res.data)
        } catch (err) {
            console.error('Import preview failed:', err)
            setImportError(err.response?.data?.error || 'Failed to preview import.')
        } finally {
            setImporting(false)
        }
    }

    const handleCommitImport = async () => {
        const payload = parseImportPayload()
        if (!payload) return
        setImporting(true)
        setImportMessage(null)
        try {
            const res = await axios.post('/api/admin/keyboards/import', payload)
            const result = res.data
            setImportPreview(result)
            setImportMessage(
                `Imported "${result.keyboardModel}" (${result.keyboardAction}): ` +
                `+${result.voicesToCreate} / ~${result.voicesToUpdate} voices, ` +
                `+${result.stylesToCreate} / ~${result.stylesToUpdate} styles.`
            )
            await fetchKeyboards(result.keyboardId)
            if (result.keyboardId) {
                await fetchCatalog(result.keyboardId)
            }
        } catch (err) {
            if (err.response?.data?.errors) {
                setImportPreview(err.response.data)
            } else {
                setImportError('Import failed. Check console for details.')
            }
        } finally {
            setImporting(false)
        }
    }

    // ── Manual Style CRUD ──
    const openCreateStyle = () => {
        setStyleForm(EMPTY_STYLE)
        setStyleModal({ mode: 'create' })
    }

    const openEditStyle = (style) => {
        setStyleForm({
            slotNumber: style.slotNumber ?? '',
            bankCategory: style.bankCategory || '',
            bankPage: style.bankPage ?? '',
            name: style.name || '',
            styleClass: style.styleClass || '',
            genre: style.genre || '',
            subGenre: style.subGenre || '',
            timeSig: style.timeSig || '',
            feel: style.feel || '',
            defaultBpm: style.defaultBpm ?? '',
            bpmMin: style.bpmMin ?? '',
            bpmMax: style.bpmMax ?? '',
            energyTags: (style.energyTags || []).join(', '),
            notes: style.notes || '',
            favorite: Boolean(style.favorite),
            otsEntries: (style.otsEntries || []).map(o => ({
                slot: o.slot ?? 1,
                part: o.part || '',
                voiceId: o.voiceId || null,
                voiceName: o.voiceName || ''
            }))
        })
        setStyleModal({ mode: 'edit', id: style.id })
    }

    const toNullableInt = (val) => {
        if (val === '' || val === null || val === undefined) return null
        const n = parseInt(val, 10)
        return Number.isNaN(n) ? null : n
    }

    const handleSaveStyle = async (e) => {
        e.preventDefault()
        const payload = {
            slotNumber: toNullableInt(styleForm.slotNumber),
            bankCategory: styleForm.bankCategory.trim(),
            bankPage: toNullableInt(styleForm.bankPage),
            name: styleForm.name.trim(),
            styleClass: styleForm.styleClass.trim() || null,
            genre: styleForm.genre.trim(),
            subGenre: styleForm.subGenre.trim() || null,
            timeSig: styleForm.timeSig.trim() || null,
            feel: styleForm.feel.trim() || null,
            defaultBpm: toNullableInt(styleForm.defaultBpm),
            bpmMin: toNullableInt(styleForm.bpmMin),
            bpmMax: toNullableInt(styleForm.bpmMax),
            energyTags: styleForm.energyTags.split(',').map(t => t.trim()).filter(Boolean),
            notes: styleForm.notes.trim() || null,
            favorite: Boolean(styleForm.favorite),
            otsEntries: styleForm.otsEntries
                .filter(o => o.voiceName && o.voiceName.trim())
                .map(o => ({
                    slot: parseInt(o.slot, 10) || 1,
                    part: o.part?.trim() || null,
                    voiceId: o.voiceId || null,
                    voiceName: o.voiceName.trim()
                }))
        }

        try {
            if (styleModal.mode === 'create') {
                await axios.post(`/api/admin/keyboards/${selectedKeyboardId}/styles`, payload)
            } else {
                await axios.put(`/api/admin/keyboards/${selectedKeyboardId}/styles/${styleModal.id}`, payload)
            }
            setStyleModal(null)
            await fetchCatalog(selectedKeyboardId)
            await fetchKeyboards(selectedKeyboardId)
        } catch (err) {
            alert(err.response?.data?.error || 'Failed to save style.')
        }
    }

    const handleDeleteStyle = async (style) => {
        if (!window.confirm(`Delete style "${style.name}"?`)) return
        try {
            await axios.delete(`/api/admin/keyboards/${selectedKeyboardId}/styles/${style.id}`)
            await fetchCatalog(selectedKeyboardId)
            await fetchKeyboards(selectedKeyboardId)
        } catch (err) {
            console.error('Failed to delete style:', err)
        }
    }

    // ── Manual Voice CRUD ──
    const openCreateVoice = () => {
        setVoiceForm(EMPTY_VOICE)
        setVoiceModal({ mode: 'create' })
    }

    const openEditVoice = (voice) => {
        setVoiceForm({
            slotNumber: voice.slotNumber ?? '',
            bankCategory: voice.bankCategory || '',
            bankPage: voice.bankPage ?? '',
            name: voice.name || '',
            voiceType: voice.voiceType || '',
            tags: (voice.tags || []).join(', '),
            notes: voice.notes || '',
            favorite: Boolean(voice.favorite)
        })
        setVoiceModal({ mode: 'edit', id: voice.id })
    }

    const handleSaveVoice = async (e) => {
        e.preventDefault()
        const payload = {
            slotNumber: toNullableInt(voiceForm.slotNumber),
            bankCategory: voiceForm.bankCategory.trim(),
            bankPage: toNullableInt(voiceForm.bankPage),
            name: voiceForm.name.trim(),
            voiceType: voiceForm.voiceType.trim() || null,
            tags: voiceForm.tags.split(',').map(t => t.trim()).filter(Boolean),
            notes: voiceForm.notes.trim() || null,
            favorite: Boolean(voiceForm.favorite)
        }

        try {
            if (voiceModal.mode === 'create') {
                await axios.post(`/api/admin/keyboards/${selectedKeyboardId}/voices`, payload)
            } else {
                await axios.put(`/api/admin/keyboards/${selectedKeyboardId}/voices/${voiceModal.id}`, payload)
            }
            setVoiceModal(null)
            await fetchCatalog(selectedKeyboardId)
            await fetchKeyboards(selectedKeyboardId)
        } catch (err) {
            alert(err.response?.data?.error || 'Failed to save voice.')
        }
    }

    const handleDeleteVoice = async (voice) => {
        if (!window.confirm(`Delete voice "${voice.name}"?`)) return
        try {
            await axios.delete(`/api/admin/keyboards/${selectedKeyboardId}/voices/${voice.id}`)
            await fetchCatalog(selectedKeyboardId)
            await fetchKeyboards(selectedKeyboardId)
        } catch (err) {
            console.error('Failed to delete voice:', err)
        }
    }

    const q = searchText.trim().toLowerCase()
    const visibleStyles = styles.filter(s =>
        !q || [s.name, s.bankCategory, s.genre, s.subGenre, String(s.slotNumber ?? '')].some(v => v?.toLowerCase().includes(q))
    )
    const visibleVoices = voices.filter(v =>
        !q || [v.name, v.bankCategory, v.voiceType, String(v.slotNumber ?? '')].some(val => val?.toLowerCase().includes(q))
    )

    return (
        <div className="space-y-6 text-left">
            {/* Keyboard Bar */}
            <div className="glass-panel !p-4 space-y-4">
                <div className="flex flex-col md:flex-row md:items-end justify-between gap-3">
                    <div className="flex-1">
                        <label className="block text-xs text-amber-200/70 mb-1">Active Keyboard</label>
                        <select
                            value={selectedKeyboardId}
                            onChange={(e) => setSelectedKeyboardId(e.target.value)}
                            className="input-field text-sm"
                            disabled={loading}
                        >
                            {keyboards.length === 0 && <option value="">No keyboards yet</option>}
                            {keyboards.map(({ keyboard, styleCount, voiceCount }) => (
                                <option key={keyboard.id} value={keyboard.id}>
                                    {keyboard.manufacturer ? `${keyboard.manufacturer} ` : ''}{keyboard.model} ({styleCount} styles, {voiceCount} voices)
                                </option>
                            ))}
                        </select>
                    </div>

                    <div className="flex flex-wrap gap-2">
                        <button type="button" onClick={openCreateKeyboard} className="btn-primary text-xs sm:text-sm">
                            + New Keyboard
                        </button>
                        {selectedKeyboard && (
                            <>
                                <button type="button" onClick={openEditKeyboard} className="btn-secondary text-xs sm:text-sm">
                                    Edit Keyboard
                                </button>
                                <button type="button" onClick={handleExportJson} className="btn-secondary text-xs sm:text-sm">
                                    Export JSON
                                </button>
                                <button
                                    type="button"
                                    onClick={handleDeleteKeyboard}
                                    className="px-3 py-2 rounded-lg text-xs sm:text-sm bg-red-900/30 hover:bg-red-900/50 text-red-300 border border-red-500/20 transition-colors"
                                >
                                    Delete
                                </button>
                            </>
                        )}
                        <button
                            type="button"
                            onClick={() => setShowImport(!showImport)}
                            className="px-3 py-2 rounded-lg text-xs sm:text-sm bg-amber-600/20 hover:bg-amber-600/30 text-amber-300 border border-amber-500/30 transition-colors"
                        >
                            {showImport ? 'Hide JSON Import' : 'Bulk JSON Import'}
                        </button>
                    </div>
                </div>
            </div>

            {/* Bulk JSON Import Panel */}
            {showImport && (
                <div className="glass-panel !p-4 sm:p-6 space-y-4 border-amber-500/30">
                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                        <div>
                            <h3 className="text-lg font-heading font-bold text-amber-200">Bulk JSON Catalog Import</h3>
                            <p className="text-xs text-gray-400">Upload a JSON file or paste JSON matching the catalog schema. Upserts safely by slot number or (bankCategory, name).</p>
                        </div>
                        <label className="btn-secondary text-xs cursor-pointer self-start">
                            Choose .json File
                            <input type="file" accept=".json,application/json" onChange={handleFileSelected} className="hidden" />
                        </label>
                    </div>

                    <textarea
                        value={importJsonText}
                        onChange={(e) => { setImportJsonText(e.target.value); setImportPreview(null); setImportError(null) }}
                        rows={8}
                        className="input-field font-mono text-xs"
                        placeholder='{"keyboard":{"manufacturer":"Yamaha","model":"PSR-E583"},"voices":[...],"styles":[...]}'
                    />

                    {importError && (
                        <div className="p-3 rounded-lg bg-red-500/15 border border-red-500/30 text-red-200 text-xs">
                            {importError}
                        </div>
                    )}

                    {importMessage && (
                        <div className="p-3 rounded-lg bg-green-500/15 border border-green-500/30 text-green-200 text-xs">
                            {importMessage}
                        </div>
                    )}

                    {importPreview && (
                        <div className="bg-navy-950/70 border border-amber-900/30 rounded-lg p-4 space-y-2 text-xs">
                            <div className="flex flex-wrap gap-3 font-mono">
                                <span className="text-amber-300">Keyboard ({importPreview.keyboardModel || '—'}): <strong>{importPreview.keyboardAction || 'ERROR'}</strong></span>
                                <span className="text-green-300">Voices: +{importPreview.voicesToCreate} / ~{importPreview.voicesToUpdate}</span>
                                <span className="text-blue-300">Styles: +{importPreview.stylesToCreate} / ~{importPreview.stylesToUpdate}</span>
                            </div>

                            {importPreview.errors?.length > 0 && (
                                <div className="text-red-300 space-y-1 pt-2 border-t border-red-500/20">
                                    <p className="font-bold">Blocking Errors ({importPreview.errors.length}):</p>
                                    <ul className="list-disc pl-5 space-y-0.5 max-h-36 overflow-y-auto">
                                        {importPreview.errors.map((err, i) => <li key={i}>{err}</li>)}
                                    </ul>
                                </div>
                            )}

                            {importPreview.warnings?.length > 0 && (
                                <div className="text-amber-300 space-y-1 pt-2 border-t border-amber-500/20">
                                    <p className="font-bold">Warnings ({importPreview.warnings.length}):</p>
                                    <ul className="list-disc pl-5 space-y-0.5 max-h-36 overflow-y-auto">
                                        {importPreview.warnings.map((w, i) => <li key={i}>{w}</li>)}
                                    </ul>
                                </div>
                            )}
                        </div>
                    )}

                    <div className="flex justify-end gap-2">
                        <button
                            type="button"
                            onClick={handlePreviewImport}
                            disabled={!importJsonText.trim() || importing}
                            className="btn-secondary text-xs sm:text-sm disabled:opacity-50"
                        >
                            {importing ? 'Working...' : 'Preview Import'}
                        </button>
                        <button
                            type="button"
                            onClick={handleCommitImport}
                            disabled={!importJsonText.trim() || importing || (importPreview && !importPreview.valid)}
                            className="btn-primary text-xs sm:text-sm disabled:opacity-50"
                        >
                            Confirm Import
                        </button>
                    </div>
                </div>
            )}

            {/* Manual Styles & Voices CRUD */}
            {selectedKeyboard && (
                <div className="space-y-4">
                    <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                        <div className="flex gap-2">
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

                        <div className="flex gap-2">
                            <input
                                type="text"
                                placeholder={`Filter ${activeTab}...`}
                                value={searchText}
                                onChange={(e) => setSearchText(e.target.value)}
                                className="input-field text-xs !py-2 w-48 sm:w-64"
                            />
                            {activeTab === 'styles' ? (
                                <button type="button" onClick={openCreateStyle} className="btn-primary text-xs shrink-0">+ Add Style</button>
                            ) : (
                                <button type="button" onClick={openCreateVoice} className="btn-primary text-xs shrink-0">+ Add Voice</button>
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
                                        <button type="button" onClick={() => openEditStyle(s)} className="btn-secondary text-xs !py-1 !px-2.5">Edit</button>
                                        <button type="button" onClick={() => handleDeleteStyle(s)} className="px-2.5 py-1 rounded bg-red-900/30 hover:bg-red-900/50 text-red-300 text-xs">Delete</button>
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
                                        <button type="button" onClick={() => openEditVoice(v)} className="btn-secondary text-xs !py-1 !px-2.5">Edit</button>
                                        <button type="button" onClick={() => handleDeleteVoice(v)} className="px-2.5 py-1 rounded bg-red-900/30 hover:bg-red-900/50 text-red-300 text-xs">Delete</button>
                                    </div>
                                </div>
                            ))}
                        </div>
                    )}
                </div>
            )}

            {/* Keyboard Modal */}
            {keyboardModal && (
                <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-center justify-center p-4">
                    <form onSubmit={handleSaveKeyboard} className="bg-navy-900 border border-amber-900/30 rounded-xl max-w-md w-full p-6 space-y-4">
                        <h3 className="text-xl font-heading font-bold text-amber-50">
                            {keyboardModal.mode === 'create' ? 'New Keyboard' : 'Edit Keyboard'}
                        </h3>
                        <div className="space-y-3">
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Model *</label>
                                <input required value={keyboardForm.model} onChange={(e) => setKeyboardForm({ ...keyboardForm, model: e.target.value })} className="input-field text-sm" placeholder="e.g. PSR-E583" />
                            </div>
                            <div className="grid grid-cols-2 gap-3">
                                <div>
                                    <label className="block text-xs text-amber-200/70 mb-1">Manufacturer</label>
                                    <input value={keyboardForm.manufacturer} onChange={(e) => setKeyboardForm({ ...keyboardForm, manufacturer: e.target.value })} className="input-field text-sm" placeholder="Yamaha" />
                                </div>
                                <div>
                                    <label className="block text-xs text-amber-200/70 mb-1">Series</label>
                                    <input value={keyboardForm.series} onChange={(e) => setKeyboardForm({ ...keyboardForm, series: e.target.value })} className="input-field text-sm" placeholder="PSR-E" />
                                </div>
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Reference URL</label>
                                <input value={keyboardForm.referenceUrl} onChange={(e) => setKeyboardForm({ ...keyboardForm, referenceUrl: e.target.value })} className="input-field text-sm" placeholder="https://..." />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Notes</label>
                                <textarea rows={2} value={keyboardForm.notes} onChange={(e) => setKeyboardForm({ ...keyboardForm, notes: e.target.value })} className="input-field text-sm" />
                            </div>
                        </div>
                        <div className="flex justify-end gap-2 pt-2">
                            <button type="button" onClick={() => setKeyboardModal(null)} className="px-4 py-2 text-sm text-gray-400 hover:text-white">Cancel</button>
                            <button type="submit" className="btn-primary text-sm">Save</button>
                        </div>
                    </form>
                </div>
            )}

            {/* Style Modal */}
            {styleModal && (
                <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-center justify-center p-4">
                    <form onSubmit={handleSaveStyle} className="bg-navy-900 border border-amber-900/30 rounded-xl max-w-2xl w-full p-6 space-y-4 max-h-[90vh] overflow-y-auto custom-scrollbar">
                        <h3 className="text-xl font-heading font-bold text-amber-50">
                            {styleModal.mode === 'create' ? 'Add Style' : 'Edit Style'}
                        </h3>
                        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Name *</label>
                                <input required value={styleForm.name} onChange={(e) => setStyleForm({ ...styleForm, name: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Bank Category *</label>
                                <input required value={styleForm.bankCategory} onChange={(e) => setStyleForm({ ...styleForm, bankCategory: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Genre *</label>
                                <input required value={styleForm.genre} onChange={(e) => setStyleForm({ ...styleForm, genre: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Slot #</label>
                                <input type="number" value={styleForm.slotNumber} onChange={(e) => setStyleForm({ ...styleForm, slotNumber: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Bank Page</label>
                                <input type="number" value={styleForm.bankPage} onChange={(e) => setStyleForm({ ...styleForm, bankPage: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Style Class</label>
                                <input value={styleForm.styleClass} onChange={(e) => setStyleForm({ ...styleForm, styleClass: e.target.value })} className="input-field text-sm" placeholder="Standard, Pro, Session" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Sub-Genre</label>
                                <input value={styleForm.subGenre} onChange={(e) => setStyleForm({ ...styleForm, subGenre: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Time Sig</label>
                                <input value={styleForm.timeSig} onChange={(e) => setStyleForm({ ...styleForm, timeSig: e.target.value })} className="input-field text-sm" placeholder="4/4" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Feel</label>
                                <input value={styleForm.feel} onChange={(e) => setStyleForm({ ...styleForm, feel: e.target.value })} className="input-field text-sm" placeholder="straight, swing" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Default BPM</label>
                                <input type="number" value={styleForm.defaultBpm} onChange={(e) => setStyleForm({ ...styleForm, defaultBpm: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">BPM Min</label>
                                <input type="number" value={styleForm.bpmMin} onChange={(e) => setStyleForm({ ...styleForm, bpmMin: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">BPM Max</label>
                                <input type="number" value={styleForm.bpmMax} onChange={(e) => setStyleForm({ ...styleForm, bpmMax: e.target.value })} className="input-field text-sm" />
                            </div>
                        </div>

                        <div>
                            <label className="block text-xs text-amber-200/70 mb-1">Energy Tags (comma separated)</label>
                            <input value={styleForm.energyTags} onChange={(e) => setStyleForm({ ...styleForm, energyTags: e.target.value })} className="input-field text-sm" placeholder="upbeat, bouncy" />
                        </div>

                        <div>
                            <label className="block text-xs text-amber-200/70 mb-1">Notes</label>
                            <textarea rows={2} value={styleForm.notes} onChange={(e) => setStyleForm({ ...styleForm, notes: e.target.value })} className="input-field text-sm" />
                        </div>

                        <div className="space-y-2">
                            <div className="flex justify-between items-center">
                                <label className="block text-xs text-amber-200/70">OTS Entries</label>
                                <button
                                    type="button"
                                    onClick={() => setStyleForm({
                                        ...styleForm,
                                        otsEntries: [...styleForm.otsEntries, { slot: 1, part: 'R1', voiceName: '' }]
                                    })}
                                    className="text-xs text-amber-400 hover:text-amber-300"
                                >
                                    + Add OTS Row
                                </button>
                            </div>
                            {styleForm.otsEntries.map((row, idx) => (
                                <div key={idx} className="flex gap-2 items-center">
                                    <select
                                        value={row.slot}
                                        onChange={(e) => {
                                            const next = [...styleForm.otsEntries]
                                            next[idx] = { ...next[idx], slot: Number(e.target.value) }
                                            setStyleForm({ ...styleForm, otsEntries: next })
                                        }}
                                        className="input-field text-xs w-24 !p-2"
                                    >
                                        <option value={1}>OTS 1</option>
                                        <option value={2}>OTS 2</option>
                                        <option value={3}>OTS 3</option>
                                        <option value={4}>OTS 4</option>
                                    </select>
                                    <input
                                        value={row.part}
                                        onChange={(e) => {
                                            const next = [...styleForm.otsEntries]
                                            next[idx] = { ...next[idx], part: e.target.value }
                                            setStyleForm({ ...styleForm, otsEntries: next })
                                        }}
                                        className="input-field text-xs w-20 !p-2"
                                        placeholder="R1"
                                    />
                                    <input
                                        value={row.voiceName}
                                        onChange={(e) => {
                                            const next = [...styleForm.otsEntries]
                                            next[idx] = { ...next[idx], voiceName: e.target.value, voiceId: null }
                                            setStyleForm({ ...styleForm, otsEntries: next })
                                        }}
                                        className="input-field text-xs flex-1 !p-2"
                                        placeholder="Voice Name"
                                    />
                                    <button
                                        type="button"
                                        onClick={() => setStyleForm({
                                            ...styleForm,
                                            otsEntries: styleForm.otsEntries.filter((_, i) => i !== idx)
                                        })}
                                        className="text-red-400 hover:text-red-300 text-xs px-2"
                                    >
                                        ✕
                                    </button>
                                </div>
                            ))}
                        </div>

                        <div className="flex justify-end gap-2 pt-2">
                            <button type="button" onClick={() => setStyleModal(null)} className="px-4 py-2 text-sm text-gray-400 hover:text-white">Cancel</button>
                            <button type="submit" className="btn-primary text-sm">Save Style</button>
                        </div>
                    </form>
                </div>
            )}

            {/* Voice Modal */}
            {voiceModal && (
                <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-center justify-center p-4">
                    <form onSubmit={handleSaveVoice} className="bg-navy-900 border border-amber-900/30 rounded-xl max-w-lg w-full p-6 space-y-4">
                        <h3 className="text-xl font-heading font-bold text-amber-50">
                            {voiceModal.mode === 'create' ? 'Add Voice' : 'Edit Voice'}
                        </h3>
                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Name *</label>
                                <input required value={voiceForm.name} onChange={(e) => setVoiceForm({ ...voiceForm, name: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Bank Category *</label>
                                <input required value={voiceForm.bankCategory} onChange={(e) => setVoiceForm({ ...voiceForm, bankCategory: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Slot #</label>
                                <input type="number" value={voiceForm.slotNumber} onChange={(e) => setVoiceForm({ ...voiceForm, slotNumber: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs text-amber-200/70 mb-1">Bank Page</label>
                                <input type="number" value={voiceForm.bankPage} onChange={(e) => setVoiceForm({ ...voiceForm, bankPage: e.target.value })} className="input-field text-sm" />
                            </div>
                            <div className="sm:col-span-2">
                                <label className="block text-xs text-amber-200/70 mb-1">Voice Type</label>
                                <input value={voiceForm.voiceType} onChange={(e) => setVoiceForm({ ...voiceForm, voiceType: e.target.value })} className="input-field text-sm" placeholder="Regular, Sweet!, Cool!, Live!" />
                            </div>
                        </div>
                        <div>
                            <label className="block text-xs text-amber-200/70 mb-1">Tags (comma separated)</label>
                            <input value={voiceForm.tags} onChange={(e) => setVoiceForm({ ...voiceForm, tags: e.target.value })} className="input-field text-sm" placeholder="warm, ballad, solo" />
                        </div>
                        <div>
                            <label className="block text-xs text-amber-200/70 mb-1">Notes</label>
                            <textarea rows={2} value={voiceForm.notes} onChange={(e) => setVoiceForm({ ...voiceForm, notes: e.target.value })} className="input-field text-sm" />
                        </div>
                        <div className="flex justify-end gap-2 pt-2">
                            <button type="button" onClick={() => setVoiceModal(null)} className="px-4 py-2 text-sm text-gray-400 hover:text-white">Cancel</button>
                            <button type="submit" className="btn-primary text-sm">Save Voice</button>
                        </div>
                    </form>
                </div>
            )}
        </div>
    )
}

export default ArrangerManager
