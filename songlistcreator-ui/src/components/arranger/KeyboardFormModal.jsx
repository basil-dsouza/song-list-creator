import { useId, useState } from 'react'
import Modal from '../Modal'

const STYLE_SECTION_PRESETS = [
    'Main A', 'Main B', 'Main C', 'Main D',
    'Intro', 'Intro 1', 'Intro 2', 'Intro 3',
    'Ending', 'Ending 1', 'Ending 2', 'Ending 3',
    'Break', 'Auto Fill'
]

const VOICE_PART_PRESETS = ['R1', 'R2', 'R3', 'Left']

function ChipSelector({ label, inputId, presets, selected = [], placeholder, onChange }) {
    const [customText, setCustomText] = useState('')
    const selectedLower = new Set(selected.map(s => s.toLowerCase()))
    const presetLower = new Set(presets.map(p => p.toLowerCase()))
    const customSelected = selected.filter(item => !presetLower.has(item.toLowerCase()))

    const toggleItem = (item) => {
        if (selectedLower.has(item.toLowerCase())) {
            onChange(selected.filter(s => s.toLowerCase() !== item.toLowerCase()))
        } else {
            onChange([...selected, item])
        }
    }

    const addCustom = () => {
        const trimmed = customText.trim()
        if (!trimmed) return
        if (!selectedLower.has(trimmed.toLowerCase())) {
            onChange([...selected, trimmed])
        }
        setCustomText('')
    }

    return (
        <div className="space-y-2">
            <label htmlFor={inputId} className="block text-xs text-amber-200/70">{label}</label>
            <div className="flex flex-wrap gap-1.5">
                {presets.map(preset => {
                    const active = selectedLower.has(preset.toLowerCase())
                    return (
                        <button
                            key={preset}
                            type="button"
                            onClick={() => toggleItem(preset)}
                            aria-pressed={active}
                            className={`px-2 py-1 rounded text-[11px] font-medium border transition-colors ${
                                active
                                    ? 'bg-amber-500/25 text-amber-200 border-amber-400/60'
                                    : 'bg-white/5 text-gray-400 border-amber-900/25 hover:text-amber-200 hover:bg-white/10'
                            }`}
                        >
                            {preset}
                        </button>
                    )
                })}
                {customSelected.map(item => (
                    <span
                        key={item}
                        className="inline-flex items-center gap-1 px-2 py-1 rounded text-[11px] font-medium bg-amber-500/25 text-amber-200 border border-amber-400/60"
                    >
                        <span>{item}</span>
                        <button
                            type="button"
                            onClick={() => toggleItem(item)}
                            aria-label={`Remove ${item}`}
                            className="text-amber-300/80 hover:text-amber-100 leading-none"
                        >
                            ×
                        </button>
                    </span>
                ))}
            </div>
            <div className="flex gap-2">
                <input
                    id={inputId}
                    type="text"
                    value={customText}
                    onChange={(e) => setCustomText(e.target.value)}
                    onKeyDown={(e) => {
                        if (e.key === 'Enter') {
                            e.preventDefault()
                            addCustom()
                        }
                    }}
                    className="input-field text-xs py-1.5! flex-1"
                    placeholder={placeholder}
                />
                <button
                    type="button"
                    onClick={addCustom}
                    className="btn-secondary text-xs py-1.5! px-3! shrink-0"
                >
                    Add
                </button>
            </div>
        </div>
    )
}

function KeyboardFormModal({ mode, form, error, onChange, onSubmit, onClose }) {
    const titleId = useId()

    return (
        <Modal
            onClose={onClose}
            labelledBy={titleId}
            maxWidthClass="max-w-lg"
            panelClassName="p-6 max-h-[90vh] overflow-y-auto custom-scrollbar"
        >
            <form onSubmit={onSubmit} className="space-y-4 text-left">
                <h3 id={titleId} className="text-xl font-heading font-bold text-amber-50">
                    {mode === 'create' ? 'New Keyboard' : 'Edit Keyboard'}
                </h3>
                {error && (
                    <div className="p-2.5 rounded-lg bg-red-500/15 border border-red-500/30 text-red-200 text-xs" role="alert">
                        {error}
                    </div>
                )}
                <div className="space-y-3">
                    <div>
                        <label htmlFor="kb-model" className="block text-xs text-amber-200/70 mb-1">Model *</label>
                        <input id="kb-model" required value={form.model} onChange={(e) => onChange({ ...form, model: e.target.value })} className="input-field text-sm" placeholder="e.g. PSR-E583" />
                    </div>
                    <div className="grid grid-cols-2 gap-3">
                        <div>
                            <label htmlFor="kb-manufacturer" className="block text-xs text-amber-200/70 mb-1">Manufacturer</label>
                            <input id="kb-manufacturer" value={form.manufacturer} onChange={(e) => onChange({ ...form, manufacturer: e.target.value })} className="input-field text-sm" placeholder="Yamaha" />
                        </div>
                        <div>
                            <label htmlFor="kb-series" className="block text-xs text-amber-200/70 mb-1">Series</label>
                            <input id="kb-series" value={form.series} onChange={(e) => onChange({ ...form, series: e.target.value })} className="input-field text-sm" placeholder="PSR-E" />
                        </div>
                    </div>
                    <div>
                        <label htmlFor="kb-ref-url" className="block text-xs text-amber-200/70 mb-1">Reference URL</label>
                        <input id="kb-ref-url" type="url" value={form.referenceUrl} onChange={(e) => onChange({ ...form, referenceUrl: e.target.value })} className="input-field text-sm" placeholder="https://..." />
                    </div>
                    <div>
                        <label htmlFor="kb-notes" className="block text-xs text-amber-200/70 mb-1">Notes</label>
                        <textarea id="kb-notes" rows={2} value={form.notes} onChange={(e) => onChange({ ...form, notes: e.target.value })} className="input-field text-sm" />
                    </div>
                </div>

                {/* Hardware Capabilities */}
                <div className="pt-3 border-t border-amber-900/25 space-y-4">
                    <div>
                        <h4 className="text-sm font-heading font-bold text-amber-200">Hardware Capabilities</h4>
                        <p className="text-[11px] text-gray-400">Used by the AI prompt generator and Song Config forms so suggestions stay within what this keyboard supports.</p>
                    </div>

                    <div>
                        <label htmlFor="kb-ots-count" className="block text-xs text-amber-200/70 mb-1">OTS Slots Count</label>
                        <select
                            id="kb-ots-count"
                            value={form.otsCount}
                            onChange={(e) => onChange({ ...form, otsCount: e.target.value })}
                            className="input-field text-sm"
                        >
                            <option value="">Default (4)</option>
                            <option value="0">0 (No OTS)</option>
                            <option value="1">1</option>
                            <option value="2">2</option>
                            <option value="3">3</option>
                            <option value="4">4</option>
                        </select>
                    </div>

                    <ChipSelector
                        label="Style Sections"
                        inputId="kb-style-sections-custom"
                        presets={STYLE_SECTION_PRESETS}
                        selected={form.styleSections || []}
                        placeholder="Add custom section (e.g. Fill In AB)..."
                        onChange={(next) => onChange({ ...form, styleSections: next })}
                    />

                    <ChipSelector
                        label="Supported Voice Parts"
                        inputId="kb-voice-parts-custom"
                        presets={VOICE_PART_PRESETS}
                        selected={form.voiceParts || []}
                        placeholder="Add custom part (e.g. Solo, Split)..."
                        onChange={(next) => onChange({ ...form, voiceParts: next })}
                    />
                </div>

                <div className="flex justify-end gap-2 pt-2">
                    <button type="button" onClick={onClose} className="px-4 py-2 text-sm text-gray-400 hover:text-white">Cancel</button>
                    <button type="submit" className="btn-primary text-sm">Save</button>
                </div>
            </form>
        </Modal>
    )
}

export default KeyboardFormModal
