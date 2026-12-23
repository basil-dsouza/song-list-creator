import { useState, useEffect, useCallback, useMemo, useDeferredValue } from 'react'
import apiClient from '../api/client'
import { isSafeHttpUrl } from '../utils/url'
import ConfirmDialog from './ConfirmDialog'
import KeyboardBar from './arranger/KeyboardBar'
import BulkImportPanel from './arranger/BulkImportPanel'
import CatalogItemList from './arranger/CatalogItemList'
import KeyboardFormModal from './arranger/KeyboardFormModal'
import StyleFormModal from './arranger/StyleFormModal'
import VoiceFormModal from './arranger/VoiceFormModal'

const MAX_IMPORT_FILE_BYTES = 5 * 1024 * 1024

const EMPTY_KEYBOARD = {
    manufacturer: '',
    model: '',
    series: '',
    referenceUrl: '',
    notes: '',
    styleSections: [],
    otsCount: '',
    voiceParts: []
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
    favorite: false,
    otsEntries: []
}

const EMPTY_VOICE = {
    slotNumber: '',
    bankCategory: '',
    bankPage: '',
    name: '',
    voiceType: '',
    tags: '',
    notes: '',
    favorite: false
}

function toNullableInt(val) {
    if (val === '' || val === null || val === undefined) return null
    const n = parseInt(val, 10)
    return Number.isNaN(n) ? null : n
}

function ArrangerManager() {
    const [keyboards, setKeyboards] = useState([])
    const [selectedKeyboardId, setSelectedKeyboardId] = useState('')
    const [styles, setStyles] = useState([])
    const [voices, setVoices] = useState([])
    const [loading, setLoading] = useState(true)
    const [bannerError, setBannerError] = useState(null)
    const [activeTab, setActiveTab] = useState('styles')
    const [searchText, setSearchText] = useState('')
    const deferredSearchText = useDeferredValue(searchText)

    const [keyboardModal, setKeyboardModal] = useState(null)
    const [keyboardForm, setKeyboardForm] = useState(EMPTY_KEYBOARD)
    const [keyboardFormError, setKeyboardFormError] = useState(null)

    const [styleModal, setStyleModal] = useState(null)
    const [styleForm, setStyleForm] = useState(EMPTY_STYLE)
    const [styleFormError, setStyleFormError] = useState(null)

    const [voiceModal, setVoiceModal] = useState(null)
    const [voiceForm, setVoiceForm] = useState(EMPTY_VOICE)
    const [voiceFormError, setVoiceFormError] = useState(null)

    const [confirmState, setConfirmState] = useState(null)

    const [showImport, setShowImport] = useState(false)
    const [importJsonText, setImportJsonText] = useState('')
    const [importPreview, setImportPreview] = useState(null)
    const [importError, setImportError] = useState(null)
    const [importMessage, setImportMessage] = useState(null)
    const [importing, setImporting] = useState(false)

    const fetchKeyboards = useCallback(async (preferredId) => {
        try {
            const res = await apiClient.get('/api/keyboards')
            const list = res.data || []
            setKeyboards(list)
            let nextId = ''
            setSelectedKeyboardId(prev => {
                const targetId = preferredId !== undefined ? preferredId : prev
                if (targetId && list.some(k => String(k.keyboard.id) === String(targetId))) {
                    nextId = String(targetId)
                } else if (list.length > 0) {
                    nextId = String(list[0].keyboard.id)
                }
                return nextId
            })
            if (list.length === 0) {
                setStyles([])
                setVoices([])
            }
        } catch (err) {
            console.error('Failed to load keyboards:', err)
            setBannerError('Failed to load arranger keyboards.')
        } finally {
            setLoading(false)
        }
    }, [])

    const fetchCatalog = useCallback(async (keyboardId) => {
        if (!keyboardId) return
        try {
            const [stylesRes, voicesRes] = await Promise.all([
                apiClient.get(`/api/keyboards/${keyboardId}/styles`),
                apiClient.get(`/api/keyboards/${keyboardId}/voices`)
            ])
            setStyles(stylesRes.data)
            setVoices(voicesRes.data)
        } catch (err) {
            console.error('Failed to load styles/voices:', err)
            setBannerError('Failed to load styles and voices.')
        }
    }, [])

    useEffect(() => {
        let cancelled = false
        apiClient.get('/api/keyboards')
            .then(res => {
                if (cancelled) return
                setKeyboards(res.data)
                if (res.data.length > 0) {
                    setSelectedKeyboardId(String(res.data[0].keyboard.id))
                }
            })
            .catch(err => {
                console.error('Failed to load keyboards:', err)
                if (!cancelled) setBannerError('Failed to load arranger keyboards.')
            })
            .finally(() => {
                if (!cancelled) setLoading(false)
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
                setStyles(stylesRes.data)
                setVoices(voicesRes.data)
            })
            .catch(err => {
                console.error('Failed to load styles/voices:', err)
                if (!cancelled) setBannerError('Failed to load styles and voices.')
            })
        return () => { cancelled = true }
    }, [selectedKeyboardId])

    const selectedSummary = keyboards.find(k => String(k.keyboard.id) === String(selectedKeyboardId))
    const selectedKeyboard = selectedSummary?.keyboard

    // ── Keyboard CRUD ──
    const openCreateKeyboard = () => {
        setKeyboardForm(EMPTY_KEYBOARD)
        setKeyboardFormError(null)
        setKeyboardModal({ mode: 'create' })
    }

    const openEditKeyboard = () => {
        if (!selectedKeyboard) return
        setKeyboardForm({
            manufacturer: selectedKeyboard.manufacturer || '',
            model: selectedKeyboard.model || '',
            series: selectedKeyboard.series || '',
            referenceUrl: selectedKeyboard.referenceUrl || '',
            notes: selectedKeyboard.notes || '',
            styleSections: Array.isArray(selectedKeyboard.styleSections) ? [...selectedKeyboard.styleSections] : [],
            otsCount: selectedKeyboard.otsCount == null ? '' : String(selectedKeyboard.otsCount),
            voiceParts: Array.isArray(selectedKeyboard.voiceParts) ? [...selectedKeyboard.voiceParts] : []
        })
        setKeyboardFormError(null)
        setKeyboardModal({ mode: 'edit', id: selectedKeyboard.id })
    }

    const handleSaveKeyboard = async (e) => {
        e.preventDefault()
        setKeyboardFormError(null)
        const payload = {
            manufacturer: keyboardForm.manufacturer.trim() || null,
            model: keyboardForm.model.trim(),
            series: keyboardForm.series.trim() || null,
            referenceUrl: keyboardForm.referenceUrl.trim() || null,
            notes: keyboardForm.notes.trim() || null,
            styleSections: keyboardForm.styleSections?.length ? keyboardForm.styleSections : null,
            otsCount: keyboardForm.otsCount === '' ? null : Number(keyboardForm.otsCount),
            voiceParts: keyboardForm.voiceParts?.length ? keyboardForm.voiceParts : null
        }
        if (payload.referenceUrl && !isSafeHttpUrl(payload.referenceUrl)) {
            setKeyboardFormError('Reference URL must start with http:// or https://.')
            return
        }
        try {
            let savedId = keyboardModal.id
            if (keyboardModal.mode === 'create') {
                const res = await apiClient.post('/api/admin/keyboards', payload)
                savedId = res.data.id
            } else {
                await apiClient.put(`/api/admin/keyboards/${keyboardModal.id}`, payload)
            }
            setKeyboardModal(null)
            await fetchKeyboards(savedId)
        } catch (err) {
            setKeyboardFormError(err.response?.data?.error || 'Failed to save keyboard.')
        }
    }

    const handleDeleteKeyboard = async () => {
        if (!selectedKeyboard) return
        let songConfigCount = selectedSummary?.songConfigCount ?? 0
        try {
            const usageRes = await apiClient.get(`/api/admin/keyboards/${selectedKeyboard.id}/usage`)
            songConfigCount = usageRes.data.songConfigCount ?? songConfigCount
        } catch {
            // fallback to summary count
        }

        const cascadeNote = songConfigCount > 0
            ? `\n\nWARNING: ${songConfigCount} song arranger config(s) referencing this keyboard will also be cascade-deleted (the songs themselves will NOT be deleted).`
            : ''
        setConfirmState({
            title: 'Delete Keyboard',
            message: `Delete "${selectedKeyboard.model}" and all ${styles.length} styles and ${voices.length} voices on it?${cascadeNote}`,
            confirmLabel: 'Delete',
            destructive: true,
            onConfirm: async () => {
                setConfirmState(null)
                setBannerError(null)
                try {
                    await apiClient.delete(`/api/admin/keyboards/${selectedKeyboard.id}?cascade=true`)
                    await fetchKeyboards('')
                } catch (err) {
                    console.error('Failed to delete keyboard:', err)
                    setBannerError(err.response?.data?.error || 'Failed to delete keyboard.')
                }
            }
        })
    }

    const handleExportJson = async () => {
        if (!selectedKeyboard) return
        setBannerError(null)
        try {
            const res = await apiClient.get(`/api/admin/keyboards/${selectedKeyboard.id}/export`, {
                responseType: 'blob'
            })
            const disposition = res.headers?.['content-disposition'] || ''
            const match = disposition.match(/filename="([^"]+)"/)
            const slug = selectedKeyboard.model.trim().replace(/[^a-zA-Z0-9._-]+/g, '-').toLowerCase()
            const filename = match ? match[1] : `${slug}-catalog.json`
            const url = URL.createObjectURL(new Blob([res.data], { type: 'application/json' }))
            const a = document.createElement('a')
            a.href = url
            a.download = filename
            document.body.appendChild(a)
            a.click()
            a.remove()
            URL.revokeObjectURL(url)
        } catch (err) {
            console.error('Failed to export catalog:', err)
            setBannerError('Failed to export keyboard catalog JSON.')
        }
    }

    // ── Bulk Import ──
    const handleFileSelected = (e) => {
        const file = e.target.files?.[0]
        if (!file) return
        if (file.size > MAX_IMPORT_FILE_BYTES) {
            setImportError('File is too large. Please upload a JSON file smaller than 5 MB.')
            e.target.value = ''
            return
        }
        const reader = new FileReader()
        reader.onload = (ev) => {
            setImportJsonText(String(ev.target?.result || ''))
            setImportPreview(null)
            setImportError(null)
            setImportMessage(null)
        }
        reader.readAsText(file)
        e.target.value = ''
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
            const res = await apiClient.post('/api/admin/keyboards/import/preview', payload)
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
            const res = await apiClient.post('/api/admin/keyboards/import', payload)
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
                setImportError(err.response?.data?.error || 'Import failed. Please check your payload.')
            }
        } finally {
            setImporting(false)
        }
    }

    // ── Style CRUD ──
    const openCreateStyle = () => {
        setStyleForm(EMPTY_STYLE)
        setStyleFormError(null)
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
            otsEntries: (style.otsEntries || []).map((o, idx) => ({
                _key: `ots-init-${idx}`,
                slot: o.slot ?? 1,
                part: o.part || '',
                voiceId: o.voiceId || null,
                voiceName: o.voiceName || ''
            }))
        })
        setStyleFormError(null)
        setStyleModal({ mode: 'edit', id: style.id })
    }

    const handleSaveStyle = async (e) => {
        e.preventDefault()
        setStyleFormError(null)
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
                await apiClient.post(`/api/admin/keyboards/${selectedKeyboardId}/styles`, payload)
            } else {
                await apiClient.put(`/api/admin/keyboards/${selectedKeyboardId}/styles/${styleModal.id}`, payload)
            }
            setStyleModal(null)
            await fetchCatalog(selectedKeyboardId)
            await fetchKeyboards(selectedKeyboardId)
        } catch (err) {
            setStyleFormError(err.response?.data?.error || 'Failed to save style.')
        }
    }

    const handleDeleteStyle = (style) => {
        setConfirmState({
            title: 'Delete Style',
            message: `Delete style "${style.name}"?`,
            confirmLabel: 'Delete',
            destructive: true,
            onConfirm: async () => {
                setConfirmState(null)
                setBannerError(null)
                try {
                    await apiClient.delete(`/api/admin/keyboards/${selectedKeyboardId}/styles/${style.id}`)
                    await fetchCatalog(selectedKeyboardId)
                    await fetchKeyboards(selectedKeyboardId)
                } catch (err) {
                    console.error('Failed to delete style:', err)
                    setBannerError(err.response?.data?.error || 'Failed to delete style.')
                }
            }
        })
    }

    // ── Voice CRUD ──
    const openCreateVoice = () => {
        setVoiceForm(EMPTY_VOICE)
        setVoiceFormError(null)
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
        setVoiceFormError(null)
        setVoiceModal({ mode: 'edit', id: voice.id })
    }

    const handleSaveVoice = async (e) => {
        e.preventDefault()
        setVoiceFormError(null)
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
                await apiClient.post(`/api/admin/keyboards/${selectedKeyboardId}/voices`, payload)
            } else {
                await apiClient.put(`/api/admin/keyboards/${selectedKeyboardId}/voices/${voiceModal.id}`, payload)
            }
            setVoiceModal(null)
            await fetchCatalog(selectedKeyboardId)
            await fetchKeyboards(selectedKeyboardId)
        } catch (err) {
            setVoiceFormError(err.response?.data?.error || 'Failed to save voice.')
        }
    }

    const handleDeleteVoice = (voice) => {
        setConfirmState({
            title: 'Delete Voice',
            message: `Delete voice "${voice.name}"?`,
            confirmLabel: 'Delete',
            destructive: true,
            onConfirm: async () => {
                setConfirmState(null)
                setBannerError(null)
                try {
                    await apiClient.delete(`/api/admin/keyboards/${selectedKeyboardId}/voices/${voice.id}`)
                    await fetchCatalog(selectedKeyboardId)
                    await fetchKeyboards(selectedKeyboardId)
                } catch (err) {
                    console.error('Failed to delete voice:', err)
                    setBannerError(err.response?.data?.error || 'Failed to delete voice.')
                }
            }
        })
    }

    const visibleStyles = useMemo(() => {
        const q = deferredSearchText.trim().toLowerCase()
        if (!q) return styles
        return styles.filter(s =>
            [s.name, s.bankCategory, s.genre, s.subGenre, String(s.slotNumber ?? '')]
                .some(v => v?.toLowerCase().includes(q))
        )
    }, [styles, deferredSearchText])

    const visibleVoices = useMemo(() => {
        const q = deferredSearchText.trim().toLowerCase()
        if (!q) return voices
        return voices.filter(v =>
            [v.name, v.bankCategory, v.voiceType, String(v.slotNumber ?? '')]
                .some(val => val?.toLowerCase().includes(q))
        )
    }, [voices, deferredSearchText])

    return (
        <div className="space-y-6 text-left">
            {bannerError && (
                <div className="flex items-center justify-between gap-3 rounded-lg border border-red-500/40 bg-red-950/50 px-4 py-2.5 text-xs sm:text-sm text-red-200" role="alert">
                    <span>{bannerError}</span>
                    <button type="button" onClick={() => setBannerError(null)} className="text-red-300 hover:text-red-100 text-xs">Dismiss</button>
                </div>
            )}

            <KeyboardBar
                keyboards={keyboards}
                selectedKeyboardId={selectedKeyboardId}
                selectedKeyboard={selectedKeyboard}
                loading={loading}
                showImport={showImport}
                onSelectKeyboard={setSelectedKeyboardId}
                onCreateKeyboard={openCreateKeyboard}
                onEditKeyboard={openEditKeyboard}
                onExportJson={handleExportJson}
                onDeleteKeyboard={handleDeleteKeyboard}
                onToggleImport={() => setShowImport(prev => !prev)}
            />

            {showImport && (
                <BulkImportPanel
                    importJsonText={importJsonText}
                    importPreview={importPreview}
                    importError={importError}
                    importMessage={importMessage}
                    importing={importing}
                    onChangeJsonText={(text) => {
                        setImportJsonText(text)
                        setImportPreview(null)
                        setImportError(null)
                    }}
                    onFileSelected={handleFileSelected}
                    onPreview={handlePreviewImport}
                    onCommit={handleCommitImport}
                />
            )}

            {selectedKeyboard && (
                <CatalogItemList
                    activeTab={activeTab}
                    totalStyles={styles.length}
                    totalVoices={voices.length}
                    visibleStyles={visibleStyles}
                    visibleVoices={visibleVoices}
                    searchText={searchText}
                    onChangeTab={setActiveTab}
                    onChangeSearch={setSearchText}
                    onCreateStyle={openCreateStyle}
                    onEditStyle={openEditStyle}
                    onDeleteStyle={handleDeleteStyle}
                    onCreateVoice={openCreateVoice}
                    onEditVoice={openEditVoice}
                    onDeleteVoice={handleDeleteVoice}
                />
            )}

            {keyboardModal && (
                <KeyboardFormModal
                    mode={keyboardModal.mode}
                    form={keyboardForm}
                    error={keyboardFormError}
                    onChange={setKeyboardForm}
                    onSubmit={handleSaveKeyboard}
                    onClose={() => setKeyboardModal(null)}
                />
            )}

            {styleModal && (
                <StyleFormModal
                    mode={styleModal.mode}
                    form={styleForm}
                    error={styleFormError}
                    onChange={setStyleForm}
                    onSubmit={handleSaveStyle}
                    onClose={() => setStyleModal(null)}
                />
            )}

            {voiceModal && (
                <VoiceFormModal
                    mode={voiceModal.mode}
                    form={voiceForm}
                    error={voiceFormError}
                    onChange={setVoiceForm}
                    onSubmit={handleSaveVoice}
                    onClose={() => setVoiceModal(null)}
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

export default ArrangerManager
