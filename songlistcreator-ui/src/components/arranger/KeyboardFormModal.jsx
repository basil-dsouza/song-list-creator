import { useId } from 'react'
import Modal from '../Modal'

function KeyboardFormModal({ mode, form, error, onChange, onSubmit, onClose }) {
    const titleId = useId()

    return (
        <Modal onClose={onClose} labelledBy={titleId} maxWidthClass="max-w-md" panelClassName="p-6">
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
                <div className="flex justify-end gap-2 pt-2">
                    <button type="button" onClick={onClose} className="px-4 py-2 text-sm text-gray-400 hover:text-white">Cancel</button>
                    <button type="submit" className="btn-primary text-sm">Save</button>
                </div>
            </form>
        </Modal>
    )
}

export default KeyboardFormModal
