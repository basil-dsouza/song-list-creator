import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import axios from 'axios'

function SongSelectionList({ mode = 'view', selectedSongIds = [], onSongClick }) {
    const [songs, setSongs] = useState([])
    const [searchQuery, setSearchQuery] = useState('')
    const [loading, setLoading] = useState(true)

    useEffect(() => {
        fetchSongs()
    }, [])

    const fetchSongs = async () => {
        try {
            const response = await axios.get('/api/songs')
            setSongs(response.data)
        } catch (error) {
            console.error('Error fetching songs:', error)
        } finally {
            setLoading(false)
        }
    }

    const filteredSongs = songs.filter(song => {
        const query = searchQuery.toLowerCase();
        const matchesTitle = song.title?.toLowerCase().includes(query);
        const matchesTags = song.tags?.some(tag => tag.toLowerCase().includes(query));
        return matchesTitle || matchesTags;
    });

    if (loading) return <div className="text-center py-10 text-amber-200/60">Loading songs...</div>

    return (
        <div className="w-full min-w-0 max-w-full">
            <div className="mb-3 sm:mb-4">
                <input
                    type="text"
                    placeholder="Search songs by title or tags..."
                    className="input-field w-full text-sm"
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                />
            </div>

            <div className="space-y-2 max-h-[380px] sm:max-h-[500px] overflow-y-auto overflow-x-hidden pr-1 sm:pr-2 custom-scrollbar">
                {filteredSongs.length === 0 ? (
                    <div className="text-center py-8 text-gray-500 border border-amber-900/15 rounded-lg text-sm">
                        {songs.length === 0 ? 'No songs available.' : 'No songs match your search.'}
                    </div>
                ) : (
                    filteredSongs.map(song => (
                        <div
                            key={song.id}
                            onClick={() => mode === 'select' && onSongClick && onSongClick(song)}
                            className={`
                                group p-2.5 sm:p-4 rounded-lg border transition-all cursor-pointer relative w-full min-w-0
                                ${mode === 'select'
                                    ? (selectedSongIds.includes(song.id)
                                        ? 'bg-amber-600/15 border-amber-500/40 hover:bg-amber-600/25'
                                        : 'bg-white/5 border-amber-900/10 hover:bg-white/10 hover:border-amber-900/30')
                                    : 'bg-white/5 border-amber-900/10 hover:bg-white/10 hover:border-amber-900/30'
                                }
                            `}
                        >
                            <div className="flex justify-between items-start gap-2 min-w-0 w-full">
                                <div className="flex-1 min-w-0 overflow-hidden text-left">
                                    {mode === 'view' ? (
                                        <Link to={`/song/${song.id}`} className="block truncate">
                                            <h3 className="font-bold text-sm sm:text-lg group-hover:text-amber-400 transition-colors truncate">{song.title}</h3>
                                        </Link>
                                    ) : (
                                        <h3 className="font-bold text-sm sm:text-lg group-hover:text-amber-400 transition-colors truncate">{song.title}</h3>
                                    )}
                                    <p className="text-xs sm:text-sm text-gray-400 truncate mt-0.5">{song.artist || 'Unknown Artist'}</p>

                                    <div className="flex gap-1 sm:gap-2 mt-1.5 sm:mt-2 flex-wrap min-w-0 max-w-full">
                                        {song.key && (
                                            <span className="text-[10px] sm:text-xs bg-navy-900/60 border border-amber-900/20 px-1.5 py-0.5 rounded text-amber-200/70 shrink-0">
                                                Key: {song.key}
                                            </span>
                                        )}
                                        {song.tags?.map(tag => (
                                            <span key={tag} className="text-[10px] sm:text-xs bg-amber-500/15 text-amber-200 px-1.5 py-0.5 rounded truncate max-w-[120px]">
                                                {tag}
                                            </span>
                                        ))}
                                    </div>
                                </div>

                                {mode === 'select' && (
                                    <div className={`
                                        w-5 h-5 sm:w-6 sm:h-6 rounded-full border flex items-center justify-center transition-colors shrink-0 mt-0.5
                                        ${selectedSongIds.includes(song.id)
                                            ? 'bg-amber-500 border-amber-500 text-navy-900'
                                            : 'border-white/30 text-transparent group-hover:border-amber-500/50'
                                        }
                                    `}>
                                        <svg xmlns="http://www.w3.org/2000/svg" className="h-3 w-3 sm:h-4 sm:w-4" viewBox="0 0 20 20" fill="currentColor">
                                            <path fillRule="evenodd" d="M16.707 5.293a1 1 0 010 1.414l-8 8a1 1 0 01-1.414 0l-4-4a1 1 0 011.414-1.414L8 12.586l7.293-7.293a1 1 0 011.414 0z" clipRule="evenodd" />
                                        </svg>
                                    </div>
                                )}
                            </div>
                        </div>
                    ))
                )}
            </div>
        </div>
    )
}

export default SongSelectionList
