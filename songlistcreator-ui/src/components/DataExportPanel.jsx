import { useState } from 'react'
import apiClient from '../api/client'

function extractFilename(headers, fallback) {
    const disposition = headers?.['content-disposition'] || ''
    const match = disposition.match(/filename="([^"]+)"/)
    return match ? match[1] : fallback
}

function triggerBlobDownload(blob, filename) {
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = filename
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(url)
}

function DataExportPanel() {
    const [exporting, setExporting] = useState({ songs: false, setlists: false })
    const [statusMsg, setStatusMsg] = useState(null)

    const today = new Date().toISOString().slice(0, 10)

    const handleExport = async (type, endpoint, fallbackFilename) => {
        setExporting(prev => ({ ...prev, [type]: true }))
        setStatusMsg(null)
        try {
            const res = await apiClient.get(endpoint, { responseType: 'blob' })
            const filename = extractFilename(res.headers, fallbackFilename)
            triggerBlobDownload(res.data, filename)
            setStatusMsg({ type: 'success', text: `Downloaded ${filename}` })
        } catch (err) {
            console.error(`Failed to export ${type}:`, err)
            setStatusMsg({
                type: 'error',
                text: `Failed to export ${type === 'songs' ? 'songs' : 'set lists'}. Please try again.`
            })
        } finally {
            setExporting(prev => ({ ...prev, [type]: false }))
        }
    }

    return (
        <div className="space-y-6">
            <div>
                <h3 className="text-lg font-heading font-bold text-amber-200">Backups / JSON Export</h3>
                <p className="text-xs text-gray-400 mt-1">
                    Download full pretty-printed JSON backups of the shared library. Songs and set lists are exported as separate files so song lyrics are not duplicated.
                </p>
            </div>

            {statusMsg && (
                <div
                    role={statusMsg.type === 'error' ? 'alert' : 'status'}
                    className={`flex items-center justify-between gap-3 p-3 rounded-lg text-xs border ${
                        statusMsg.type === 'success'
                            ? 'bg-green-500/15 text-green-200 border-green-500/30'
                            : 'bg-red-500/15 text-red-200 border-red-500/30'
                    }`}
                >
                    <span>{statusMsg.text}</span>
                    <button
                        type="button"
                        onClick={() => setStatusMsg(null)}
                        className="opacity-70 hover:opacity-100"
                        aria-label="Dismiss message"
                    >
                        Dismiss
                    </button>
                </div>
            )}

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div className="glass-panel p-5! flex flex-col justify-between gap-4">
                    <div className="space-y-2">
                        <h4 className="text-base font-heading font-bold text-amber-100">Songs Library</h4>
                        <p className="text-xs text-gray-400 leading-relaxed">
                            Exports all songs with lyrics, chords, key, tempo, time signature, tags, reference URL, and audit fields wrapped with backup metadata.
                        </p>
                    </div>
                    <button
                        type="button"
                        disabled={exporting.songs}
                        onClick={() => handleExport('songs', '/api/admin/export/songs', `songs-export-${today}.json`)}
                        className="btn-primary text-sm w-full sm:w-auto self-start disabled:opacity-50"
                    >
                        {exporting.songs ? 'Exporting...' : 'Export All Songs (JSON)'}
                    </button>
                </div>

                <div className="glass-panel p-5! flex flex-col justify-between gap-4">
                    <div className="space-y-2">
                        <h4 className="text-base font-heading font-bold text-amber-100">Set Lists</h4>
                        <p className="text-xs text-gray-400 leading-relaxed">
                            Exports persisted set list structure and song references only (<code className="text-amber-300">songId</code>, <code className="text-amber-300">transposition</code>, arranger config IDs) — no embedded song contents or lyrics.
                        </p>
                    </div>
                    <button
                        type="button"
                        disabled={exporting.setlists}
                        onClick={() => handleExport('setlists', '/api/admin/export/setlists', `setlists-export-${today}.json`)}
                        className="btn-primary text-sm w-full sm:w-auto self-start disabled:opacity-50"
                    >
                        {exporting.setlists ? 'Exporting...' : 'Export All Set Lists (JSON)'}
                    </button>
                </div>
            </div>
        </div>
    )
}

export default DataExportPanel
