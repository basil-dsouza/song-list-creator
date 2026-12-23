import { useState, useEffect, useRef } from 'react'
import apiClient from '../api/client'
import StyleFinder from './StyleFinder'
import VoiceFinder from './VoiceFinder'
import Modal from './Modal'

function parseNumericBpm(tempoStr) {
    if (!tempoStr) return ''
    const match = String(tempoStr).match(/\d+/)
    return match ? match[0] : ''
}

function SongArrangerConfigModal({
    song,
    keyboards = [],
    initialKeyboardId = '',
    existingConfigDto = null,
    onClose,
    onSaved
}) {
    const existingCfg = existingConfigDto?.config

    const defaultKbId = existingCfg?.keyboardId
        ? String(existingCfg.keyboardId)
        : (initialKeyboardId && initialKeyboardId !== 'none'
            ? String(initialKeyboardId)
            : (keyboards[0]?.keyboard?.id ? String(keyboards[0].keyboard.id) : ''))

    const [keyboardId, setKeyboardId] = useState(defaultKbId)
    const [label, setLabel] = useState(existingCfg?.label || '')
    const [isDefault, setIsDefault] = useState(existingCfg ? Boolean(existingCfg.default) : true)
    const [selectedStyle, setSelectedStyle] = useState(existingConfigDto?.style || null)
    const [otsSlot, setOtsSlot] = useState(existingCfg?.otsSlot ? String(existingCfg.otsSlot) : '')
    const nextVoiceRowKeyRef = useRef(1)
    const [voices, setVoices] = useState(() =>
        (existingConfigDto?.voices || []).map((v, i) => ({
            _key: `init-${i}`,
            part: v.part || 'R1',
            voiceId: v.voiceId || null,
            voiceName: v.voiceName || ''
        }))
    )
    const [tempo, setTempo] = useState(existingCfg?.tempo || '')
    const [registration, setRegistration] = useState(existingCfg?.registration || '')
    const [notes, setNotes] = useState(existingCfg?.notes || '')

    const [kbStyles, setKbStyles] = useState([])
    const [kbVoices, setKbVoices] = useState([])
    const [loadingCatalog, setLoadingCatalog] = useState(false)
    const [showStylePicker, setShowStylePicker] = useState(false)
    const [showVoicePicker, setShowVoicePicker] = useState(false)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState(null)

    useEffect(() => {
        if (!keyboardId) return
        let cancelled = false
        Promise.all([
            apiClient.get(`/api/keyboards/${keyboardId}/styles`),
            apiClient.get(`/api/keyboards/${keyboardId}/voices`)
        ])
            .then(([stylesRes, voicesRes]) => {
                if (cancelled) return
                setKbStyles(stylesRes.data)
                setKbVoices(voicesRes.data)
            })
            .catch(err => console.error('Failed to load keyboard catalog for config modal:', err))
            .finally(() => {
                if (!cancelled) setLoadingCatalog(false)
            })
        return () => { cancelled = true }
    }, [keyboardId])

    const handleKeyboardChange = (nextKbId) => {
        setKeyboardId(nextKbId)
        setSelectedStyle(null)
        setOtsSlot('')
        setVoices([])
        setShowStylePicker(false)
        setShowVoicePicker(false)
        if (nextKbId) {
            setLoadingCatalog(true)
        }
    }

    const handleSelectStyle = (style) => {
        setSelectedStyle(style)
        setShowStylePicker(false)
    }

    const selectedKeyboard = keyboards.find(k => String(k.keyboard.id) === String(keyboardId))?.keyboard
    const maxOts = selectedKeyboard?.otsCount ?? 4
    const defaultVoicePart = selectedKeyboard?.voiceParts?.[0] || 'R1'
    const secondaryVoicePart = selectedKeyboard?.voiceParts?.[1] || selectedKeyboard?.voiceParts?.[0] || 'R2'
    const notesPlaceholder = selectedKeyboard?.styleSections?.length >= 2
        ? `e.g. ${selectedKeyboard.styleSections[0]} on verse, ${selectedKeyboard.styleSections[1]} on chorus`
        : selectedKeyboard?.styleSections?.length === 1
            ? `e.g. Use ${selectedKeyboard.styleSections[0]} with dynamic playing`
            : 'e.g. Soft intro, build intensity on chorus, Split at F#3'

    const handleSelectVoiceFromFinder = (voice) => {
        const key = `v-${nextVoiceRowKeyRef.current++}`
        setVoices(prev => [...prev, {
            _key: key,
            part: prev.length === 0 ? defaultVoicePart : secondaryVoicePart,
            voiceId: voice.id,
            voiceName: voice.name
        }])
        setShowVoicePicker(false)
    }

    const handleSubmit = async (e) => {
        e.preventDefault()
        if (!keyboardId) {
            setError('Please select a keyboard.')
            return
        }
        setSaving(true)
        setError(null)
        const payload = {
            keyboardId: Number(keyboardId),
            label: label.trim() || null,
            default: isDefault,
            keyboardStyleId: selectedStyle ? selectedStyle.id : null,
            otsSlot: maxOts > 0 && otsSlot ? Number(otsSlot) : null,
            voices: voices
                .filter(v => v.voiceName && v.voiceName.trim())
                .map(v => ({
                    part: v.part?.trim() || null,
                    voiceId: v.voiceId || null,
                    voiceName: v.voiceName.trim()
                })),
            tempo: tempo.trim() || null,
            registration: registration.trim() || null,
            notes: notes.trim() || null
        }

        try {
            if (existingCfg?.id) {
                await apiClient.put(`/api/songs/${song.id}/arranger-configs/${existingCfg.id}`, payload)
            } else {
                await apiClient.post(`/api/songs/${song.id}/arranger-configs`, payload)
            }
            onSaved()
        } catch (err) {
            console.error('Failed to save arranger config:', err)
            setError(err.response?.data?.error || 'Failed to save arranger configuration.')
        } finally {
            setSaving(false)
        }
    }

    const initialBpm = parseNumericBpm(song?.tempo)

    return (
        <Modal
            onClose={onClose}
            labelledBy="song-arranger-config-title"
            maxWidthClass="max-w-4xl"
            overlayClass="p-3 sm:p-4"
            panelClassName="p-5 sm:p-6 max-h-[92vh] overflow-y-auto custom-scrollbar text-left space-y-5"
        >
                <div className="flex justify-between items-center border-b border-amber-900/20 pb-3">
                    <div>
                        <h3 id="song-arranger-config-title" className="text-xl font-heading font-bold text-amber-50">
                            {existingCfg ? 'Edit Arranger Config' : 'Add Arranger Config'}
                        </h3>
                        <p className="text-xs text-gray-400 mt-0.5">{song?.title}</p>
                    </div>
                    <button type="button" onClick={onClose} aria-label="Close arranger config dialog" className="text-gray-400 hover:text-amber-400 text-lg">✕</button>
                </div>

                {error && (
                    <div className="p-3 rounded-lg bg-red-500/15 border border-red-500/30 text-red-200 text-xs">
                        {error}
                    </div>
                )}

                <form onSubmit={handleSubmit} className="space-y-4">
                    <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                        <div>
                            <label className="block text-xs text-amber-200/70 mb-1">Keyboard *</label>
                            <select
                                required
                                value={keyboardId}
                                onChange={(e) => handleKeyboardChange(e.target.value)}
                                className="input-field text-sm"
                            >
                                {keyboards.length === 0 && <option value="">No keyboards available</option>}
                                {keyboards.map(({ keyboard }) => (
                                    <option key={keyboard.id} value={keyboard.id}>
                                        {keyboard.manufacturer ? `${keyboard.manufacturer} ` : ''}{keyboard.model}
                                    </option>
                                ))}
                            </select>
                        </div>

                        <div>
                            <label className="block text-xs text-amber-200/70 mb-1">Config Label</label>
                            <input
                                value={label}
                                onChange={(e) => setLabel(e.target.value)}
                                className="input-field text-sm"
                                placeholder="e.g. Full Band, Solo Piano"
                            />
                        </div>

                        <div className="flex items-end pb-2">
                            <label className="flex items-center gap-2 text-sm text-amber-100 cursor-pointer">
                                <input
                                    type="checkbox"
                                    checked={isDefault}
                                    onChange={(e) => setIsDefault(e.target.checked)}
                                    className="rounded border-amber-500/40 bg-navy-950"
                                />
                                <span>Default for this keyboard</span>
                            </label>
                        </div>
                    </div>

                    {/* Style Picker Section */}
                    <div className="p-3.5 rounded-lg bg-white/5 border border-amber-900/20 space-y-3">
                        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                            <div>
                                <span className="text-xs text-amber-200/70 block">Style</span>
                                {selectedStyle ? (
                                    <div className="text-sm text-amber-50 font-medium mt-0.5">
                                        {selectedStyle.slotNumber != null ? `#${selectedStyle.slotNumber} · ` : ''}
                                        {selectedStyle.name}
                                        <span className="text-xs text-gray-400 ml-2">
                                            ({selectedStyle.bankCategory}{selectedStyle.bankPage != null ? ` · Pg ${selectedStyle.bankPage}` : ''})
                                        </span>
                                    </div>
                                ) : (
                                    <span className="text-xs text-gray-400 italic">No Style selected (Voice-only / Free play)</span>
                                )}
                            </div>
                            <div className="flex gap-2">
                                {selectedStyle && (
                                    <button
                                        type="button"
                                        onClick={() => setSelectedStyle(null)}
                                        className="px-2.5 py-1.5 text-xs bg-white/5 hover:bg-white/10 text-gray-300 rounded-lg"
                                    >
                                        Clear Style
                                    </button>
                                )}
                                <button
                                    type="button"
                                    onClick={() => { setShowStylePicker(!showStylePicker); setShowVoicePicker(false) }}
                                    className="btn-secondary text-xs py-1.5!"
                                    disabled={!keyboardId}
                                >
                                    {showStylePicker ? 'Hide Style Finder' : (selectedStyle ? 'Change Style' : 'Find Style')}
                                </button>
                            </div>
                        </div>

                        {showStylePicker && (
                            <div className="pt-2 border-t border-amber-900/20 max-h-[380px] overflow-y-auto custom-scrollbar pr-1">
                                <StyleFinder
                                    styles={kbStyles}
                                    loading={loadingCatalog}
                                    onSelectStyle={handleSelectStyle}
                                    selectedStyleId={selectedStyle?.id}
                                    initialTimeSig={song?.timeSignature || ''}
                                    initialTargetBpm={initialBpm}
                                />
                            </div>
                        )}
                    </div>

                    {/* OTS & Optional Fields */}
                    <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                        <div>
                            <label htmlFor="cfg-ots-slot" className="block text-xs text-amber-200/70 mb-1">Starting OTS Slot</label>
                            <select
                                id="cfg-ots-slot"
                                value={maxOts === 0 ? '' : otsSlot}
                                onChange={(e) => setOtsSlot(e.target.value)}
                                disabled={maxOts === 0}
                                className="input-field text-sm disabled:opacity-50 disabled:cursor-not-allowed"
                            >
                                {maxOts === 0 ? (
                                    <option value="">Not supported on this keyboard</option>
                                ) : (
                                    <>
                                        <option value="">None</option>
                                        {Array.from({ length: maxOts }, (_, i) => i + 1).map(slot => {
                                            const entries = selectedStyle?.otsEntries?.filter(o => o.slot === slot) || []
                                            const summary = entries.length > 0
                                                ? ` — ${entries.map(o => o.voiceName).join(' + ')}`
                                                : ''
                                            return (
                                                <option key={slot} value={slot}>
                                                    OTS {slot}{summary}
                                                </option>
                                            )
                                        })}
                                    </>
                                )}
                            </select>
                        </div>

                        <div>
                            <label className="block text-xs text-amber-200/70 mb-1">Tempo Override</label>
                            <input
                                value={tempo}
                                onChange={(e) => setTempo(e.target.value)}
                                className="input-field text-sm"
                                placeholder={song?.tempo ? `Song: ${song.tempo}` : 'e.g. 124'}
                            />
                        </div>

                        <div>
                            <label className="block text-xs text-amber-200/70 mb-1">Registration / Bank</label>
                            <input
                                value={registration}
                                onChange={(e) => setRegistration(e.target.value)}
                                className="input-field text-sm"
                                placeholder="e.g. Bank 3 / Reg 2"
                            />
                        </div>
                    </div>

                    {/* Custom Voices */}
                    <div className="p-3.5 rounded-lg bg-white/5 border border-amber-900/20 space-y-2.5">
                        <div className="flex flex-wrap justify-between items-center gap-2">
                            <span className="text-xs text-amber-200/70">Custom Voices (optional)</span>
                            <div className="flex gap-2">
                                <button
                                    type="button"
                                    onClick={() => { setShowVoicePicker(!showVoicePicker); setShowStylePicker(false) }}
                                    className="btn-secondary text-xs py-1! px-2.5!"
                                    disabled={!keyboardId}
                                >
                                    {showVoicePicker ? 'Hide Voice Finder' : '+ Pick from Voice Finder'}
                                </button>
                                <button
                                    type="button"
                                    onClick={() => setVoices([...voices, { _key: `v-${nextVoiceRowKeyRef.current++}`, part: defaultVoicePart, voiceId: null, voiceName: '' }])}
                                    className="text-xs text-amber-400 hover:text-amber-300"
                                >
                                    + Add Custom Row
                                </button>
                            </div>
                        </div>

                        {voices.map((v, idx) => (
                            <div key={v._key} className="flex gap-2 items-center">
                                <input
                                    value={v.part}
                                    onChange={(e) => {
                                        const next = [...voices]
                                        next[idx] = { ...next[idx], part: e.target.value }
                                        setVoices(next)
                                    }}
                                    aria-label="Voice part"
                                    className="input-field text-xs w-24 p-2!"
                                    placeholder="R1 / Solo"
                                />
                                <input
                                    value={v.voiceName}
                                    onChange={(e) => {
                                        const next = [...voices]
                                        next[idx] = { ...next[idx], voiceName: e.target.value, voiceId: null }
                                        setVoices(next)
                                    }}
                                    aria-label="Voice name"
                                    className="input-field text-xs flex-1 p-2!"
                                    placeholder="Voice Name"
                                />
                                <button
                                    type="button"
                                    onClick={() => setVoices(voices.filter((_, i) => i !== idx))}
                                    aria-label="Remove voice row"
                                    className="text-red-400 hover:text-red-300 text-xs px-2"
                                >
                                    ✕
                                </button>
                            </div>
                        ))}

                        {showVoicePicker && (
                            <div className="pt-2 border-t border-amber-900/20 max-h-[340px] overflow-y-auto custom-scrollbar pr-1">
                                <VoiceFinder
                                    voices={kbVoices}
                                    loading={loadingCatalog}
                                    onSelectVoice={handleSelectVoiceFromFinder}
                                />
                            </div>
                        )}
                    </div>

                    <div>
                        <label className="block text-xs text-amber-200/70 mb-1">Performance Notes</label>
                        <textarea
                            rows={2}
                            value={notes}
                            onChange={(e) => setNotes(e.target.value)}
                            className="input-field text-sm"
                            placeholder={notesPlaceholder}
                        />
                    </div>

                    <div className="flex justify-end gap-2 pt-3 border-t border-amber-900/20">
                        <button type="button" onClick={onClose} className="px-4 py-2 text-sm text-gray-400 hover:text-white">
                            Cancel
                        </button>
                        <button type="submit" disabled={saving || !keyboardId} className="btn-primary text-sm disabled:opacity-50">
                            {saving ? 'Saving...' : 'Save Config'}
                        </button>
                    </div>
                </form>
        </Modal>
    )
}

export default SongArrangerConfigModal
