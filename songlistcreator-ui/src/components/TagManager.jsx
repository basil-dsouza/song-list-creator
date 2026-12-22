import { useState, useEffect, useMemo, useDeferredValue } from 'react'
import apiClient from '../api/client'
import ConfirmDialog from './ConfirmDialog'

function TagManager() {
    const [tags, setTags] = useState([])
    const [loading, setLoading] = useState(true)
    const [searchText, setSearchText] = useState('')
    const deferredSearchText = useDeferredValue(searchText)
    const [sortBy, setSortBy] = useState('name') // 'name' | 'count'
    const [editingTag, setEditingTag] = useState(null) // original tag name
    const [newTagText, setNewTagText] = useState('')
    const [busy, setBusy] = useState(false)
    const [statusMsg, setStatusMsg] = useState(null)
    const [confirmState, setConfirmState] = useState(null)

    const refreshTags = async () => {
        try {
            const res = await apiClient.get('/api/songs/tags')
            setTags(res.data)
        } catch (err) {
            console.error('Failed to refresh tags:', err)
            setStatusMsg({ type: 'error', text: 'Failed to refresh tags.' })
        }
    }

    useEffect(() => {
        let cancelled = false
        apiClient.get('/api/songs/tags')
            .then(res => {
                if (!cancelled) setTags(res.data)
            })
            .catch(err => {
                console.error('Failed to load tags:', err)
                if (!cancelled) setStatusMsg({ type: 'error', text: 'Failed to load tags.' })
            })
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => { cancelled = true }
    }, [])

    const sortedFilteredTags = useMemo(() => {
        const q = deferredSearchText.trim().toLowerCase()
        const filtered = tags.filter(t => !q || t.name.toLowerCase().includes(q))
        return [...filtered].sort((a, b) => {
            if (sortBy === 'count') {
                if (b.count !== a.count) return b.count - a.count
            }
            return a.name.localeCompare(b.name, undefined, { sensitivity: 'base' })
        })
    }, [tags, deferredSearchText, sortBy])

    const startEditing = (tag) => {
        setEditingTag(tag.name)
        setNewTagText(tag.name)
        setStatusMsg(null)
    }

    const executeRename = async (oldTagObj, targetName) => {
        setBusy(true)
        setStatusMsg(null)
        try {
            const res = await apiClient.put('/api/admin/tags/rename', {
                oldTag: oldTagObj.name,
                newTag: targetName
            })
            setEditingTag(null)
            setStatusMsg({
                type: 'success',
                text: `Updated "${oldTagObj.name}" → "${targetName}" across ${res.data.updatedSongs} song(s).`
            })
            await refreshTags()
        } catch (err) {
            console.error('Failed to rename tag:', err)
            setStatusMsg({ type: 'error', text: err.response?.data?.error || 'Failed to rename tag.' })
        } finally {
            setBusy(false)
        }
    }

    const handleRename = async (oldTagObj) => {
        const trimmed = newTagText.trim().replace(/\s+/g, ' ')
        if (!trimmed) {
            setStatusMsg({ type: 'error', text: 'Tag name cannot be empty.' })
            return
        }
        if (trimmed === oldTagObj.name) {
            setEditingTag(null)
            return
        }

        const mergeTarget = tags.find(
            t => t.name !== oldTagObj.name && t.name.toLowerCase() === trimmed.toLowerCase()
        )
        const targetName = mergeTarget ? mergeTarget.name : trimmed

        if (mergeTarget || targetName !== trimmed) {
            setConfirmState({
                title: 'Merge Tag',
                message: `Tag "${targetName}" already exists. This will merge "${oldTagObj.name}" into "${targetName}" across ${oldTagObj.count} song(s). Continue?`,
                confirmLabel: 'Merge',
                destructive: false,
                onConfirm: () => {
                    setConfirmState(null)
                    executeRename(oldTagObj, targetName)
                }
            })
            return
        }

        await executeRename(oldTagObj, targetName)
    }

    const handleDelete = (tagObj) => {
        setConfirmState({
            title: 'Delete Tag',
            message: `Remove tag "${tagObj.name}" from all ${tagObj.count} song(s)?`,
            confirmLabel: 'Delete',
            destructive: true,
            onConfirm: async () => {
                setConfirmState(null)
                setBusy(true)
                setStatusMsg(null)
                try {
                    const res = await apiClient.delete('/api/admin/tags', { params: { tag: tagObj.name } })
                    setStatusMsg({
                        type: 'success',
                        text: `Removed "${tagObj.name}" from ${res.data.updatedSongs} song(s).`
                    })
                    await refreshTags()
                } catch (err) {
                    console.error('Failed to delete tag:', err)
                    setStatusMsg({ type: 'error', text: err.response?.data?.error || 'Failed to delete tag.' })
                } finally {
                    setBusy(false)
                }
            }
        })
    }

    if (loading) {
        return <div className="text-center py-10 text-amber-200/60">Loading tags...</div>
    }

    return (
        <div className="space-y-4 text-left">
            <div className="glass-panel !p-4 space-y-3">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                    <div>
                        <h3 className="text-lg font-heading font-bold text-amber-200">Tag Management</h3>
                        <p className="text-xs text-gray-400">
                            Edit a tag to rename or merge it across all songs, or delete unwanted legacy tags.
                        </p>
                    </div>
                    <div className="flex gap-2">
                        <input
                            type="text"
                            placeholder="Search tags..."
                            aria-label="Search tags"
                            value={searchText}
                            onChange={(e) => setSearchText(e.target.value)}
                            className="input-field text-xs !py-2 w-44 sm:w-56"
                        />
                        <select
                            value={sortBy}
                            onChange={(e) => setSortBy(e.target.value)}
                            aria-label="Sort tags"
                            className="input-field text-xs !py-2 w-32"
                        >
                            <option value="name">Sort: A–Z</option>
                            <option value="count">Sort: Count</option>
                        </select>
                    </div>
                </div>

                {statusMsg && (
                    <div className={`p-3 rounded-lg text-xs ${
                        statusMsg.type === 'success'
                            ? 'bg-green-500/15 text-green-200 border border-green-500/30'
                            : 'bg-red-500/15 text-red-200 border border-red-500/30'
                    }`}>
                        {statusMsg.text}
                    </div>
                )}
            </div>

            <div className="glass-panel !p-3 space-y-2 max-h-[520px] overflow-y-auto custom-scrollbar">
                {sortedFilteredTags.length === 0 ? (
                    <p className="text-center py-8 text-gray-500 text-sm">
                        {tags.length === 0 ? 'No tags used across songs yet.' : 'No matching tags.'}
                    </p>
                ) : (
                    sortedFilteredTags.map(tag => {
                        const isEditing = editingTag === tag.name
                        return (
                            <div
                                key={tag.name}
                                className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 p-3 rounded-lg bg-white/5 border border-amber-900/15"
                            >
                                {isEditing ? (
                                    <div className="flex flex-1 items-center gap-2">
                                        <input
                                            type="text"
                                            value={newTagText}
                                            onChange={(e) => setNewTagText(e.target.value)}
                                            onKeyDown={(e) => {
                                                if (e.key === 'Enter') handleRename(tag)
                                                if (e.key === 'Escape') setEditingTag(null)
                                            }}
                                            className="input-field text-sm !py-1.5 flex-1"
                                            autoFocus
                                        />
                                        <button
                                            type="button"
                                            disabled={busy}
                                            onClick={() => handleRename(tag)}
                                            className="btn-primary text-xs !py-1.5 !px-3 disabled:opacity-50"
                                        >
                                            Save
                                        </button>
                                        <button
                                            type="button"
                                            onClick={() => setEditingTag(null)}
                                            className="text-xs text-gray-400 hover:text-white px-2"
                                        >
                                            Cancel
                                        </button>
                                    </div>
                                ) : (
                                    <>
                                        <div className="flex items-center gap-3 min-w-0">
                                            <span className="font-medium text-sm text-amber-100 truncate">{tag.name}</span>
                                            <span className="text-xs font-mono px-2 py-0.5 rounded bg-navy-950/70 border border-amber-900/30 text-gray-300 shrink-0">
                                                {tag.count} {tag.count === 1 ? 'song' : 'songs'}
                                            </span>
                                        </div>

                                        <div className="flex gap-2 shrink-0">
                                            <button
                                                type="button"
                                                disabled={busy}
                                                onClick={() => startEditing(tag)}
                                                className="btn-secondary text-xs !py-1 !px-2.5 disabled:opacity-50"
                                            >
                                                Edit
                                            </button>
                                            <button
                                                type="button"
                                                disabled={busy}
                                                onClick={() => handleDelete(tag)}
                                                className="px-2.5 py-1 rounded bg-red-900/30 hover:bg-red-900/50 text-red-300 text-xs disabled:opacity-50"
                                            >
                                                Delete
                                            </button>
                                        </div>
                                    </>
                                )}
                            </div>
                        )
                    })
                )}
            </div>

            {confirmState && (
                <ConfirmDialog
                    title={confirmState.title}
                    message={confirmState.message}
                    confirmLabel={confirmState.confirmLabel}
                    destructive={confirmState.destructive}
                    onConfirm={confirmState.onConfirm}
                    onCancel={() => setConfirmState(null)}
                />
            )}
        </div>
    )
}

export default TagManager
