import { Link } from 'react-router-dom'
import SongSelectionList from './SongSelectionList'
import { useAuth } from '../context/useAuth'

function SongList() {
    const { isEditor } = useAuth()

    return (
        <div className="text-left max-w-4xl mx-auto px-1 sm:px-0">
            <div className="flex flex-col sm:flex-row sm:justify-between sm:items-center gap-3 mb-6">
                <h2 className="text-2xl sm:text-3xl font-heading font-bold text-amber-50">Your Songs</h2>
                {isEditor && (
                    <Link to="/new" className="btn-primary text-center sm:w-auto">Create New Song</Link>
                )}
            </div>

            <SongSelectionList mode="view" />

            {isEditor && (
                <div className="mt-8 pt-8 border-t border-amber-900/20 text-center">
                    <p className="text-gray-500 mb-4">Don't see your song? Add it now.</p>
                    <Link to="/new" className="text-amber-400 hover:text-amber-300 transition-colors">Create Metadata-only Song</Link>
                </div>
            )}
        </div>
    )
}

export default SongList
