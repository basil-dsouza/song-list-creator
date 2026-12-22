import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import apiClient from '../api/client'

function SetListList() {
    const [setLists, setSetLists] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState(null)

    useEffect(() => {
        let cancelled = false
        apiClient.get('/api/setlists')
            .then(response => {
                if (!cancelled) {
                    setError(null)
                    setSetLists(response.data)
                }
            })
            .catch(err => {
                console.error('Error fetching setlists:', err)
                if (!cancelled) setError('Failed to load set lists. Please try again.')
            })
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => { cancelled = true }
    }, [])

    const fetchSetLists = async () => {
        setLoading(true)
        setError(null)
        try {
            const response = await apiClient.get('/api/setlists')
            setSetLists(response.data)
        } catch (err) {
            console.error('Error fetching setlists:', err)
            setError('Failed to load set lists. Please try again.')
        } finally {
            setLoading(false)
        }
    }

    if (loading) return <div className="text-center mt-10 text-amber-200/60">Loading...</div>

    return (
        <div className="text-left max-w-4xl mx-auto px-1 sm:px-0">
            <div className="flex flex-col sm:flex-row sm:justify-between sm:items-center gap-3 mb-6">
                <h2 className="text-2xl sm:text-3xl font-heading font-bold text-amber-50">Your Set Lists</h2>
                <Link to="/setlists/new" className="btn-primary text-center sm:w-auto">Create New Set List</Link>
            </div>

            {error ? (
                <div className="glass-panel text-center py-10 space-y-3 border-red-500/30" role="alert">
                    <p className="text-red-300 text-sm">{error}</p>
                    <button type="button" onClick={fetchSetLists} className="btn-secondary text-sm">
                        Retry
                    </button>
                </div>
            ) : setLists.length === 0 ? (
                <div className="glass-panel text-center py-10">
                    <p className="text-gray-400 mb-4">No set lists yet.</p>
                    <Link to="/setlists/new" className="btn-primary">Create your first set list</Link>
                </div>
            ) : (
                <div className="grid gap-4 sm:grid-cols-2">
                    {setLists.map(setList => (
                        <Link key={setList.id} to={`/setlists/${setList.id}`}>
                            <div className="song-card group">
                                <h3 className="text-lg sm:text-xl font-bold group-hover:text-amber-400 transition-colors">{setList.name}</h3>
                                <p className="text-gray-400 text-sm">{setList.songs?.length ?? setList.songIds?.length ?? 0} songs</p>
                            </div>
                        </Link>
                    ))}
                </div>
            )}

            <div className="mt-8 pt-6 border-t border-amber-900/20 text-center">
                <p className="text-gray-500 text-xs sm:text-sm mb-2">Want to prepare a set list without saving it to your account?</p>
                <Link to="/setlists/new" className="text-amber-400 hover:text-amber-300 transition-colors text-xs sm:text-sm font-medium">
                    Create a shareable URL-only set list →
                </Link>
            </div>
        </div>
    )
}

export default SetListList
