import { useId, useRef } from 'react'
import Modal from '../Modal'

function StyleFormModal({ mode, form, error, onChange, onSubmit, onClose }) {
    const titleId = useId()
    const nextRowKeyRef = useRef(1)

    const addOtsRow = () => {
        onChange({
            ...form,
            otsEntries: [...form.otsEntries, { _key: `ots-${nextRowKeyRef.current++}`, slot: 1, part: 'R1', voiceName: '' }]
        })
    }

    const updateOtsRow = (idx, patch) => {
        const next = [...form.otsEntries]
        next[idx] = { ...next[idx], ...patch }
        onChange({ ...form, otsEntries: next })
    }

    const removeOtsRow = (idx) => {
        onChange({
            ...form,
            otsEntries: form.otsEntries.filter((_, i) => i !== idx)
        })
    }

    return (
        <Modal
            onClose={onClose}
            labelledBy={titleId}
            maxWidthClass="max-w-2xl"
            panelClassName="p-6 max-h-[90vh] overflow-y-auto custom-scrollbar"
        >
            <form onSubmit={onSubmit} className="space-y-4 text-left">
                <h3 id={titleId} className="text-xl font-heading font-bold text-amber-50">
                    {mode === 'create' ? 'Add Style' : 'Edit Style'}
                </h3>
                {error && (
                    <div className="p-2.5 rounded-lg bg-red-500/15 border border-red-500/30 text-red-200 text-xs" role="alert">
                        {error}
                    </div>
                )}
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                    <div>
                        <label htmlFor="st-name" className="block text-xs text-amber-200/70 mb-1">Name *</label>
                        <input id="st-name" required value={form.name} onChange={(e) => onChange({ ...form, name: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="st-bank" className="block text-xs text-amber-200/70 mb-1">Bank Category *</label>
                        <input id="st-bank" required value={form.bankCategory} onChange={(e) => onChange({ ...form, bankCategory: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="st-genre" className="block text-xs text-amber-200/70 mb-1">Genre *</label>
                        <input id="st-genre" required value={form.genre} onChange={(e) => onChange({ ...form, genre: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="st-slot" className="block text-xs text-amber-200/70 mb-1">Slot #</label>
                        <input id="st-slot" type="number" min="1" value={form.slotNumber} onChange={(e) => onChange({ ...form, slotNumber: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="st-page" className="block text-xs text-amber-200/70 mb-1">Bank Page</label>
                        <input id="st-page" type="number" value={form.bankPage} onChange={(e) => onChange({ ...form, bankPage: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="st-class" className="block text-xs text-amber-200/70 mb-1">Style Class</label>
                        <input id="st-class" value={form.styleClass} onChange={(e) => onChange({ ...form, styleClass: e.target.value })} className="input-field text-sm" placeholder="Standard, Pro, Session" />
                    </div>
                    <div>
                        <label htmlFor="st-subgenre" className="block text-xs text-amber-200/70 mb-1">Sub-Genre</label>
                        <input id="st-subgenre" value={form.subGenre} onChange={(e) => onChange({ ...form, subGenre: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="st-timesig" className="block text-xs text-amber-200/70 mb-1">Time Sig</label>
                        <input id="st-timesig" value={form.timeSig} onChange={(e) => onChange({ ...form, timeSig: e.target.value })} className="input-field text-sm" placeholder="4/4" />
                    </div>
                    <div>
                        <label htmlFor="st-feel" className="block text-xs text-amber-200/70 mb-1">Feel</label>
                        <input id="st-feel" value={form.feel} onChange={(e) => onChange({ ...form, feel: e.target.value })} className="input-field text-sm" placeholder="straight, swing" />
                    </div>
                    <div>
                        <label htmlFor="st-bpm" className="block text-xs text-amber-200/70 mb-1">Default BPM</label>
                        <input id="st-bpm" type="number" min="1" value={form.defaultBpm} onChange={(e) => onChange({ ...form, defaultBpm: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="st-bpm-min" className="block text-xs text-amber-200/70 mb-1">BPM Min</label>
                        <input id="st-bpm-min" type="number" min="1" value={form.bpmMin} onChange={(e) => onChange({ ...form, bpmMin: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="st-bpm-max" className="block text-xs text-amber-200/70 mb-1">BPM Max</label>
                        <input id="st-bpm-max" type="number" min="1" value={form.bpmMax} onChange={(e) => onChange({ ...form, bpmMax: e.target.value })} className="input-field text-sm" />
                    </div>
                </div>

                <div>
                    <label htmlFor="st-tags" className="block text-xs text-amber-200/70 mb-1">Energy Tags (comma separated)</label>
                    <input id="st-tags" value={form.energyTags} onChange={(e) => onChange({ ...form, energyTags: e.target.value })} className="input-field text-sm" placeholder="upbeat, bouncy" />
                </div>

                <div>
                    <label htmlFor="st-notes" className="block text-xs text-amber-200/70 mb-1">Notes</label>
                    <textarea id="st-notes" rows={2} value={form.notes} onChange={(e) => onChange({ ...form, notes: e.target.value })} className="input-field text-sm" />
                </div>

                <div className="space-y-2">
                    <div className="flex justify-between items-center">
                        <span className="block text-xs text-amber-200/70">OTS Entries</span>
                        <button type="button" onClick={addOtsRow} className="text-xs text-amber-400 hover:text-amber-300">
                            + Add OTS Row
                        </button>
                    </div>
                    {form.otsEntries.map((row, idx) => (
                        <div key={row._key || `ots-init-${idx}`} className="flex gap-2 items-center">
                            <select
                                value={row.slot}
                                onChange={(e) => updateOtsRow(idx, { slot: Number(e.target.value) })}
                                aria-label="OTS slot"
                                className="input-field text-xs w-24 !p-2"
                            >
                                <option value={1}>OTS 1</option>
                                <option value={2}>OTS 2</option>
                                <option value={3}>OTS 3</option>
                                <option value={4}>OTS 4</option>
                            </select>
                            <input
                                value={row.part}
                                onChange={(e) => updateOtsRow(idx, { part: e.target.value })}
                                aria-label="OTS part"
                                className="input-field text-xs w-20 !p-2"
                                placeholder="R1"
                            />
                            <input
                                value={row.voiceName}
                                onChange={(e) => updateOtsRow(idx, { voiceName: e.target.value, voiceId: null })}
                                aria-label="OTS voice name"
                                className="input-field text-xs flex-1 !p-2"
                                placeholder="Voice Name"
                            />
                            <button
                                type="button"
                                onClick={() => removeOtsRow(idx)}
                                aria-label="Remove OTS row"
                                className="text-red-400 hover:text-red-300 text-xs px-2"
                            >
                                ✕
                            </button>
                        </div>
                    ))}
                </div>

                <div className="flex justify-end gap-2 pt-2">
                    <button type="button" onClick={onClose} className="px-4 py-2 text-sm text-gray-400 hover:text-white">Cancel</button>
                    <button type="submit" className="btn-primary text-sm">Save Style</button>
                </div>
            </form>
        </Modal>
    )
}

export default StyleFormModal
