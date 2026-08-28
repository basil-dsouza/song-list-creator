import { useState, useEffect } from 'react'
import { useParams, useSearchParams, Link, useNavigate } from 'react-router-dom'
import axios from 'axios'

function SetListViewer() {
    const { id } = useParams()
    const [searchParams] = useSearchParams()
    const navigate = useNavigate()

    const [setList, setSetList] = useState(null)
    const [songs, setSongs] = useState([])
    const [loading, setLoading] = useState(true)
    const [copied, setCopied] = useState(false)
    const [saving, setSaving] = useState(false)
    const [saveSuccess, setSaveSuccess] = useState(null)

    const isStateless = !id

    useEffect(() => {
        if (id) {
            fetchSavedSetListAndSongs()
        } else {
            fetchStatelessSetListAndSongs()
        }
    }, [id, searchParams])

    const fetchSavedSetListAndSongs = async () => {
        setLoading(true)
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

    const fetchStatelessSetListAndSongs = async () => {
        setLoading(true)
        const name = searchParams.get('name') || 'Quick Set List'
        const songsParam = searchParams.get('songs') || ''

        if (!songsParam.trim()) {
            setSetList({ name, id: null })
            setSongs([])
            setLoading(false)
            return
        }

        // songsParam format: "101:0,102:2,103:-1" or "101,102:2"
        const songEntries = songsParam.split(',').map(entry => {
            const [songIdStr, transStr] = entry.trim().split(':')
            return {
                songId: songIdStr,
                transposition: parseInt(transStr || '0', 10) || 0
            }
        }).filter(e => e.songId)

        try {
            const fetched = await Promise.all(
                songEntries.map(async ({ songId, transposition }) => {
                    try {
                        if (transposition !== 0) {
                            const res = await axios.get(`/api/songs/${songId}/transpose?semitones=${transposition}`)
                            return {
                                song: res.data,
                                transposition,
                                transposedLyrics: res.data.lyrics
                            }
                        } else {
                            const res = await axios.get(`/api/songs/${songId}`)
                            return {
                                song: res.data,
                                transposition: 0,
                                transposedLyrics: res.data.lyrics
                            }
                        }
                    } catch (err) {
                        console.error(`Failed to load song ${songId}:`, err)
                        return null
                    }
                })
            )

            setSetList({ name, id: null })
            setSongs(fetched.filter(Boolean))
        } catch (error) {
            console.error('Error loading songs for stateless set list:', error)
        } finally {
            setLoading(false)
        }
    }

    const handleCopyLink = async () => {
        try {
            await navigator.clipboard.writeText(window.location.href)
            setCopied(true)
            setTimeout(() => setCopied(false), 2500)
        } catch (err) {
            console.error('Failed to copy URL:', err)
        }
    }

    const handleSavePermanent = async () => {
        if (!setList || songs.length === 0) return
        setSaving(true)
        try {
            const payload = {
                name: setList.name,
                songs: songs.map(item => ({
                    songId: item.song.id,
                    transposition: item.transposition || 0
                }))
            }
            const res = await axios.post('/api/setlists', payload)
            setSaveSuccess('Saved to your Set Lists!')
            setTimeout(() => {
                navigate(`/setlists/${res.data.id}`)
            }, 1200)
        } catch (err) {
            console.error('Failed to save set list to database:', err)
            alert('Failed to save set list.')
        } finally {
            setSaving(false)
        }
    }

    const renderLyrics = (lyrics) => {
        if (!lyrics) return <p className="text-gray-500 italic">No lyrics provided.</p>;

        return lyrics.split('\n').map((line, i) => {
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

    if (loading) return <div className="text-center mt-10 text-amber-200/60">Loading Set List...</div>
    if (!setList) return <div className="text-center mt-10 text-gray-400">Set List not found</div>

    const editUrl = isStateless
        ? `/setlists/new?name=${encodeURIComponent(setList.name)}&songs=${searchParams.get('songs') || ''}`
        : `/setlists/${id}/edit`

    return (
        <div className="max-w-4xl mx-auto px-1 sm:px-0">
            {/* Sticky header — stacks on mobile */}
            <div className="flex flex-col sm:flex-row sm:justify-between sm:items-center gap-3 mb-6 sm:mb-8 glass-panel sm:sticky sm:top-4 z-10 !bg-navy-900/80 backdrop-blur-md">
                <div className="min-w-0 text-left">
                    <div className="flex items-center gap-2 flex-wrap">
                        <h2 className="text-xl sm:text-3xl font-heading font-bold bg-clip-text text-transparent bg-gradient-to-r from-amber-400 via-yellow-300 to-amber-500 truncate">{setList.name}</h2>
                        {isStateless && (
                            <span className="text-[10px] sm:text-xs bg-amber-500/20 text-amber-300 border border-amber-500/30 px-2 py-0.5 rounded-full font-mono shrink-0">
                                URL-only (Unsaved)
                            </span>
                        )}
                    </div>
                    <p className="text-gray-400 text-sm mt-1">{songs.length} songs</p>
                </div>

                <div className="flex gap-2 sm:gap-3 shrink-0 flex-wrap sm:flex-nowrap items-center">
                    {isStateless && (
                        <>
                            <button
                                onClick={handleCopyLink}
                                className="btn-secondary text-xs sm:text-sm flex items-center gap-1.5"
                                title="Copy direct link to this set list"
                            >
                                <svg xmlns="http://www.w3.org/2000/svg" className="h-3.5 w-3.5" viewBox="0 0 20 20" fill="currentColor">
                                    <path d="M8 3a1 1 0 011-1h2a1 1 0 110 2H9a1 1 0 01-1-1z" />
                                    <path d="M6 3a2 2 0 00-2 2v11a2 2 0 002 2h8a2 2 0 002-2V5a2 2 0 00-2-2 3 3 0 01-3 2H9a3 3 0 01-3-2z" />
                                </svg>
                                {copied ? 'Copied!' : 'Copy Link'}
                            </button>

                            <button
                                onClick={handleSavePermanent}
                                disabled={saving || songs.length === 0}
                                className="px-3 py-1.5 sm:px-4 sm:py-2 bg-amber-600/20 hover:bg-amber-600/30 text-amber-300 border border-amber-500/30 rounded-lg text-xs sm:text-sm font-medium transition-colors disabled:opacity-50"
                                title="Save this set list permanently to your account"
                            >
                                {saving ? 'Saving...' : saveSuccess || 'Save to Account'}
                            </button>
                        </>
                    )}

                    <Link to={editUrl} className="btn-secondary text-xs sm:text-sm">Edit List</Link>
                    <Link to="/setlists" className="text-gray-400 hover:text-amber-400 transition-colors text-xs sm:text-sm py-2 px-1">Set Lists</Link>
                </div>
            </div>

            <div className="space-y-8 sm:space-y-12 pb-12 sm:pb-20">
                {songs.map((item, index) => {
                    const { song, transposition, transposedLyrics } = item;
                    const actualSong = song || item;
                    const lyricsToRender = transposedLyrics || actualSong.lyrics;
                    const transVal = transposition || 0;

                    return (
                        <div key={actualSong.id || index} className="glass-panel p-4 sm:p-8 relative">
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
                    <div className="text-center py-16 sm:py-20 text-gray-500 glass-panel">
                        <p className="text-lg sm:text-xl mb-4">This set list is empty.</p>
                        <Link to={editUrl} className="btn-primary">Add Songs</Link>
                    </div>
                )}
            </div>
        </div>
    )
}

export default SetListViewer
