function KeyboardBar({
    keyboards,
    selectedKeyboardId,
    selectedKeyboard,
    loading,
    showImport,
    onSelectKeyboard,
    onCreateKeyboard,
    onEditKeyboard,
    onExportJson,
    onDeleteKeyboard,
    onToggleImport
}) {
    return (
        <div className="glass-panel p-4! space-y-4">
            <div className="flex flex-col md:flex-row md:items-end justify-between gap-3">
                <div className="flex-1">
                    <label htmlFor="arranger-active-keyboard" className="block text-xs text-amber-200/70 mb-1">Active Keyboard</label>
                    <select
                        id="arranger-active-keyboard"
                        value={selectedKeyboardId}
                        onChange={(e) => onSelectKeyboard(e.target.value)}
                        className="input-field text-sm"
                        disabled={loading}
                    >
                        {keyboards.length === 0 && <option value="">No keyboards yet</option>}
                        {keyboards.map(({ keyboard, styleCount, voiceCount }) => (
                            <option key={keyboard.id} value={keyboard.id}>
                                {keyboard.manufacturer ? `${keyboard.manufacturer} ` : ''}{keyboard.model} ({styleCount} styles, {voiceCount} voices)
                            </option>
                        ))}
                    </select>
                </div>

                <div className="flex flex-wrap gap-2">
                    <button type="button" onClick={onCreateKeyboard} className="btn-primary text-xs sm:text-sm">
                        + New Keyboard
                    </button>
                    {selectedKeyboard && (
                        <>
                            <button type="button" onClick={onEditKeyboard} className="btn-secondary text-xs sm:text-sm">
                                Edit Keyboard
                            </button>
                            <button type="button" onClick={onExportJson} className="btn-secondary text-xs sm:text-sm">
                                Export JSON
                            </button>
                            <button
                                type="button"
                                onClick={onDeleteKeyboard}
                                className="px-3 py-2 rounded-lg text-xs sm:text-sm bg-red-900/30 hover:bg-red-900/50 text-red-300 border border-red-500/20 transition-colors"
                            >
                                Delete
                            </button>
                        </>
                    )}
                    <button
                        type="button"
                        onClick={onToggleImport}
                        className="px-3 py-2 rounded-lg text-xs sm:text-sm bg-amber-600/20 hover:bg-amber-600/30 text-amber-300 border border-amber-500/30 transition-colors"
                    >
                        {showImport ? 'Hide JSON Import' : 'Bulk JSON Import'}
                    </button>
                </div>
            </div>
        </div>
    )
}

export default KeyboardBar
