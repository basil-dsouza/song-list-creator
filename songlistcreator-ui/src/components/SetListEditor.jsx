import { useState, useEffect } from 'react'
import { useParams, useSearchParams, useNavigate, Link } from 'react-router-dom'
import axios from 'axios'
import SongSelectionList from './SongSelectionList'

function SetListEditor() {
    const { id } = useParams()
    const [searchParams] = useSearchParams()
    const navigate = useNavigate()

    const [name, setName] = useState('')
    const [selectedSongs, setSelectedSongs] = useState([]) // Objects: { songId, title, key, transposition, ... }
    const [loading, setLoading] = useState(true)

    useEffect(() => {
        fetchData()
    }, [id, searchParams])

    const fetchData = async () => {
        setLoading(true)
        try {
            if (id) {
                // Editing an existing saved set list
                const setListResponse = await axios.get(`/api/setlists/${id}`)
                setName(setListResponse.data.name)

                const songsResponse = await axios.get(`/api/setlists/${id}/songs`)
                const mappedSongs = songsResponse.data.map(item => ({
                    ...item.song,
                    songId: item.song.id,
                    transposition: item.transposition
                }))
                setSelectedSongs(mappedSongs)
            } else {
                // Check if loading from query parameters (URL-based / stateless set list)
                const nameParam = searchParams.get('name')
                const songsParam = searchParams.get('songs')

                if (nameParam) {
                    setName(nameParam)
                }

                if (songsParam) {
                    const entries = songsParam.split(',').map(entry => {
                        const [songIdStr, transStr] = entry.trim().split(':')
                        return {
                            songId: songIdStr,
                            transposition: parseInt(transStr || '0', 10) || 0
                        }
                    }).filter(e => e.songId)

                    const fetched = await Promise.all(
                        entries.map(async ({ songId, transposition }) => {
                            try {
                                const res = await axios.get(`/api/songs/${songId}`)
                                return {
                                    ...res.data,
                                    songId: res.data.id,
                                    transposition
                                }
                            } catch (err) {
                                console.error(`Failed to load song ${songId}:`, err)
                                return null
                            }
                        })
                    )
                    setSelectedSongs(fetched.filter(Boolean))
                }
            }
        } catch (error) {
            console.error('Error fetching data:', error)
        } finally {
            setLoading(false)
        }
    }

    const handleSubmit = async (e) => {
        e.preventDefault()
        const songsPayload = selectedSongs.map(s => ({
            songId: s.songId || s.id,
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

    const handleOpenAsUrl = (e) => {
        e.preventDefault()
        if (selectedSongs.length === 0) {
            alert('Please select at least one song to create a URL set list.')
            return
        }

        const setName = encodeURIComponent(name.trim() || 'Quick Set List')
        const songsParam = selectedSongs.map(s => `${s.songId || s.id}:${s.transposition || 0}`).join(',')
        navigate(`/setlists/view?name=${setName}&songs=${songsParam}`)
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
            <div className="flex flex-col sm:flex-row sm:justify-between sm:items-center gap-2 mb-4 sm:mb-6">
                <h2 className="text-2xl sm:text-3xl font-heading font-bold text-amber-50">{id ? 'Edit Set List' : 'Create Set List'}</h2>
                <span className="text-xs text-amber-400/80">Save permanently or view/share instantly as a URL</span>
            </div>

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

                <div className="flex flex-col sm:flex-row gap-2 sm:gap-3 pt-4 border-t border-amber-900/20 w-full flex-wrap sm:flex-nowrap">
                    <button type="submit" className="btn-primary flex-1">
                        {id ? 'Save Changes' : 'Save to Account'}
                    </button>

                    <button
                        type="button"
                        onClick={handleOpenAsUrl}
                        disabled={selectedSongs.length === 0}
                        className="btn-secondary flex-1 flex items-center justify-center gap-1.5 disabled:opacity-50"
                        title="View and share this set list as a URL without saving to the database"
                    >
                        <svg xmlns="http://www.w3.org/2000/svg" className="h-4 w-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
                            <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M10 6H6a2 2 0 00-2 2v10a2 2 0 002 2h10a2 2 0 002-2v-4M14 4h6m0 0v6m0-6L10 14" />
                        </svg>
                        View / Share as URL
                    </button>

                    {id && (
                        <button
                            type="button"
                            onClick={handleDelete}
                            className="px-4 py-2 bg-red-500/15 hover:bg-red-500/30 text-red-300 rounded-lg transition-all text-sm w-full sm:w-auto"
                        >
                            Delete
                        </button>
                    )}

                    <Link to="/setlists" className="px-4 py-2 bg-white/5 hover:bg-white/10 text-gray-300 rounded-lg transition-all text-center text-sm w-full sm:w-auto">
                        Cancel
                    </Link>
                </div>
            </form>
        </div>
    )
}

export default SetListEditor
