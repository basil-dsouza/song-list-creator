import { useState, useEffect, useRef } from 'react'
import apiClient from '../api/client'

function TagChipInput({ tags = [], onChange, inputId }) {
    const [libraryTags, setLibraryTags] = useState([])
    const [inputValue, setInputValue] = useState('')
    const [isOpen, setIsOpen] = useState(false)
    const containerRef = useRef(null)

    useEffect(() => {
        let cancelled = false
        apiClient.get('/api/songs/tags')
            .then(res => {
                if (!cancelled && Array.isArray(res.data)) {
                    setLibraryTags(res.data)
                }
            })
            .catch(err => console.error('Failed to fetch library tags:', err))
        return () => { cancelled = true }
    }, [])

    useEffect(() => {
        const handleClickOutside = (e) => {
            if (containerRef.current && !containerRef.current.contains(e.target)) {
                setIsOpen(false)
            }
        }
        document.addEventListener('mousedown', handleClickOutside)
        return () => document.removeEventListener('mousedown', handleClickOutside)
    }, [])

    const normalizeText = (raw) => raw.trim().replace(/\s+/g, ' ')

    const addTag = (rawValue) => {
        const normalized = normalizeText(rawValue)
        if (!normalized) return

        const lower = normalized.toLowerCase()
        if (tags.some(t => t.toLowerCase() === lower)) {
            setInputValue('')
            return
        }

        const existingCanonical = libraryTags.find(t => t.name.toLowerCase() === lower)
        const finalTag = existingCanonical ? existingCanonical.name : normalized
        onChange([...tags, finalTag])
        setInputValue('')
        setIsOpen(false)
    }

    const removeTag = (tagToRemove) => {
        onChange(tags.filter(t => t !== tagToRemove))
    }

    const handleKeyDown = (e) => {
        if (e.key === 'Enter' || e.key === ',') {
            e.preventDefault()
            if (inputValue.trim()) {
                addTag(inputValue)
            }
        } else if (e.key === 'Backspace' && inputValue === '' && tags.length > 0) {
            onChange(tags.slice(0, -1))
        } else if (e.key === 'Escape') {
            setIsOpen(false)
        }
    }

    const trimmedInput = normalizeText(inputValue)
    const lowerInput = trimmedInput.toLowerCase()
    const currentLowerSet = new Set(tags.map(t => t.toLowerCase()))

    const suggestions = libraryTags
        .filter(item => !currentLowerSet.has(item.name.toLowerCase()))
        .filter(item => !lowerInput || item.name.toLowerCase().includes(lowerInput))
        .slice(0, 12)

    const exactLibraryMatch = libraryTags.some(item => item.name.toLowerCase() === lowerInput)
    const alreadyAdded = currentLowerSet.has(lowerInput)
    const showCreateOption = trimmedInput && !exactLibraryMatch && !alreadyAdded

    return (
        <div ref={containerRef} className="relative">
            <div
                className="input-field p-2! flex flex-wrap gap-1.5 items-center min-h-[42px] cursor-text"
                onClick={() => containerRef.current?.querySelector('input')?.focus()}
            >
                {tags.map(tag => (
                    <span
                        key={tag}
                        className="inline-flex items-center gap-1 text-xs bg-amber-500/20 text-amber-200 border border-amber-500/30 px-2 py-0.5 rounded-full"
                    >
                        <span>{tag}</span>
                        <button
                            type="button"
                            onClick={(e) => { e.stopPropagation(); removeTag(tag) }}
                            className="text-amber-300/70 hover:text-amber-100 leading-none"
                            aria-label={`Remove tag ${tag}`}
                        >
                            ×
                        </button>
                    </span>
                ))}
                <input
                    id={inputId}
                    type="text"
                    value={inputValue}
                    onFocus={() => setIsOpen(true)}
                    onChange={(e) => { setInputValue(e.target.value); setIsOpen(true) }}
                    onKeyDown={handleKeyDown}
                    placeholder={tags.length === 0 ? 'Type a tag (e.g. Christmas, Movie) and press Enter...' : 'Add tag...'}
                    className="bg-transparent outline-none text-sm text-white flex-1 min-w-[140px] py-0.5"
                />
            </div>

            {isOpen && (suggestions.length > 0 || showCreateOption) && (
                <div className="absolute left-0 right-0 mt-1 bg-navy-900 border border-amber-900/40 rounded-lg shadow-xl z-20 max-h-48 overflow-y-auto custom-scrollbar">
                    {suggestions.map(item => (
                        <button
                            key={item.name}
                            type="button"
                            onMouseDown={(e) => { e.preventDefault(); addTag(item.name) }}
                            className="w-full text-left px-3 py-2 text-xs sm:text-sm hover:bg-amber-500/15 flex justify-between items-center text-gray-200 transition-colors"
                        >
                            <span>{item.name}</span>
                            <span className="text-[11px] font-mono text-gray-500">{item.count}</span>
                        </button>
                    ))}
                    {showCreateOption && (
                        <button
                            type="button"
                            onMouseDown={(e) => { e.preventDefault(); addTag(trimmedInput) }}
                            className="w-full text-left px-3 py-2 text-xs sm:text-sm hover:bg-amber-500/20 text-amber-300 border-t border-amber-900/20 transition-colors"
                        >
                            Create &ldquo;{trimmedInput}&rdquo;
                        </button>
                    )}
                </div>
            )}
        </div>
    )
}

export default TagChipInput
