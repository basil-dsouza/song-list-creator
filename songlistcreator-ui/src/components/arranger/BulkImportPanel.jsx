function BulkImportPanel({
    importJsonText,
    importPreview,
    importError,
    importMessage,
    importing,
    onChangeJsonText,
    onFileSelected,
    onPreview,
    onCommit
}) {
    return (
        <div className="glass-panel !p-4 sm:p-6 space-y-4 border-amber-500/30">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                <div>
                    <h3 className="text-lg font-heading font-bold text-amber-200">Bulk JSON Catalog Import</h3>
                    <p className="text-xs text-gray-400">Upload a JSON file (max 5 MB) or paste JSON matching the catalog schema. Upserts safely by slot number or (bankCategory, name).</p>
                </div>
                <label className="btn-secondary text-xs cursor-pointer self-start">
                    Choose .json File
                    <input type="file" accept=".json,application/json" onChange={onFileSelected} className="hidden" />
                </label>
            </div>

            <textarea
                value={importJsonText}
                onChange={(e) => onChangeJsonText(e.target.value)}
                rows={8}
                aria-label="Catalog JSON payload"
                className="input-field font-mono text-xs"
                placeholder='{"keyboard":{"manufacturer":"Yamaha","model":"PSR-E583"},"voices":[...],"styles":[...]}'
            />

            {importError && (
                <div className="p-3 rounded-lg bg-red-500/15 border border-red-500/30 text-red-200 text-xs" role="alert">
                    {importError}
                </div>
            )}

            {importMessage && (
                <div className="p-3 rounded-lg bg-green-500/15 border border-green-500/30 text-green-200 text-xs">
                    {importMessage}
                </div>
            )}

            {importPreview && (
                <div className="bg-navy-950/70 border border-amber-900/30 rounded-lg p-4 space-y-2 text-xs">
                    <div className="flex flex-wrap gap-3 font-mono">
                        <span className="text-amber-300">Keyboard ({importPreview.keyboardModel || '—'}): <strong>{importPreview.keyboardAction || 'ERROR'}</strong></span>
                        <span className="text-green-300">Voices: +{importPreview.voicesToCreate} / ~{importPreview.voicesToUpdate}</span>
                        <span className="text-blue-300">Styles: +{importPreview.stylesToCreate} / ~{importPreview.stylesToUpdate}</span>
                    </div>

                    {importPreview.errors?.length > 0 && (
                        <div className="text-red-300 space-y-1 pt-2 border-t border-red-500/20">
                            <p className="font-bold">Blocking Errors ({importPreview.errors.length}):</p>
                            <ul className="list-disc pl-5 space-y-0.5 max-h-36 overflow-y-auto">
                                {importPreview.errors.map((err, i) => <li key={`err-${i}-${err}`}>{err}</li>)}
                            </ul>
                        </div>
                    )}

                    {importPreview.warnings?.length > 0 && (
                        <div className="text-amber-300 space-y-1 pt-2 border-t border-amber-500/20">
                            <p className="font-bold">Warnings ({importPreview.warnings.length}):</p>
                            <ul className="list-disc pl-5 space-y-0.5 max-h-36 overflow-y-auto">
                                {importPreview.warnings.map((w, i) => <li key={`warn-${i}-${w}`}>{w}</li>)}
                            </ul>
                        </div>
                    )}
                </div>
            )}

            <div className="flex justify-end gap-2">
                <button
                    type="button"
                    onClick={onPreview}
                    disabled={!importJsonText.trim() || importing}
                    className="btn-secondary text-xs sm:text-sm disabled:opacity-50"
                >
                    {importing ? 'Working...' : 'Preview Import'}
                </button>
                <button
                    type="button"
                    onClick={onCommit}
                    disabled={!importJsonText.trim() || importing || (importPreview && !importPreview.valid)}
                    className="btn-primary text-xs sm:text-sm disabled:opacity-50"
                >
                    Confirm Import
                </button>
            </div>
        </div>
    )
}

export default BulkImportPanel
