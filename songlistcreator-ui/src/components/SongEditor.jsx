import { useState, useEffect } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import apiClient from '../api/client'
import TagChipInput from './TagChipInput'
import { useUnsavedChangesWarning } from '../hooks/useUnsavedChangesWarning'

function SongEditor() {
    const { id } = useParams()
    const navigate = useNavigate()
    const [formData, setFormData] = useState({
        title: '',
        artist: '',
        key: 'C',
        timeSignature: '',
        tempo: '',
        lyrics: '', // [Am]Lyrics...
        tags: []
    })
    const [loading, setLoading] = useState(Boolean(id))
    const [formatting, setFormatting] = useState(false)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState(null)
    const [isDirty, setIsDirty] = useState(false)

    useUnsavedChangesWarning(isDirty)

    useEffect(() => {
        if (!id) return
        let cancelled = false
        apiClient.get(`/api/songs/${id}`)
            .then(res => {
                if (cancelled) return
                const song = res.data
                setFormData({
                    title: song.title || '',
                    artist: song.artist || '',
                    key: song.key || 'C',
                    timeSignature: song.timeSignature || '',
                    tempo: song.tempo || '',
                    lyrics: song.lyrics || '',
                    tags: song.tags || []
                })
                setError(null)
            })
            .catch(err => {
                console.error(err)
                if (!cancelled) {
                    setError('Failed to load song. Please try again.')
                }
            })
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => { cancelled = true }
    }, [id])

    const handleSubmit = async (e) => {
        e.preventDefault()
        setError(null)
        setSaving(true)
        const payload = {
            ...formData,
            timeSignature: formData.timeSignature.trim() || null,
            tempo: formData.tempo.trim() || null,
            tags: formData.tags
        }

        try {
            if (id) {
                await apiClient.put(`/api/songs/${id}`, payload)
            } else {
                await apiClient.post('/api/songs', payload)
            }
            setIsDirty(false)
            navigate('/')
        } catch (err) {
            console.error('[SongEditor] Error saving song:', err)
            setError(err.response?.data?.error || 'Failed to save song. Please try again.')
        } finally {
            setSaving(false)
        }
    }

    const handleFormatChords = async () => {
        if (!formData.lyrics) return
        setError(null)
        try {
            setFormatting(true)
            const res = await apiClient.post('/api/songs/format', { text: formData.lyrics })
            setFormData(prev => ({ ...prev, lyrics: res.data.formattedText }))
            setIsDirty(true)
        } catch (err) {
            console.error('[SongEditor] Error formatting chords:', err)
            setError(err.response?.data?.error || 'Failed to format chords. Please try again.')
        } finally {
            setFormatting(false)
        }
    }

    const handleChange = (e) => {
        setIsDirty(true)
        setFormData({ ...formData, [e.target.name]: e.target.value })
    }

    if (loading) return <div className="text-center py-10 text-amber-200/60">Loading...</div>

    return (
        <div className="max-w-2xl mx-auto glass-panel text-left">
            <h2 className="text-xl sm:text-2xl font-heading font-bold mb-6 text-amber-50">{id ? 'Edit Song' : 'New Song'}</h2>
            {error && (
                <div className="mb-4 p-3 rounded-lg bg-red-500/15 border border-red-500/30 text-red-200 text-sm" role="alert">
                    {error}
                </div>
            )}
            <form onSubmit={handleSubmit} className="space-y-4">
                <div>
                    <label htmlFor="song-title" className="block text-sm font-medium mb-1 text-amber-200/70">Title</label>
                    <input
                        id="song-title"
                        name="title"
                        value={formData.title}
                        onChange={handleChange}
                        className="input-field"
                        required
                        placeholder="e.g. Amazing Grace"
                    />
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                        <label htmlFor="song-artist" className="block text-sm font-medium mb-1 text-amber-200/70">Artist</label>
                        <input
                            id="song-artist"
                            name="artist"
                            value={formData.artist}
                            onChange={handleChange}
                            className="input-field"
                            placeholder="e.g. John Newton"
                        />
                    </div>
                    <div>
                        <label htmlFor="song-key" className="block text-sm font-medium mb-1 text-amber-200/70">Key</label>
                        <input
                            id="song-key"
                            name="key"
                            value={formData.key}
                            onChange={handleChange}
                            className="input-field"
                            placeholder="e.g. C, Am"
                        />
                    </div>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                    <div>
                        <label htmlFor="song-time-signature" className="block text-sm font-medium mb-1 text-amber-200/70">Time Signature</label>
                        <input
                            id="song-time-signature"
                            name="timeSignature"
                            list="time-sig-presets"
                            value={formData.timeSignature}
                            onChange={handleChange}
                            className="input-field"
                            placeholder="e.g. 4/4, 3/4, 6/8"
                        />
                        <datalist id="time-sig-presets">
                            <option value="1/2" />
                            <option value="2/4" />
                            <option value="3/4" />
                            <option value="6/8" />
                            <option value="4/4" />
                        </datalist>
                    </div>
                    <div>
                        <label htmlFor="song-tempo" className="block text-sm font-medium mb-1 text-amber-200/70">Tempo</label>
                        <input
                            id="song-tempo"
                            name="tempo"
                            value={formData.tempo}
                            onChange={handleChange}
                            className="input-field"
                            placeholder="e.g. 120 BPM, Slow"
                        />
                    </div>
                </div>

                <div>
                    <label htmlFor="song-tags" className="block text-sm font-medium mb-1 text-amber-200/70">Tags</label>
                    <TagChipInput
                        inputId="song-tags"
                        tags={formData.tags}
                        onChange={(nextTags) => setFormData(prev => ({ ...prev, tags: nextTags }))}
                    />
                </div>

                <div>
                    <div className="flex flex-col sm:flex-row sm:justify-between sm:items-center gap-2 mb-1">
                        <label htmlFor="song-lyrics" className="block text-sm font-medium text-amber-200/70">Lyrics &amp; Chords (ChordPro: [Am]Text)</label>
                        <button
                            type="button"
                            onClick={handleFormatChords}
                            disabled={formatting}
                            className="text-xs px-3 py-1.5 bg-white/5 border border-amber-900/20 hover:bg-white/10 rounded-lg transition-colors disabled:opacity-50 self-start sm:self-auto"
                            title="Convert chords pasted above lyrics into ChordPro format"
                        >
                            {formatting ? 'Formatting...' : 'Auto-Format Chords'}
                        </button>
                    </div>
                    <textarea
                        id="song-lyrics"
                        name="lyrics"
                        value={formData.lyrics}
                        onChange={handleChange}
                        className="input-field font-mono h-48 sm:h-64 staff-lines"
                        placeholder={"[C]Amazing grace how [F]sweet the sound\n[C]That saved a wretch like [G]me"}
                    />
                </div>

                <div className="flex flex-col-reverse sm:flex-row justify-end gap-2 pt-4">
                    <button type="button" onClick={() => navigate('/')} className="px-4 py-2 text-gray-400 hover:text-white/80 transition-colors text-sm">Cancel</button>
                    <button type="submit" disabled={saving} className="btn-primary disabled:opacity-50">{saving ? 'Saving...' : 'Save Song'}</button>
                </div>
            </form>
        </div>
    )
}

export default SongEditor
