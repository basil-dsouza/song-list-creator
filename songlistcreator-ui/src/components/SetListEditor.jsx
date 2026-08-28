import { useState, useEffect } from 'react'
import { useParams, useNavigate, Link } from 'react-router-dom'
import axios from 'axios'
import SongSelectionList from './SongSelectionList'

function SetListEditor() {
    const { id } = useParams()
    const navigate = useNavigate()
    const [name, setName] = useState('')
    const [selectedSongs, setSelectedSongs] = useState([]) // Objects: { songId, title, key, transposition, ... }
    const [loading, setLoading] = useState(true)

    useEffect(() => {
        fetchData()
    }, [id])

    const fetchData = async () => {
        setLoading(true)
        try {
            // If editing, fetch setlist details with full songs
            if (id) {
                const setListResponse = await axios.get(`/api/setlists/${id}`)
                setName(setListResponse.data.name)

                // Fetch full song details which includes transposition
                const songsResponse = await axios.get(`/api/setlists/${id}/songs`)
                // Map the DTO response to our local structure
                // DTO: { song: {...}, transposition: 0 }
                const mappedSongs = songsResponse.data.map(item => ({
                    ...item.song, // Flatten song properties (id, title, key, etc)
                    songId: item.song.id,
                    transposition: item.transposition
                }))
                setSelectedSongs(mappedSongs)
            }
        } catch (error) {
            console.error('Error fetching data:', error)
        } finally {
            setLoading(false)
        }
    }

    const handleSubmit = async (e) => {
        e.preventDefault()
        // Map local state to SetListEntry structure expected by backend
        const songsPayload = selectedSongs.map(s => ({
            songId: s.songId || s.id, // Fallback for safety
            transposition: s.transposition || 0
        }))

        const setListData = {
            name,
            songs: songsPayload
        }

        try {
            console.log(`[SetListEditor] Saving setlist: ${name} (ID: ${id || 'New'})`)
            if (id) {
                await axios.put(`/api/setlists/${id}`, setListData)
                console.log(`[SetListEditor] Updated setlist ${id}`)
            } else {
                const res = await axios.post('/api/setlists', setListData)
                console.log(`[SetListEditor] Created setlist ${res.data.id}`)
            }
            navigate('/setlists')
        } catch (error) {
            console.error('[SetListEditor] Error saving setlist:', error)
        }
    }

    const handleDelete = async () => {
        if (!window.confirm('Are you sure you want to delete this set list?')) return
        try {
            console.log(`[SetListEditor] Deleting setlist ${id}`)
            await axios.delete(`/api/setlists/${id}`)
            console.log(`[SetListEditor] Deleted setlist ${id}`)
            navigate('/setlists')
        } catch (error) {
            console.error('[SetListEditor] Error deleting setlist:', error)
        }
    }

    const toggleSong = (song) => {
        setSelectedSongs(prev => {
            const exists = prev.find(s => s.songId === song.id || s.id === song.id)
            if (exists) {
                return prev.filter(s => s.songId !== song.id && s.id !== song.id)
            } else {
                // Add new song with default 0 transposition
                return [...prev, { ...song, songId: song.id, transposition: 0 }]
            }
        })
    }

    const updateTransposition = (songId, change) => {
        setSelectedSongs(prev => prev.map(s => {
            if (s.songId === songId || s.id === songId) {
                return { ...s, transposition: (s.transposition || 0) + change }
            }
            return s
        }))
    }

    if (loading) return <div className="text-center mt-10 text-amber-200/60">Loading...</div>

    return (
        <div className="max-w-4xl mx-auto glass-panel text-left w-full min-w-0 max-w-full">
            <h2 className="text-2xl sm:text-3xl font-heading font-bold mb-4 sm:mb-6 text-amber-50">{id ? 'Edit Set List' : 'Create New Set List'}</h2>

            <form onSubmit={handleSubmit} className="space-y-4 sm:space-y-6 w-full min-w-0">
                <div className="w-full min-w-0">
                    <label className="block text-amber-200/70 text-sm mb-2">Set List Name</label>
                    <input
                        type="text"
                        value={name}
                        onChange={(e) => setName(e.target.value)}
                        className="input-field w-full text-sm"
                        placeholder="e.g. Sunday Morning Worship"
                        required
                    />
                </div>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-4 sm:gap-6 w-full min-w-0">
                    {/* Left Column: Selection */}
                    <div className="w-full min-w-0">
                        <label className="block text-amber-200/70 text-sm mb-2">Add Songs</label>
                        <div className="border border-amber-900/20 rounded-lg bg-navy-950/40 p-2 sm:p-3 w-full min-w-0">
                            <SongSelectionList
                                mode="select"
                                selectedSongIds={selectedSongs.map(s => s.songId || s.id)}
                                onSongClick={toggleSong}
                            />
                        </div>
                    </div>

                    {/* Right Column: Selected & Transposition */}
                    <div className="w-full min-w-0">
                        <label className="block text-amber-200/70 text-sm mb-2">Selected Songs & Keys</label>
                        {selectedSongs.length === 0 ? (
                            <div className="text-gray-500 italic p-4 border border-amber-900/15 rounded-lg bg-navy-950/40 min-h-[160px] sm:min-h-[440px] flex items-center justify-center text-center text-sm w-full">
                                Select songs from the list to add them here.
                            </div>
                        ) : (
                            <div className="space-y-2 max-h-[380px] sm:max-h-[440px] overflow-y-auto overflow-x-hidden pr-1 sm:pr-2 custom-scrollbar border border-amber-900/15 rounded-lg bg-navy-950/40 p-2 w-full min-w-0">
                                {selectedSongs.map((song, index) => (
                                    <div key={song.songId || song.id} className="p-2 sm:p-3 bg-white/5 rounded-lg border border-amber-900/10 flex justify-between items-center group gap-1.5 sm:gap-2 w-full min-w-0">
                                        <div className="flex-1 min-w-0 overflow-hidden text-left">
                                            <span className="font-bold block text-xs sm:text-base truncate">{index + 1}. {song.title}</span>
                                            <span className="text-[10px] sm:text-xs text-gray-400 block truncate">{song.artist} • Key: {song.key}</span>
                                        </div>

                                        <div className="flex items-center gap-1.5 sm:gap-2 shrink-0">
                                            <div className="flex items-center bg-navy-950/60 rounded border border-amber-900/20">
                                                <button
                                                    type="button"
                                                    onClick={() => updateTransposition(song.songId || song.id, -1)}
                                                    className="px-1.5 sm:px-2 py-0.5 sm:py-1 text-gray-400 hover:text-amber-400 hover:bg-white/10 text-xs sm:text-sm"
                                                    title="Transpose down"
                                                >
                                                    -
                                                </button>
                                                <span className={`w-6 sm:w-8 text-center text-[10px] sm:text-sm font-mono ${(song.transposition || 0) !== 0 ? 'text-amber-400 font-bold' : 'text-gray-400'}`}>
                                                    {(song.transposition || 0) > 0 ? '+' : ''}{song.transposition || 0}
                                                </span>
                                                <button
                                                    type="button"
                                                    onClick={() => updateTransposition(song.songId || song.id, 1)}
                                                    className="px-1.5 sm:px-2 py-0.5 sm:py-1 text-gray-400 hover:text-amber-400 hover:bg-white/10 text-xs sm:text-sm"
                                                    title="Transpose up"
                                                >
                                                    +
                                                </button>
                                            </div>

                                            <button
                                                type="button"
                                                onClick={() => toggleSong(song)}
                                                className="text-gray-500 hover:text-red-400 transition-colors p-1 text-xs sm:text-sm"
                                                title="Remove song"
                                            >
                                                ✕
                                            </button>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                        <p className="text-xs text-gray-400 mt-2 text-right">{selectedSongs.length} songs selected</p>
                    </div>
                </div>

                <div className="flex flex-col sm:flex-row gap-2 sm:gap-4 pt-4 border-t border-amber-900/20 w-full">
                    <button type="submit" className="btn-primary w-full sm:flex-1">
                        {id ? 'Update Set List' : 'Create Set List'}
                    </button>

                    {id && (
                        <button
                            type="button"
                            onClick={handleDelete}
                            className="px-6 py-2 bg-red-500/15 hover:bg-red-500/30 text-red-300 rounded-lg transition-all text-sm w-full sm:w-auto"
                        >
                            Delete
                        </button>
                    )}

                    <Link to="/setlists" className="px-6 py-2 bg-white/5 hover:bg-white/10 text-gray-300 rounded-lg transition-all text-center text-sm w-full sm:w-auto">
                        Cancel
                    </Link>
                </div>
            </form>
        </div>
    )
}

export default SetListEditor
