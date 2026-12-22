import { useId } from 'react'
import Modal from '../Modal'

function VoiceFormModal({ mode, form, error, onChange, onSubmit, onClose }) {
    const titleId = useId()

    return (
        <Modal onClose={onClose} labelledBy={titleId} maxWidthClass="max-w-lg" panelClassName="p-6">
            <form onSubmit={onSubmit} className="space-y-4 text-left">
                <h3 id={titleId} className="text-xl font-heading font-bold text-amber-50">
                    {mode === 'create' ? 'Add Voice' : 'Edit Voice'}
                </h3>
                {error && (
                    <div className="p-2.5 rounded-lg bg-red-500/15 border border-red-500/30 text-red-200 text-xs" role="alert">
                        {error}
                    </div>
                )}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    <div>
                        <label htmlFor="vc-name" className="block text-xs text-amber-200/70 mb-1">Name *</label>
                        <input id="vc-name" required value={form.name} onChange={(e) => onChange({ ...form, name: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="vc-bank" className="block text-xs text-amber-200/70 mb-1">Bank Category *</label>
                        <input id="vc-bank" required value={form.bankCategory} onChange={(e) => onChange({ ...form, bankCategory: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="vc-slot" className="block text-xs text-amber-200/70 mb-1">Slot #</label>
                        <input id="vc-slot" type="number" min="1" value={form.slotNumber} onChange={(e) => onChange({ ...form, slotNumber: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div>
                        <label htmlFor="vc-page" className="block text-xs text-amber-200/70 mb-1">Bank Page</label>
                        <input id="vc-page" type="number" value={form.bankPage} onChange={(e) => onChange({ ...form, bankPage: e.target.value })} className="input-field text-sm" />
                    </div>
                    <div className="sm:col-span-2">
                        <label htmlFor="vc-type" className="block text-xs text-amber-200/70 mb-1">Voice Type</label>
                        <input id="vc-type" value={form.voiceType} onChange={(e) => onChange({ ...form, voiceType: e.target.value })} className="input-field text-sm" placeholder="Regular, Sweet!, Cool!, Live!" />
                    </div>
                </div>
                <div>
                    <label htmlFor="vc-tags" className="block text-xs text-amber-200/70 mb-1">Tags (comma separated)</label>
                    <input id="vc-tags" value={form.tags} onChange={(e) => onChange({ ...form, tags: e.target.value })} className="input-field text-sm" placeholder="warm, ballad, solo" />
                </div>
                <div>
                    <label htmlFor="vc-notes" className="block text-xs text-amber-200/70 mb-1">Notes</label>
                    <textarea id="vc-notes" rows={2} value={form.notes} onChange={(e) => onChange({ ...form, notes: e.target.value })} className="input-field text-sm" />
                </div>
                <div className="flex justify-end gap-2 pt-2">
                    <button type="button" onClick={onClose} className="px-4 py-2 text-sm text-gray-400 hover:text-white">Cancel</button>
                    <button type="submit" className="btn-primary text-sm">Save Voice</button>
                </div>
            </form>
        </Modal>
    )
}

export default VoiceFormModal
