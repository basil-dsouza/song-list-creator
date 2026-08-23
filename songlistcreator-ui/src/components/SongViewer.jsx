import { useState, useEffect } from 'react'
import { useParams, Link, useNavigate } from 'react-router-dom'
import axios from 'axios'
import AddToSetListModal from './AddToSetListModal'

function SongViewer() {
    const { id } = useParams()
    const navigate = useNavigate()
    const [song, setSong] = useState(null)
    const [transpose, setTranspose] = useState(0)
    const [transposedLyrics, setTransposedLyrics] = useState('')
    const [showAddModal, setShowAddModal] = useState(false)
    const [loading, setLoading] = useState(true)

    useEffect(() => {
        fetchSong(0)
    }, [id])

    const fetchSong = async (semitones) => {
        try {
            // If we already have the song metadata, we might just want to fetch the lyrics transposition?
            // GET /api/songs/{id}/transpose?semitones=X returns the whole song object copy.
            const res = await axios.get(`/api/songs/${id}/transpose?semitones=${semitones}`)
            setSong(res.data)
            setTransposedLyrics(res.data.lyrics)
            setLoading(false)
        } catch (err) {
            console.error(err)
        }
    }

    const handleTranspose = (delta) => {
        const newSteps = transpose + delta
        setTranspose(newSteps)
        fetchSong(newSteps)
    }

    const handleDelete = async () => {
        if (confirm('Are you sure you want to delete this song?')) {
            try {
                console.log(`[SongViewer] Deleting song ${id}`)
                await axios.delete(`/api/songs/${id}`)
                console.log(`[SongViewer] Deleted song ${id}`)
                navigate('/')
            } catch (error) {
                console.error('[SongViewer] Error deleting song:', error)
            }
        }
    }

    // Render ChordPro-like display: Chords above text
    // Since our Format is [Chord]Text, we need to parse it for display?
    // Or just display as is?
    // "Display songs with or without chords" -> Requirement.

    // Simple renderer: Replace [Chord] with <span class="chord">Chord</span>
    const renderLyrics = (text) => {
        if (!text) return '';
        // We will preserve newlines
        return text.split('\n').map((line, i) => (
            <div key={i} className="min-h-[1.5em] mb-1 leading-8 relative whitespace-pre-wrap">
                {parseLine(line)}
            </div>
        ))
    }

    const parseLine = (line) => {
        // Regex to find [Chord]
        const parts = line.split(/(\[.*?\])/g);
        return parts.map((part, index) => {
            if (part.startsWith('[') && part.endsWith(']')) {
                const chord = part.slice(1, -1);
                return (
                    <span key={index} className="inline-block relative w-0 overflow-visible -top-4 font-bold text-amber-400 select-none text-sm">
                        {chord}
                    </span>
                )
            }
            return <span key={index}>{part}</span>
        });
    }

    if (loading || !song) return <div className="text-center py-10 text-amber-200/60">Loading...</div>

    return (
        <div className="max-w-4xl mx-auto text-left relative px-1 sm:px-0">
            {/* Header — stacks on mobile */}
            <div className="mb-6 flex flex-col sm:flex-row sm:justify-between sm:items-start gap-4">
                <div className="min-w-0">
                    <h1 className="text-2xl sm:text-4xl font-heading font-bold mb-2 text-amber-50">{song.title}</h1>
                    <h2 className="text-lg sm:text-xl text-gray-400">{song.artist} — Key: {song.key}</h2>
                    <div className="mt-2 flex gap-2 flex-wrap">
                        {song.tags?.map(tag => (
                            <span key={tag} className="text-xs bg-amber-900/30 border border-amber-800/30 px-2 py-1 rounded-full text-amber-200/80">{tag}</span>
                        ))}
                        {transpose !== 0 && (
                            <span className="text-xs bg-amber-900/40 border border-amber-500/30 px-2 py-1 rounded-full text-amber-200">
                                Transposed {transpose > 0 ? '+' : ''}{transpose}
                            </span>
                        )}
                    </div>
                </div>

                <div className="flex gap-2 shrink-0 flex-wrap sm:flex-nowrap">
                    <button
                        onClick={() => setShowAddModal(true)}
                        className="btn-secondary text-xs sm:text-sm"
                    >
                        + Set List
                    </button>
                    <Link to={`/edit/${id}`} className="px-3 sm:px-4 py-2 bg-white/5 border border-amber-900/20 rounded-lg hover:bg-white/10 text-sm transition-colors">Edit</Link>
                    <button onClick={handleDelete} className="px-3 sm:px-4 py-2 bg-red-900/30 hover:bg-red-900/50 rounded-lg text-red-300 text-sm transition-colors">Delete</button>
                </div>
            </div>

            {/* Transposition controls */}
            <div className="glass-panel mb-6 flex gap-4 items-center justify-center !p-3 sm:!p-4">
                <span className="text-gray-400 uppercase text-xs font-bold tracking-wider">Transpose</span>
                <button onClick={() => handleTranspose(-1)} className="px-3 py-1 bg-white/5 border border-amber-900/20 rounded hover:bg-white/10 transition-colors">-</button>
                <span className="w-8 text-center font-mono text-amber-400">{transpose}</span>
                <button onClick={() => handleTranspose(1)} className="px-3 py-1 bg-white/5 border border-amber-900/20 rounded hover:bg-white/10 transition-colors">+</button>
            </div>

            {/* Lyrics with staff-line background */}
            <div className="glass-panel font-mono text-base sm:text-lg whitespace-pre-wrap p-4 sm:p-8 bg-navy-950/60 staff-lines">
                {renderLyrics(song.lyrics)}
            </div>

            {showAddModal && <AddToSetListModal songId={song.id} onClose={() => setShowAddModal(false)} />}
        </div>
    )
}

export default SongViewer
