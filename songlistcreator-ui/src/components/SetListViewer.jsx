import { useState, useEffect } from 'react'
import { useParams, useSearchParams, Link, useNavigate } from 'react-router-dom'
import axios from 'axios'
import ArrangerConfigSummary from './ArrangerConfigSummary'
import { useAuth } from '../context/useAuth'
import LyricsDisplay from './LyricsDisplay'
import ZoomControls from './ZoomControls'

function parseSongEntriesParam(songsParam) {
    if (!songsParam || !songsParam.trim()) return []
    // Format: "101:0,102:2:5004,103:-1:none"
    return songsParam.split(',').map(entry => {
        const parts = entry.trim().split(':')
        const songId = parts[0]
        const transposition = parseInt(parts[1] || '0', 10) || 0
        const cfgToken = parts[2]
        let arrangerConfigId = null
        if (cfgToken === 'none') {
            arrangerConfigId = -1
        } else if (cfgToken && /^\d+$/.test(cfgToken)) {
            arrangerConfigId = parseInt(cfgToken, 10)
        }
        return { songId, transposition, arrangerConfigId }
    }).filter(e => e.songId)
}

function SetListViewer() {
    const { id } = useParams()
    const [searchParams] = useSearchParams()
    const navigate = useNavigate()
    const { isEditor } = useAuth()

    const [setList, setSetList] = useState(null)
    const [songs, setSongs] = useState([])
    const [loading, setLoading] = useState(true)
    const [copied, setCopied] = useState(false)
    const [saving, setSaving] = useState(false)
    const [saveSuccess, setSaveSuccess] = useState(null)
    const [lyricsOnly, setLyricsOnly] = useState(false)
    const [zoom, setZoom] = useState(100)

    const isStateless = !id

    useEffect(() => {
        let cancelled = false

        const load = async () => {
            if (id) {
                try {
                    const [setListRes, songsRes] = await Promise.all([
                        axios.get(`/api/setlists/${id}`),
                        axios.get(`/api/setlists/${id}/songs`)
                    ])
                    if (cancelled) return
                    setSetList(setListRes.data)
                    setSongs(songsRes.data)
                } catch (error) {
                    console.error('Error fetching setlist or songs:', error)
                } finally {
                    if (!cancelled) setLoading(false)
                }
                return
            }

            const name = searchParams.get('name') || 'Quick Set List'
            const keyboardParam = searchParams.get('keyboard')
            const keyboardId = keyboardParam && /^\d+$/.test(keyboardParam) ? parseInt(keyboardParam, 10) : null
            const songEntries = parseSongEntriesParam(searchParams.get('songs'))

            if (songEntries.length === 0) {
                if (!cancelled) {
                    setSetList({ name, id: null, keyboardId })
                    setSongs([])
                    setLoading(false)
                }
                return
            }

            try {
                const resolvePromise = axios.post('/api/arranger-configs/resolve', {
                    keyboardId,
                    entries: songEntries.map(e => ({
                        songId: Number(e.songId),
                        arrangerConfigId: e.arrangerConfigId
                    }))
                }).catch(() => ({ data: [] }))

                const songPromises = songEntries.map(async ({ songId, transposition, arrangerConfigId }) => {
                    try {
                        if (transposition !== 0) {
                            const res = await axios.get(`/api/songs/${songId}/transpose?semitones=${transposition}`)
                            return {
                                song: res.data,
                                transposition,
                                arrangerConfigId,
                                transposedLyrics: res.data.lyrics
                            }
                        }
                        const res = await axios.get(`/api/songs/${songId}`)
                        return {
                            song: res.data,
                            transposition: 0,
                            arrangerConfigId,
                            transposedLyrics: res.data.lyrics
                        }
                    } catch (err) {
                        console.error(`Failed to load song ${songId}:`, err)
                        return null
                    }
                })

                const [resolvedRes, ...fetchedSongs] = await Promise.all([resolvePromise, ...songPromises])
                if (cancelled) return

                const resolvedList = resolvedRes?.data || []
                const merged = fetchedSongs
                    .map((item, idx) => item ? { ...item, arrangerConfig: resolvedList[idx] || null } : null)
                    .filter(Boolean)

                setSetList({ name, id: null, keyboardId })
                setSongs(merged)
            } catch (error) {
                console.error('Error loading songs for stateless set list:', error)
            } finally {
                if (!cancelled) setLoading(false)
            }
        }

        load()
        return () => { cancelled = true }
    }, [id, searchParams])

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
                keyboardId: setList.keyboardId || null,
                songs: songs.map(item => ({
                    songId: item.song.id,
                    transposition: item.transposition || 0,
                    arrangerConfigId: item.arrangerConfigId ?? null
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

    if (loading) return <div className="text-center mt-10 text-amber-200/60">Loading Set List...</div>
    if (!setList) return <div className="text-center mt-10 text-gray-400">Set List not found</div>

    const keyboardQuery = searchParams.get('keyboard') ? `&keyboard=${encodeURIComponent(searchParams.get('keyboard'))}` : ''
    const editUrl = isStateless
        ? `/setlists/new?name=${encodeURIComponent(setList.name)}${keyboardQuery}&songs=${searchParams.get('songs') || ''}`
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

                <div className="flex gap-2 sm:gap-3 shrink-0 flex-wrap items-center">
                    <ZoomControls zoom={zoom} onChange={setZoom} />

                    <button
                        type="button"
                        onClick={() => setLyricsOnly(!lyricsOnly)}
                        aria-pressed={lyricsOnly}
                        className={`px-3 py-1.5 sm:py-2 rounded-lg text-xs sm:text-sm font-medium border transition-colors ${lyricsOnly
                                ? 'bg-amber-500/25 text-amber-200 border-amber-400/50'
                                : 'bg-white/5 text-gray-300 border-amber-900/30 hover:bg-white/10'
                            }`}
                        title="Hide chords and arranger settings for singers"
                    >
                        Lyrics Only
                    </button>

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

                            {isEditor && (
                                <button
                                    onClick={handleSavePermanent}
                                    disabled={saving || songs.length === 0}
                                    className="px-3 py-1.5 sm:px-4 sm:py-2 bg-amber-600/20 hover:bg-amber-600/30 text-amber-300 border border-amber-500/30 rounded-lg text-xs sm:text-sm font-medium transition-colors disabled:opacity-50"
                                    title="Save this set list permanently to your account"
                                >
                                    {saving ? 'Saving...' : saveSuccess || 'Save to Account'}
                                </button>
                            )}
                        </>
                    )}

                    {(isStateless || isEditor) && (
                        <Link to={editUrl} className="btn-secondary text-xs sm:text-sm">Edit List</Link>
                    )}
                    <Link to="/setlists" className="text-gray-400 hover:text-amber-400 transition-colors text-xs sm:text-sm py-2 px-1">Set Lists</Link>
                </div>
            </div>

            <div className="space-y-8 sm:space-y-12 pb-12 sm:pb-20">
                {songs.map((item, index) => {
                    const { song, transposition, transposedLyrics, arrangerConfig } = item
                    const actualSong = song || item
                    const lyricsToRender = transposedLyrics || actualSong.lyrics
                    const transVal = transposition || 0

                    return (
                        <div key={actualSong.id || index} className="glass-panel p-4 sm:p-8 relative text-left">
                            <div className="absolute top-3 right-3 sm:top-4 sm:right-4 text-amber-500/15 font-heading text-xl sm:text-2xl italic">#{index + 1}</div>
                            <div className="border-b border-amber-900/20 pb-3 sm:pb-4 mb-4 sm:mb-6 space-y-2.5">
                                <div>
                                    <h3 className="text-xl sm:text-2xl font-heading font-bold text-amber-50">{actualSong.title}</h3>
                                    <p className="text-amber-400/70">{actualSong.artist}</p>
                                    <div className="flex gap-3 sm:gap-4 mt-2 text-xs text-gray-400 font-mono items-center flex-wrap">
                                        {!lyricsOnly && actualSong.key && <span>Key: {actualSong.key}</span>}
                                        {!lyricsOnly && transVal !== 0 && (
                                            <span className={`px-2 py-0.5 rounded ${transVal > 0 ? 'bg-amber-900/30 text-amber-200' : 'bg-rose-900/30 text-rose-200'}`}>
                                                Transposed {transVal > 0 ? '+' : ''}{transVal}
                                            </span>
                                        )}
                                        {actualSong.timeSignature && <span>Time: {actualSong.timeSignature}</span>}
                                        {actualSong.tempo && <span>Tempo: {actualSong.tempo}</span>}
                                        {actualSong.rhythm && <span>Rhythm: {actualSong.rhythm}</span>}
                                    </div>
                                </div>

                                {!lyricsOnly && arrangerConfig && (
                                    <ArrangerConfigSummary dto={arrangerConfig} compact />
                                )}
                            </div>

                            <div className="font-mono text-base sm:text-lg whitespace-pre-wrap staff-lines">
                                <div style={{ fontSize: `${zoom}%` }}>
                                    <LyricsDisplay lyrics={lyricsToRender} lyricsOnly={lyricsOnly} />
                                </div>
                            </div>
                        </div>
                    )
                })}

                {songs.length === 0 && (
                    <div className="text-center py-16 sm:py-20 text-gray-500 glass-panel">
                        <p className="text-lg sm:text-xl mb-4">This set list is empty.</p>
                        {(isStateless || isEditor) && (
                            <Link to={editUrl} className="btn-primary">Add Songs</Link>
                        )}
                    </div>
                )}
            </div>
        </div>
    )
}

export default SetListViewer
