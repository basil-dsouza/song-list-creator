function ZoomControls({ zoom, onChange, min = 60, max = 150, step = 10 }) {
    const canDecrease = zoom > min
    const canIncrease = zoom < max

    const handleDecrease = () => {
        if (canDecrease) onChange(Math.max(min, zoom - step))
    }

    const handleIncrease = () => {
        if (canIncrease) onChange(Math.min(max, zoom + step))
    }

    const handleReset = () => {
        onChange(100)
    }

    return (
        <div className="flex items-center gap-1 bg-white/5 border border-amber-900/20 rounded-lg p-0.5 shrink-0">
            <button
                type="button"
                onClick={handleDecrease}
                disabled={!canDecrease}
                aria-label="Decrease text size"
                title="Decrease text size"
                className="px-2 py-1 text-xs sm:text-sm font-medium rounded hover:bg-white/10 transition-colors disabled:opacity-35 disabled:cursor-not-allowed text-gray-200"
            >
                A−
            </button>
            <button
                type="button"
                onClick={handleReset}
                disabled={zoom === 100}
                aria-label="Reset text size to 100%"
                title={zoom === 100 ? 'Text size is 100%' : 'Reset text size to 100%'}
                className={`min-w-[3.25rem] px-1.5 py-1 text-xs font-mono tabular-nums rounded transition-colors ${
                    zoom === 100
                        ? 'text-gray-400 cursor-default'
                        : 'text-amber-300 hover:bg-white/10 cursor-pointer'
                }`}
            >
                {zoom}%
            </button>
            <button
                type="button"
                onClick={handleIncrease}
                disabled={!canIncrease}
                aria-label="Increase text size"
                title="Increase text size"
                className="px-2 py-1 text-xs sm:text-sm font-medium rounded hover:bg-white/10 transition-colors disabled:opacity-35 disabled:cursor-not-allowed text-gray-200"
            >
                A+
            </button>
        </div>
    )
}

export default ZoomControls
