import { useState, useEffect } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import axios from 'axios'

function SongEditor() {
    const { id } = useParams()
    const navigate = useNavigate()
    const [formData, setFormData] = useState({
        title: '',
        artist: '',
        key: 'C',
        lyrics: '', // [Am]Lyrics...
        tags: []
    })
    const [loading, setLoading] = useState(false)
    const [formatting, setFormatting] = useState(false)
    const [tagsInput, setTagsInput] = useState('')

    useEffect(() => {
        if (id) {
            fetchSong()
        }
    }, [id])

    const fetchSong = async () => {
        try {
            setLoading(true)
            const res = await axios.get(`/api/songs/${id}`)
            const song = res.data;
            setFormData({
                title: song.title,
                artist: song.artist,
                key: song.key || 'C',
                lyrics: song.lyrics || '',
                tags: song.tags || []
            })
            setTagsInput(song.tags?.join(', ') || '')
        } catch (err) {
            console.error(err)
        } finally {
            setLoading(false)
        }
    }

    const handleSubmit = async (e) => {
        e.preventDefault()
        const payload = {
            ...formData,
            tags: tagsInput.split(',').map(t => t.trim()).filter(t => t)
        }

        try {
            console.log(`[SongEditor] Saving song: ${formData.title} (ID: ${id || 'New'})`)
            if (id) {
                await axios.put(`/api/songs/${id}`, payload)
                console.log(`[SongEditor] Updated song ${id}`)
            } else {
                const res = await axios.post('/api/songs', payload)
                console.log(`[SongEditor] Created song ${res.data.id}`)
            }
            navigate('/')
        } catch (err) {
            console.error('[SongEditor] Error saving song:', err)
        }
    }

    const handleFormatChords = async () => {
        if (!formData.lyrics) return;
        try {
            setFormatting(true);
            const res = await axios.post('/api/songs/format', { text: formData.lyrics });
            setFormData(prev => ({ ...prev, lyrics: res.data.formattedText }));
        } catch (err) {
            console.error('[SongEditor] Error formatting chords:', err);
            alert('Failed to format chords. Please check console.');
        } finally {
            setFormatting(false);
        }
    }

    const handleChange = (e) => {
        setFormData({ ...formData, [e.target.name]: e.target.value })
    }

    if (loading) return <div className="text-center py-10 text-amber-200/60">Loading...</div>

    return (
        <div className="max-w-2xl mx-auto glass-panel text-left">
            <h2 className="text-xl sm:text-2xl font-heading font-bold mb-6 text-amber-50">{id ? 'Edit Song' : 'New Song'}</h2>
            <form onSubmit={handleSubmit} className="space-y-4">
                <div>
                    <label className="block text-sm font-medium mb-1 text-amber-200/70">Title</label>
                    <input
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
                        <label className="block text-sm font-medium mb-1 text-amber-200/70">Artist</label>
                        <input
                            name="artist"
                            value={formData.artist}
                            onChange={handleChange}
                            className="input-field"
                            placeholder="e.g. John Newton"
                        />
                    </div>
                    <div>
                        <label className="block text-sm font-medium mb-1 text-amber-200/70">Key</label>
                        <input
                            name="key"
                            value={formData.key}
                            onChange={handleChange}
                            className="input-field"
                            placeholder="e.g. C, Am"
                        />
                    </div>
                </div>

                <div>
                    <label className="block text-sm font-medium mb-1 text-amber-200/70">Tags (comma separated)</label>
                    <input
                        value={tagsInput}
                        onChange={(e) => setTagsInput(e.target.value)}
                        className="input-field"
                        placeholder="hymn, folk, 4/4"
                    />
                </div>

                <div>
                    <div className="flex flex-col sm:flex-row sm:justify-between sm:items-center gap-2 mb-1">
                        <label className="block text-sm font-medium text-amber-200/70">Lyrics & Chords (ChordPro: [Am]Text)</label>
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
                        name="lyrics"
                        value={formData.lyrics}
                        onChange={handleChange}
                        className="input-field font-mono h-48 sm:h-64 staff-lines"
                        placeholder={"[C]Amazing grace how [F]sweet the sound\n[C]That saved a wretch like [G]me"}
                    />
                </div>

                <div className="flex flex-col-reverse sm:flex-row justify-end gap-2 pt-4">
                    <button type="button" onClick={() => navigate('/')} className="px-4 py-2 text-gray-400 hover:text-white/80 transition-colors text-sm">Cancel</button>
                    <button type="submit" className="btn-primary">Save Song</button>
                </div>
            </form>
        </div>
    )
}

export default SongEditor
