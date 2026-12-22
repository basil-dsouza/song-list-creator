import { useMemo, useState } from 'react'

const METADATA_FIELD_ORDER = ['artist', 'genre', 'key', 'timeSignature', 'tempo', 'tags']
const METADATA_FIELD_LABELS = {
    artist: 'Artist',
    genre: 'Genre',
    key: 'Key',
    timeSignature: 'Time Sig',
    tempo: 'Tempo',
    tags: 'Tags'
}

function isEmptyValue(field, value) {
    if (field === 'tags') {
        return !Array.isArray(value) || value.length === 0
    }
    return value === null || value === undefined || String(value).trim() === ''
}

function formatValue(field, value) {
    if (isEmptyValue(field, value)) return '—'
    if (field === 'tags') return value.join(', ')
    return String(value)
}

function resolveStyleClient(item, styles) {
    if (item.keyboardStyleId != null) {
        const byId = styles.find(s => String(s.id) === String(item.keyboardStyleId))
        if (byId) return byId
    }
    if (item.styleName) {
        const lower = item.styleName.trim().toLowerCase()
        const matches = styles.filter(s => (s.name || '').trim().toLowerCase() === lower)
        if (matches.length === 1) return matches[0]
    }
    return null
}

function resolveVoiceClient(vs, voices) {
    if (vs.voiceId != null) {
        const byId = voices.find(v => String(v.id) === String(vs.voiceId))
        if (byId) return byId
    }
    if (vs.voiceName) {
        const lower = vs.voiceName.trim().toLowerCase()
        const matches = voices.filter(v => (v.name || '').trim().toLowerCase() === lower)
        if (matches.length === 1) return matches[0]
    }
    return null
}

function MetadataPreview({
    parsed,
    songsById,
    onlyIfEmpty,
    fieldOnlyIfEmpty,
    applying,
    onApply
}) {
    const rows = useMemo(() => {
        const suggestions = Array.isArray(parsed.suggestions) ? parsed.suggestions : []
        return suggestions.map((s, idx) => {
            const song = songsById.get(String(s.songId))
            const rawFields = s.fields || {}
            const fieldEntries = METADATA_FIELD_ORDER
                .filter(f => rawFields[f] !== undefined && rawFields[f] !== null && !isEmptyValue(f, rawFields[f]))
                .map(f => {
                    const currentVal = song ? song[f] : null
                    const suggestedVal = rawFields[f]
                    const enforceEmpty = fieldOnlyIfEmpty?.[f] ?? onlyIfEmpty
                    const blockedByNotEmpty = Boolean(song && enforceEmpty && !isEmptyValue(f, currentVal))
                    const unchanged = song && formatValue(f, currentVal) === formatValue(f, suggestedVal)
                    const valid = Boolean(song && !blockedByNotEmpty && !unchanged)
                    return { field: f, currentVal, suggestedVal, blockedByNotEmpty, unchanged, valid }
                })
            return {
                key: `${s.songId}-${idx}`,
                songId: s.songId,
                song,
                reason: s.reason || '',
                fields: fieldEntries,
                hasValid: fieldEntries.some(fe => fe.valid)
            }
        })
    }, [parsed, songsById, onlyIfEmpty, fieldOnlyIfEmpty])

    const [selectedFields, setSelectedFields] = useState(() => {
        const init = {}
        rows.forEach(r => {
            r.fields.forEach(fe => {
                if (fe.valid) {
                    init[`${r.key}:${fe.field}`] = true
                }
            })
        })
        return init
    })

    const toggleRow = (row, checked) => {
        setSelectedFields(prev => {
            const next = { ...prev }
            row.fields.forEach(fe => {
                if (fe.valid) {
                    next[`${row.key}:${fe.field}`] = checked
                }
            })
            return next
        })
    }

    const toggleField = (rowKey, field, checked) => {
        setSelectedFields(prev => ({ ...prev, [`${rowKey}:${field}`]: checked }))
    }

    const setAll = (checked) => {
        const next = {}
        rows.forEach(r => {
            r.fields.forEach(fe => {
                if (fe.valid) {
                    next[`${r.key}:${fe.field}`] = checked
                }
            })
        })
        setSelectedFields(next)
    }

    const stats = useMemo(() => {
        let validCount = 0
        let skippedCount = 0
        let invalidCount = 0
        let selectedCount = 0
        rows.forEach(r => {
            if (!r.song) {
                invalidCount++
                return
            }
            r.fields.forEach(fe => {
                if (fe.valid) {
                    validCount++
                    if (selectedFields[`${r.key}:${fe.field}`]) selectedCount++
                } else {
                    skippedCount++
                }
            })
        })
        return { validCount, skippedCount, invalidCount, selectedCount }
    }, [rows, selectedFields])

    const handleApply = () => {
        const items = []
        rows.forEach(r => {
            if (!r.song) return
            const fieldsPayload = {}
            let anySelected = false
            r.fields.forEach(fe => {
                if (fe.valid && selectedFields[`${r.key}:${fe.field}`]) {
                    fieldsPayload[fe.field] = fe.suggestedVal
                    anySelected = true
                }
            })
            if (anySelected) {
                items.push({ songId: r.songId, fields: fieldsPayload })
            }
        })
        onApply({
            onlyIfEmpty,
            fieldOnlyIfEmpty: fieldOnlyIfEmpty || {},
            items
        })
    }

    return (
        <div className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap gap-2 text-xs">
                    <span className="px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-300 border border-emerald-500/30">
                        Valid updates: {stats.validCount}
                    </span>
                    <span className="px-2 py-0.5 rounded-full bg-gray-500/20 text-gray-300 border border-gray-500/30">
                        Skipped / unchanged: {stats.skippedCount}
                    </span>
                    {stats.invalidCount > 0 && (
                        <span className="px-2 py-0.5 rounded-full bg-red-500/15 text-red-300 border border-red-500/30">
                            Missing songs: {stats.invalidCount}
                        </span>
                    )}
                </div>
                <div className="flex gap-2">
                    <button type="button" onClick={() => setAll(true)} className="btn-secondary text-xs !py-1 !px-2.5">Select All</button>
                    <button type="button" onClick={() => setAll(false)} className="btn-secondary text-xs !py-1 !px-2.5">Deselect All</button>
                </div>
            </div>

            <div className="space-y-3">
                {rows.map(r => {
                    const validFieldKeys = r.fields.filter(fe => fe.valid).map(fe => `${r.key}:${fe.field}`)
                    const allChecked = validFieldKeys.length > 0 && validFieldKeys.every(k => selectedFields[k])
                    return (
                        <div key={r.key} className={`rounded-lg border p-3 ${r.song ? 'border-amber-900/30 bg-navy-950/40' : 'border-red-500/30 bg-red-950/20'}`}>
                            <div className="flex items-start justify-between gap-2 mb-2">
                                <label className="flex items-center gap-2 cursor-pointer">
                                    <input
                                        type="checkbox"
                                        checked={allChecked}
                                        disabled={!r.hasValid}
                                        onChange={e => toggleRow(r, e.target.checked)}
                                        className="accent-amber-500"
                                    />
                                    <span className="font-medium text-sm text-amber-100">
                                        {r.song ? r.song.title : `Unknown song #${r.songId}`}
                                    </span>
                                    <span className="text-[11px] font-mono text-gray-500">#{r.songId}</span>
                                </label>
                            </div>
                            {r.reason && <p className="text-xs text-gray-400 italic mb-2">{r.reason}</p>}
                            {!r.song ? (
                                <p className="text-xs text-red-300">Song ID not found in library — cannot apply.</p>
                            ) : r.fields.length === 0 ? (
                                <p className="text-xs text-gray-500 italic">No suggested field changes for this song.</p>
                            ) : (
                                <div className="overflow-x-auto">
                                    <table className="w-full text-xs">
                                        <thead>
                                            <tr className="text-left text-gray-400 border-b border-amber-900/20">
                                                <th className="py-1 pr-2 w-8"></th>
                                                <th className="py-1 pr-3">Field</th>
                                                <th className="py-1 pr-3">Current</th>
                                                <th className="py-1 pr-3">Suggested</th>
                                                <th className="py-1">Status</th>
                                            </tr>
                                        </thead>
                                        <tbody>
                                            {r.fields.map(fe => {
                                                const fk = `${r.key}:${fe.field}`
                                                return (
                                                    <tr key={fe.field} className="border-b border-white/5 last:border-b-0">
                                                        <td className="py-1.5 pr-2">
                                                            <input
                                                                type="checkbox"
                                                                checked={Boolean(fe.valid && selectedFields[fk])}
                                                                disabled={!fe.valid}
                                                                onChange={e => toggleField(r.key, fe.field, e.target.checked)}
                                                                className="accent-amber-500"
                                                            />
                                                        </td>
                                                        <td className="py-1.5 pr-3 font-medium text-amber-200/80">{METADATA_FIELD_LABELS[fe.field]}</td>
                                                        <td className="py-1.5 pr-3 text-gray-400">{formatValue(fe.field, fe.currentVal)}</td>
                                                        <td className="py-1.5 pr-3 text-emerald-200">{formatValue(fe.field, fe.suggestedVal)}</td>
                                                        <td className="py-1.5">
                                                            {fe.valid ? (
                                                                <span className="text-emerald-300">Will update</span>
                                                            ) : fe.blockedByNotEmpty ? (
                                                                <span className="text-gray-400">Skipped (not empty)</span>
                                                            ) : (
                                                                <span className="text-gray-500">Unchanged</span>
                                                            )}
                                                        </td>
                                                    </tr>
                                                )
                                            })}
                                        </tbody>
                                    </table>
                                </div>
                            )}
                        </div>
                    )
                })}
            </div>

            <div className="flex justify-end pt-2">
                <button
                    type="button"
                    disabled={applying || stats.selectedCount === 0}
                    onClick={handleApply}
                    className="btn-primary text-sm disabled:opacity-50"
                >
                    {applying ? 'Applying...' : `Apply Approved Changes (${stats.selectedCount})`}
                </button>
            </div>
        </div>
    )
}

function TagCleanupPreview({ parsed, songsById, existingTags, applying, onApply }) {
    const tagCountMap = useMemo(() => {
        const map = new Map()
        existingTags.forEach(t => map.set((t.name || '').toLowerCase(), t.count))
        return map
    }, [existingTags])

    const existingTagSet = useMemo(() => new Set(existingTags.map(t => (t.name || '').toLowerCase())), [existingTags])

    const taxonomy = useMemo(() => {
        const raw = Array.isArray(parsed.taxonomyActions) ? parsed.taxonomyActions : []
        return raw.map((a, idx) => {
            const op = (a.action || '').toLowerCase()
            let valid = false
            let summary = ''
            let affectedSongs = 0
            if (op === 'rename' && a.from && a.to) {
                valid = true
                summary = `Rename "${a.from}" → "${a.to}"`
                affectedSongs = tagCountMap.get(a.from.toLowerCase()) || 0
            } else if (op === 'merge' && a.target && Array.isArray(a.sources) && a.sources.length > 0) {
                valid = true
                summary = `Merge [${a.sources.join(', ')}] → "${a.target}"`
                affectedSongs = a.sources.reduce((sum, s) => sum + (tagCountMap.get((s || '').toLowerCase()) || 0), 0)
            } else if (op === 'delete' && a.tag) {
                valid = true
                summary = `Delete "${a.tag}"`
                affectedSongs = tagCountMap.get(a.tag.toLowerCase()) || 0
            } else {
                summary = `Invalid action: ${JSON.stringify(a)}`
            }
            return { key: `tax-${idx}`, raw: a, op, valid, summary, affectedSongs, reason: a.reason || '' }
        })
    }, [parsed, tagCountMap])

    const songChanges = useMemo(() => {
        const raw = Array.isArray(parsed.songTagChanges) ? parsed.songTagChanges : []
        return raw.map((c, idx) => {
            const song = songsById.get(String(c.songId))
            const addTags = Array.isArray(c.addTags) ? c.addTags.filter(Boolean) : []
            const removeTags = Array.isArray(c.removeTags) ? c.removeTags.filter(Boolean) : []
            const valid = Boolean(song && (addTags.length > 0 || removeTags.length > 0))
            return { key: `song-${c.songId}-${idx}`, songId: c.songId, song, addTags, removeTags, valid, reason: c.reason || '' }
        })
    }, [parsed, songsById])

    const [checkedTax, setCheckedTax] = useState(() => {
        const init = {}
        taxonomy.forEach(t => { if (t.valid) init[t.key] = true })
        return init
    })
    const [checkedSongs, setCheckedSongs] = useState(() => {
        const init = {}
        songChanges.forEach(s => { if (s.valid) init[s.key] = true })
        return init
    })

    const setAll = (val) => {
        const nextTax = {}
        taxonomy.forEach(t => { if (t.valid) nextTax[t.key] = val })
        const nextSongs = {}
        songChanges.forEach(s => { if (s.valid) nextSongs[s.key] = val })
        setCheckedTax(nextTax)
        setCheckedSongs(nextSongs)
    }

    const selectedCount =
        taxonomy.filter(t => t.valid && checkedTax[t.key]).length +
        songChanges.filter(s => s.valid && checkedSongs[s.key]).length

    const invalidCount =
        taxonomy.filter(t => !t.valid).length +
        songChanges.filter(s => !s.song).length

    const handleApply = () => {
        onApply({
            taxonomyActions: taxonomy
                .filter(t => t.valid && checkedTax[t.key])
                .map(t => ({
                    action: t.op,
                    from: t.raw.from,
                    to: t.raw.to,
                    sources: t.raw.sources,
                    target: t.raw.target,
                    tag: t.raw.tag
                })),
            songTagChanges: songChanges
                .filter(s => s.valid && checkedSongs[s.key])
                .map(s => ({
                    songId: s.songId,
                    addTags: s.addTags,
                    removeTags: s.removeTags
                }))
        })
    }

    return (
        <div className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap gap-2 text-xs">
                    <span className="px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-300 border border-emerald-500/30">
                        Taxonomy actions: {taxonomy.filter(t => t.valid).length}
                    </span>
                    <span className="px-2 py-0.5 rounded-full bg-amber-500/15 text-amber-300 border border-amber-500/30">
                        Song tag updates: {songChanges.filter(s => s.valid).length}
                    </span>
                    {invalidCount > 0 && (
                        <span className="px-2 py-0.5 rounded-full bg-red-500/15 text-red-300 border border-red-500/30">
                            Invalid / missing: {invalidCount}
                        </span>
                    )}
                </div>
                <div className="flex gap-2">
                    <button type="button" onClick={() => setAll(true)} className="btn-secondary text-xs !py-1 !px-2.5">Select All</button>
                    <button type="button" onClick={() => setAll(false)} className="btn-secondary text-xs !py-1 !px-2.5">Deselect All</button>
                </div>
            </div>

            {taxonomy.length > 0 && (
                <div className="space-y-2">
                    <h4 className="text-xs uppercase tracking-wider font-bold text-amber-200/80">Taxonomy Actions</h4>
                    {taxonomy.map(t => (
                        <label
                            key={t.key}
                            className={`flex items-start gap-2.5 rounded-lg border p-3 text-xs cursor-pointer ${
                                t.valid ? 'border-amber-900/30 bg-navy-950/40' : 'border-red-500/30 bg-red-950/20'
                            }`}
                        >
                            <input
                                type="checkbox"
                                checked={Boolean(t.valid && checkedTax[t.key])}
                                disabled={!t.valid}
                                onChange={e => setCheckedTax(prev => ({ ...prev, [t.key]: e.target.checked }))}
                                className="accent-amber-500 mt-0.5"
                            />
                            <div className="space-y-1 flex-1">
                                <div className="flex flex-wrap items-center gap-2">
                                    <span className={`px-1.5 py-0.5 rounded uppercase text-[10px] font-bold ${
                                        t.op === 'delete'
                                            ? 'bg-red-500/20 text-red-300'
                                            : t.op === 'merge'
                                                ? 'bg-purple-500/20 text-purple-200'
                                                : 'bg-sky-500/20 text-sky-200'
                                    }`}>
                                        {t.op || 'unknown'}
                                    </span>
                                    <span className="text-amber-100 font-medium">{t.summary}</span>
                                    {t.valid && (
                                        <span className="text-gray-400">({t.affectedSongs} song{t.affectedSongs === 1 ? '' : 's'})</span>
                                    )}
                                </div>
                                {t.reason && <p className="text-gray-400 italic">{t.reason}</p>}
                            </div>
                        </label>
                    ))}
                </div>
            )}

            {songChanges.length > 0 && (
                <div className="space-y-2">
                    <h4 className="text-xs uppercase tracking-wider font-bold text-amber-200/80">Per-Song Tag Changes</h4>
                    {songChanges.map(s => (
                        <label
                            key={s.key}
                            className={`flex items-start gap-2.5 rounded-lg border p-3 text-xs cursor-pointer ${
                                s.valid ? 'border-amber-900/30 bg-navy-950/40' : 'border-red-500/30 bg-red-950/20'
                            }`}
                        >
                            <input
                                type="checkbox"
                                checked={Boolean(s.valid && checkedSongs[s.key])}
                                disabled={!s.valid}
                                onChange={e => setCheckedSongs(prev => ({ ...prev, [s.key]: e.target.checked }))}
                                className="accent-amber-500 mt-0.5"
                            />
                            <div className="space-y-1.5 flex-1">
                                <div className="flex items-center gap-2 flex-wrap">
                                    <span className="text-sm font-medium text-amber-100">
                                        {s.song ? s.song.title : `Unknown song #${s.songId}`}
                                    </span>
                                    <span className="font-mono text-[11px] text-gray-500">#{s.songId}</span>
                                </div>
                                {s.song && (
                                    <div className="flex flex-wrap gap-1.5 items-center">
                                        <span className="text-gray-500">Current:</span>
                                        {(s.song.tags || []).length === 0 ? (
                                            <span className="text-gray-500 italic">(none)</span>
                                        ) : (
                                            s.song.tags.map(tag => (
                                                <span key={tag} className="px-2 py-0.5 rounded-full bg-white/5 text-gray-300 border border-white/10">{tag}</span>
                                            ))
                                        )}
                                    </div>
                                )}
                                <div className="flex flex-wrap gap-1.5 items-center">
                                    {s.addTags.map(tag => {
                                        const isNew = !existingTagSet.has(tag.toLowerCase())
                                        return (
                                            <span key={`add-${tag}`} className="px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-300 border border-emerald-500/30">
                                                + {tag}{isNew ? ' (new)' : ''}
                                            </span>
                                        )
                                    })}
                                    {s.removeTags.map(tag => (
                                        <span key={`rm-${tag}`} className="px-2 py-0.5 rounded-full bg-red-500/15 text-red-300 border border-red-500/30 line-through">
                                            − {tag}
                                        </span>
                                    ))}
                                </div>
                                {s.reason && <p className="text-gray-400 italic">{s.reason}</p>}
                            </div>
                        </label>
                    ))}
                </div>
            )}

            <div className="flex justify-end pt-2">
                <button
                    type="button"
                    disabled={applying || selectedCount === 0}
                    onClick={handleApply}
                    className="btn-primary text-sm disabled:opacity-50"
                >
                    {applying ? 'Applying...' : `Apply Approved Changes (${selectedCount})`}
                </button>
            </div>
        </div>
    )
}

function ArrangerConfigPreview({
    parsed,
    keyboardId,
    songsById,
    styles,
    voices,
    songIdsWithConfig,
    skipExisting,
    applying,
    onApply
}) {
    const configSet = useMemo(() => new Set((songIdsWithConfig || []).map(id => String(id))), [songIdsWithConfig])

    const rows = useMemo(() => {
        const raw = Array.isArray(parsed.suggestions) ? parsed.suggestions : []
        return raw.map((item, idx) => {
            const song = songsById.get(String(item.songId))
            const resolvedStyle = resolveStyleClient(item, styles)
            const hasExisting = configSet.has(String(item.songId))
            const skippedExisting = Boolean(skipExisting && hasExisting)
            const otsInvalid = item.otsSlot !== null && item.otsSlot !== undefined && (item.otsSlot < 1 || item.otsSlot > 4)
            const resolvedVoices = (Array.isArray(item.voices) ? item.voices : []).map(vs => ({
                ...vs,
                matched: resolveVoiceClient(vs, voices)
            }))
            const valid = Boolean(song && resolvedStyle && !otsInvalid && !skippedExisting)
            return {
                key: `arr-${item.songId}-${idx}`,
                item,
                song,
                resolvedStyle,
                hasExisting,
                skippedExisting,
                otsInvalid,
                resolvedVoices,
                valid
            }
        })
    }, [parsed, songsById, styles, voices, configSet, skipExisting])

    const [checked, setChecked] = useState(() => {
        const init = {}
        rows.forEach(r => { if (r.valid) init[r.key] = true })
        return init
    })

    const setAll = (val) => {
        const next = {}
        rows.forEach(r => { if (r.valid) next[r.key] = val })
        setChecked(next)
    }

    const validCount = rows.filter(r => r.valid).length
    const skippedCount = rows.filter(r => r.skippedExisting).length
    const invalidCount = rows.filter(r => !r.song || !r.resolvedStyle || r.otsInvalid).length
    const selectedCount = rows.filter(r => r.valid && checked[r.key]).length

    const handleApply = () => {
        onApply({
            keyboardId: Number(keyboardId),
            skipExisting,
            items: rows
                .filter(r => r.valid && checked[r.key])
                .map(r => ({
                    songId: r.item.songId,
                    label: r.item.label || null,
                    keyboardStyleId: r.resolvedStyle.id,
                    styleName: r.resolvedStyle.name,
                    otsSlot: r.item.otsSlot ?? null,
                    voices: r.resolvedVoices.map(v => ({
                        part: v.part || null,
                        voiceId: v.matched ? v.matched.id : v.voiceId ?? null,
                        voiceName: v.matched ? v.matched.name : v.voiceName
                    })),
                    tempo: r.item.tempo || null,
                    notes: r.item.notes || null
                }))
        })
    }

    return (
        <div className="space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex flex-wrap gap-2 text-xs">
                    <span className="px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-300 border border-emerald-500/30">
                        Valid configs: {validCount}
                    </span>
                    <span className="px-2 py-0.5 rounded-full bg-gray-500/20 text-gray-300 border border-gray-500/30">
                        Skipped (has config): {skippedCount}
                    </span>
                    {invalidCount > 0 && (
                        <span className="px-2 py-0.5 rounded-full bg-red-500/15 text-red-300 border border-red-500/30">
                            Invalid / unmatched: {invalidCount}
                        </span>
                    )}
                </div>
                <div className="flex gap-2">
                    <button type="button" onClick={() => setAll(true)} className="btn-secondary text-xs !py-1 !px-2.5">Select All</button>
                    <button type="button" onClick={() => setAll(false)} className="btn-secondary text-xs !py-1 !px-2.5">Deselect All</button>
                </div>
            </div>

            <div className="space-y-3">
                {rows.map(r => (
                    <label
                        key={r.key}
                        className={`flex items-start gap-2.5 rounded-lg border p-3 text-xs cursor-pointer ${
                            r.valid
                                ? 'border-amber-900/30 bg-navy-950/40'
                                : r.skippedExisting
                                    ? 'border-gray-500/30 bg-gray-900/30'
                                    : 'border-red-500/30 bg-red-950/20'
                        }`}
                    >
                        <input
                            type="checkbox"
                            checked={Boolean(r.valid && checked[r.key])}
                            disabled={!r.valid}
                            onChange={e => setChecked(prev => ({ ...prev, [r.key]: e.target.checked }))}
                            className="accent-amber-500 mt-0.5"
                        />
                        <div className="space-y-1.5 flex-1">
                            <div className="flex flex-wrap items-center justify-between gap-2">
                                <div className="flex flex-wrap items-center gap-2">
                                    <span className="text-sm font-medium text-amber-100">
                                        {r.song ? r.song.title : `Unknown song #${r.item.songId}`}
                                    </span>
                                    {r.item.label && (
                                        <span className="px-2 py-0.5 rounded bg-amber-500/15 text-amber-200 border border-amber-500/30">
                                            {r.item.label}
                                        </span>
                                    )}
                                </div>
                                <span className={`text-[11px] font-medium ${
                                    r.valid ? 'text-emerald-300' : r.skippedExisting ? 'text-gray-400' : 'text-red-300'
                                }`}>
                                    {r.valid ? 'Will create' : r.skippedExisting ? 'Skipped (has config)' : 'Invalid'}
                                </span>
                            </div>

                            <div className="flex flex-wrap gap-2 items-center">
                                {r.resolvedStyle ? (
                                    <span className="px-2 py-0.5 rounded bg-emerald-500/15 text-emerald-200 border border-emerald-500/30">
                                        Style: {r.resolvedStyle.slotNumber ? `#${r.resolvedStyle.slotNumber} ` : ''}{r.resolvedStyle.name}
                                        {r.resolvedStyle.timeSig ? ` (${r.resolvedStyle.timeSig})` : ''}
                                        {r.resolvedStyle.defaultBpm ? ` · ${r.resolvedStyle.defaultBpm} BPM` : ''}
                                    </span>
                                ) : (
                                    <span className="px-2 py-0.5 rounded bg-red-500/15 text-red-300 border border-red-500/30">
                                        Style not found: {r.item.keyboardStyleId ?? '—'} / {r.item.styleName || '—'}
                                    </span>
                                )}
                                {r.item.otsSlot != null && (
                                    <span className={`px-2 py-0.5 rounded border ${
                                        r.otsInvalid
                                            ? 'bg-red-500/15 text-red-300 border-red-500/30'
                                            : 'bg-white/5 text-amber-200 border-amber-900/30'
                                    }`}>
                                        OTS {r.item.otsSlot}
                                    </span>
                                )}
                                {r.item.tempo && (
                                    <span className="px-2 py-0.5 rounded bg-white/5 text-gray-300 border border-white/10">
                                        Tempo: {r.item.tempo}
                                    </span>
                                )}
                            </div>

                            {r.resolvedVoices.length > 0 && (
                                <div className="flex flex-wrap gap-1.5">
                                    {r.resolvedVoices.map((v, vi) => (
                                        <span
                                            key={vi}
                                            className={`px-2 py-0.5 rounded border ${
                                                v.matched
                                                    ? 'bg-sky-500/15 text-sky-200 border-sky-500/30'
                                                    : 'bg-amber-500/15 text-amber-200 border-amber-500/40'
                                            }`}
                                        >
                                            {v.part ? `${v.part}: ` : ''}{v.matched ? v.matched.name : `${v.voiceName} (unmatched)`}
                                        </span>
                                    ))}
                                </div>
                            )}

                            {r.item.notes && <p className="text-gray-300">Notes: {r.item.notes}</p>}
                            {r.item.reason && <p className="text-gray-400 italic">{r.item.reason}</p>}
                        </div>
                    </label>
                ))}
            </div>

            <div className="flex justify-end pt-2">
                <button
                    type="button"
                    disabled={applying || selectedCount === 0}
                    onClick={handleApply}
                    className="btn-primary text-sm disabled:opacity-50"
                >
                    {applying ? 'Applying...' : `Apply Approved Changes (${selectedCount})`}
                </button>
            </div>
        </div>
    )
}

function AiPreviewPanel({
    mode,
    parsed,
    songsById,
    existingTags,
    keyboardId,
    styles,
    voices,
    songIdsWithConfig,
    onlyIfEmpty,
    fieldOnlyIfEmpty,
    skipExisting,
    applying,
    onApply
}) {
    if (!parsed) return null

    if (mode === 'METADATA') {
        return (
            <MetadataPreview
                parsed={parsed}
                songsById={songsById}
                onlyIfEmpty={onlyIfEmpty}
                fieldOnlyIfEmpty={fieldOnlyIfEmpty}
                applying={applying}
                onApply={onApply}
            />
        )
    }

    if (mode === 'TAG_CLEANUP') {
        return (
            <TagCleanupPreview
                parsed={parsed}
                songsById={songsById}
                existingTags={existingTags}
                applying={applying}
                onApply={onApply}
            />
        )
    }

    if (mode === 'ARRANGER_CONFIG') {
        return (
            <ArrangerConfigPreview
                parsed={parsed}
                keyboardId={keyboardId}
                songsById={songsById}
                styles={styles}
                voices={voices}
                songIdsWithConfig={songIdsWithConfig}
                skipExisting={skipExisting}
                applying={applying}
                onApply={onApply}
            />
        )
    }

    return null
}

export default AiPreviewPanel
