import { useState, useEffect } from 'react'
import axios from 'axios'
import { Link } from 'react-router-dom'

function AddToSetListModal({ songId, onClose }) {
    const [setLists, setSetLists] = useState([])
    const [configs, setConfigs] = useState([])
    const [selectedConfigId, setSelectedConfigId] = useState('') // '' = Auto, '-1' = None, '<id>' = explicit
    const [loading, setLoading] = useState(true)
    const [addingTo, setAddingTo] = useState(null)
    const [message, setMessage] = useState(null)

    useEffect(() => {
        let cancelled = false
        Promise.all([
            axios.get('/api/setlists'),
            axios.get(`/api/songs/${songId}/arranger-configs`)
        ])
            .then(([slRes, cfgRes]) => {
                if (cancelled) return
                setSetLists(slRes.data)
                setConfigs(cfgRes.data)
            })
            .catch(error => console.error(error))
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => { cancelled = true }
    }, [songId])

    const handleAdd = async (setListId, setListName) => {
        setAddingTo(setListId)
        setMessage(null)
        try {
            console.log(`[AddToSetListModal] Adding song ${songId} to setlist ${setListId}`)
            const query = selectedConfigId !== '' ? `?arrangerConfigId=${selectedConfigId}` : ''
            await axios.post(`/api/setlists/${setListId}/songs/${songId}${query}`)
            console.log(`[AddToSetListModal] Added song ${songId} to setlist ${setListId}`)
            setMessage({ type: 'success', text: `Added to ${setListName}!` })
            setTimeout(() => {
                onClose()
            }, 1000)
        } catch (error) {
            console.error('[AddToSetListModal] Error adding song:', error)
            setMessage({ type: 'error', text: 'Failed to add song.' })
            setAddingTo(null)
        }
    }

    return (
        <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-end sm:items-center justify-center p-0 sm:p-4">
            <div className="bg-navy-900 border border-amber-900/30 rounded-t-2xl sm:rounded-xl shadow-2xl max-w-md w-full p-5 sm:p-6 relative max-h-[85vh] sm:max-h-auto text-left">
                <button
                    onClick={onClose}
                    className="absolute top-4 right-4 text-gray-400 hover:text-amber-400 transition-colors"
                >
                    ✕
                </button>

                <h3 className="text-lg sm:text-xl font-heading font-bold mb-4 text-amber-50">Add to Set List</h3>

                {message && (
                    <div className={`mb-4 p-3 rounded-lg text-sm ${message.type === 'success' ? 'bg-green-500/15 text-green-200 border border-green-500/20' : 'bg-red-500/15 text-red-200 border border-red-500/20'}`}>
                        {message.text}
                    </div>
                )}

                {configs.length > 0 && (
                    <div className="mb-4">
                        <label className="block text-xs text-amber-200/70 mb-1">Arranger Config for Set List</label>
                        <select
                            value={selectedConfigId}
                            onChange={(e) => setSelectedConfigId(e.target.value)}
                            className="input-field text-xs sm:text-sm !py-2"
                        >
                            <option value="">Auto (Use Set List Keyboard Default)</option>
                            {configs.map(dto => (
                                <option key={dto.config.id} value={dto.config.id}>
                                    {dto.keyboardModel}: {dto.config.label || dto.style?.name || 'Custom Config'}
                                </option>
                            ))}
                            <option value="-1">None (Hide Arranger Config)</option>
                        </select>
                    </div>
                )}

                {loading ? (
                    <div className="text-center py-8 text-amber-200/60">Loading...</div>
                ) : setLists.length === 0 ? (
                    <div className="text-center py-8">
                        <p className="text-gray-400 mb-4">No set lists found.</p>
                        <Link to="/setlists/new" className="text-amber-400 hover:text-amber-300 transition-colors">Create a Set List</Link>
                    </div>
                ) : (
                    <div className="space-y-2 max-h-60 overflow-y-auto pr-2 custom-scrollbar">
                        {setLists.map(list => (
                            <button
                                key={list.id}
                                disabled={addingTo !== null}
                                onClick={() => handleAdd(list.id, list.name)}
                                className="w-full text-left p-3 rounded-lg bg-white/5 hover:bg-white/10 border border-amber-900/10 transition-colors flex justify-between items-center group"
                            >
                                <span className="font-medium group-hover:text-amber-400 transition-colors">{list.name}</span>
                                <span className="text-xs text-gray-500">{list.songs?.length ?? list.songIds?.length ?? 0} songs</span>
                            </button>
                        ))}
                    </div>
                )}

                <div className="mt-6 text-center">
                    <button onClick={onClose} className="text-gray-500 hover:text-amber-400 text-sm transition-colors">Cancel</button>
                </div>
            </div>
        </div>
    )
}

export default AddToSetListModal
