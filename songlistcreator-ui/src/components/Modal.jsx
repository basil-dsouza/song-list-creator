import { useEffect, useRef } from 'react'

const FOCUSABLE_SELECTOR = [
    'a[href]',
    'button:not([disabled])',
    'input:not([disabled])',
    'select:not([disabled])',
    'textarea:not([disabled])',
    '[tabindex]:not([tabindex="-1"])'
].join(',')

function Modal({
    onClose,
    labelledBy,
    maxWidthClass = 'max-w-md',
    alignClass = 'items-center',
    overlayClass = 'p-4',
    panelClassName = '',
    children
}) {
    const dialogRef = useRef(null)
    const onCloseRef = useRef(onClose)

    useEffect(() => {
        onCloseRef.current = onClose
    }, [onClose])

    useEffect(() => {
        const previouslyFocused = document.activeElement
        const dialogEl = dialogRef.current
        if (dialogEl) {
            const firstFocusable = dialogEl.querySelector(FOCUSABLE_SELECTOR)
            if (firstFocusable instanceof HTMLElement) {
                firstFocusable.focus()
            } else {
                dialogEl.focus()
            }
        }

        const handleKeyDown = (e) => {
            if (e.key === 'Escape') {
                e.stopPropagation()
                onCloseRef.current?.()
                return
            }
            if (e.key === 'Tab' && dialogEl) {
                const focusables = Array.from(dialogEl.querySelectorAll(FOCUSABLE_SELECTOR))
                    .filter(el => el instanceof HTMLElement && el.offsetParent !== null)
                if (focusables.length === 0) {
                    e.preventDefault()
                    return
                }
                const first = focusables[0]
                const last = focusables[focusables.length - 1]
                if (e.shiftKey) {
                    if (document.activeElement === first || !dialogEl.contains(document.activeElement)) {
                        e.preventDefault()
                        last.focus()
                    }
                } else if (document.activeElement === last || !dialogEl.contains(document.activeElement)) {
                    e.preventDefault()
                    first.focus()
                }
            }
        }

        document.addEventListener('keydown', handleKeyDown)
        return () => {
            document.removeEventListener('keydown', handleKeyDown)
            if (previouslyFocused instanceof HTMLElement && document.contains(previouslyFocused)) {
                previouslyFocused.focus()
            }
        }
    }, [])

    return (
        <div
            className={`fixed inset-0 z-50 bg-black/80 backdrop-blur-sm flex justify-center ${alignClass} ${overlayClass}`}
            onMouseDown={(e) => {
                if (e.target === e.currentTarget) {
                    onClose?.()
                }
            }}
        >
            <div
                ref={dialogRef}
                role="dialog"
                aria-modal="true"
                aria-labelledby={labelledBy}
                tabIndex={-1}
                className={`bg-navy-900 border border-amber-900/30 rounded-xl shadow-2xl w-full ${maxWidthClass} outline-none ${panelClassName}`}
            >
                {children}
            </div>
        </div>
    )
}

export default Modal
