import { useState, useEffect } from 'react'
import { useParams, Link } from 'react-router-dom'
import axios from 'axios'

function SetListViewer() {
    const { id } = useParams()
    const [setList, setSetList] = useState(null)
    const [songs, setSongs] = useState([])
    const [loading, setLoading] = useState(true)

    useEffect(() => {
        fetchSetListAndSongs()
    }, [id])

    const fetchSetListAndSongs = async () => {
        try {
            const [setListRes, songsRes] = await Promise.all([
                axios.get(`/api/setlists/${id}`),
                axios.get(`/api/setlists/${id}/songs`)
            ])
            setSetList(setListRes.data)
            setSongs(songsRes.data)
        } catch (error) {
            console.error('Error fetching setlist or songs:', error)
        } finally {
            setLoading(false)
        }
    }

    const renderLyrics = (lyrics) => {
        if (!lyrics) return <p className="text-gray-500 italic">No lyrics provided.</p>;

        return lyrics.split('\n').map((line, i) => {
            // Check if line contains chords in []
            if (line.includes('[')) {
                const parts = line.split(/(\[[^\]]+\])/g);
                return (
                    <div key={i} className="leading-loose mb-1 flex flex-wrap items-baseline">
                        {parts.map((part, j) => {
                            if (part.startsWith('[') && part.endsWith(']')) {
                                const chord = part.slice(1, -1);
                                return (
                                    <span key={j} className="text-amber-400 font-bold mr-1 relative -top-3 text-sm">
                                        {chord}
                                    </span>
                                );
                            }
                            return <span key={j} className="whitespace-pre-wrap">{part}</span>;
                        })}
                    </div>
                );
            } else if (line.trim().startsWith('Chorus') || line.trim().startsWith('Verse') || line.trim().startsWith('Bridge')) {
                return <h4 key={i} className="text-amber-200/60 font-bold mt-4 mb-2 uppercase text-xs tracking-wider">{line}</h4>
            }
            return <div key={i} className="min-h-[1.5em]">{line}</div>;
        });
    }

    if (loading) return <div className="text-center mt-10 text-amber-200/60">Loading...</div>
    if (!setList) return <div className="text-center mt-10 text-gray-400">Set List not found</div>

    return (
        <div className="max-w-4xl mx-auto px-1 sm:px-0">
            {/* Sticky header — stacks on mobile */}
            <div className="flex flex-col sm:flex-row sm:justify-between sm:items-center gap-3 mb-6 sm:mb-8 glass-panel sm:sticky sm:top-4 z-10 !bg-navy-900/80 backdrop-blur-md">
                <div className="min-w-0">
                    <h2 className="text-xl sm:text-3xl font-heading font-bold bg-clip-text text-transparent bg-gradient-to-r from-amber-400 via-yellow-300 to-amber-500 truncate">{setList.name}</h2>
                    <p className="text-gray-400 text-sm mt-1">{songs.length} songs</p>
                </div>
                <div className="flex gap-3 shrink-0">
                    <Link to={`/setlists/${id}/edit`} className="btn-secondary text-sm">Edit List</Link>
                    <Link to="/setlists" className="text-gray-400 hover:text-amber-400 transition-colors text-sm py-2">Back</Link>
                </div>
            </div>

            <div className="space-y-8 sm:space-y-12 pb-12 sm:pb-20">
                {songs.map((item, index) => {
                    const { song, transposition, transposedLyrics } = item;
                    // Fallback for safety if structure is different
                    const actualSong = song || item;
                    const lyricsToRender = transposedLyrics || actualSong.lyrics;
                    const transVal = transposition || 0;

                    return (
                        <div key={actualSong.id} className="glass-panel p-4 sm:p-8 relative">
                            <div className="absolute top-3 right-3 sm:top-4 sm:right-4 text-amber-500/15 font-heading text-xl sm:text-2xl italic">#{index + 1}</div>
                            <div className="border-b border-amber-900/20 pb-3 sm:pb-4 mb-4 sm:mb-6">
                                <h3 className="text-xl sm:text-2xl font-heading font-bold text-amber-50">{actualSong.title}</h3>
                                <p className="text-amber-400/70">{actualSong.artist}</p>
                                <div className="flex gap-3 sm:gap-4 mt-2 text-xs text-gray-400 font-mono items-center flex-wrap">
                                    {actualSong.key && <span>Key: {actualSong.key}</span>}
                                    {transVal !== 0 && (
                                        <span className={`px-2 py-0.5 rounded ${transVal > 0 ? 'bg-amber-900/30 text-amber-200' : 'bg-rose-900/30 text-rose-200'}`}>
                                            Transposed {transVal > 0 ? '+' : ''}{transVal}
                                        </span>
                                    )}
                                    {actualSong.timeSignature && <span>Time: {actualSong.timeSignature}</span>}
                                    {actualSong.rhythm && <span>Rhythm: {actualSong.rhythm}</span>}
                                </div>
                            </div>
                            <div className="font-mono text-base sm:text-lg whitespace-pre-wrap staff-lines">
                                {renderLyrics(lyricsToRender)}
                            </div>
                        </div>
                    )
                })}

                {songs.length === 0 && (
                    <div className="text-center py-16 sm:py-20 text-gray-500">
                        <p className="text-lg sm:text-xl mb-4">This set list is empty.</p>
                        <Link to={`/setlists/${id}/edit`} className="btn-primary">Add Songs</Link>
                    </div>
                )}
            </div>
        </div>
    )
}

export default SetListViewer
