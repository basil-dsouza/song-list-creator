import { useId } from 'react'
import Modal from './Modal'

function ConfirmDialog({
    title = 'Confirm Action',
    message,
    confirmLabel = 'Confirm',
    cancelLabel = 'Cancel',
    destructive = false,
    onConfirm,
    onCancel
}) {
    const titleId = useId()

    return (
        <Modal
            onClose={onCancel}
            labelledBy={titleId}
            maxWidthClass="max-w-md"
            panelClassName="p-6 space-y-4 text-left"
        >
            <h3 id={titleId} className="text-lg font-heading font-bold text-amber-50">
                {title}
            </h3>
            <p className="text-sm text-gray-300 whitespace-pre-line">{message}</p>
            <div className="flex justify-end gap-2 pt-2">
                <button
                    type="button"
                    onClick={onCancel}
                    className="px-4 py-2 text-sm text-gray-300 hover:text-white bg-white/5 hover:bg-white/10 rounded-lg transition-colors"
                >
                    {cancelLabel}
                </button>
                <button
                    type="button"
                    onClick={onConfirm}
                    className={destructive
                        ? 'px-4 py-2 text-sm font-semibold rounded-lg bg-red-600 hover:bg-red-700 text-white transition-colors'
                        : 'btn-primary text-sm'}
                >
                    {confirmLabel}
                </button>
            </div>
        </Modal>
    )
}

export default ConfirmDialog
