import { useState, lazy, Suspense } from 'react'
import { useSearchParams } from 'react-router-dom'
import apiClient from '../api/client'
import { useAuth } from '../context/useAuth'
import AllowedUsersManager from './AllowedUsersManager'
import ArrangerManager from './ArrangerManager'
import TagManager from './TagManager'
import AiAssistant from './AiAssistant'
import DataExportPanel from './DataExportPanel'

const DevDebugTools = import.meta.env.DEV ? lazy(() => import('./DebugTools')) : null

const VALID_TABS = new Set(['users', 'arrangers', 'tags', 'ai', 'export', 'debug'])

function ManagePage() {
    const { devMode } = useAuth()
    const [searchParams] = useSearchParams()
    const initialTab = searchParams.get('tab')
    const initialSongId = searchParams.get('songId')
    const [activeTab, setActiveTab] = useState(
        initialTab && VALID_TABS.has(initialTab) ? initialTab : 'users'
    )
    const [seedingArrangers, setSeedingArrangers] = useState(false)
    const [seedResult, setSeedResult] = useState(null)
    const [seedingSongConfigs, setSeedingSongConfigs] = useState(false)
    const [songConfigSeedResult, setSongConfigSeedResult] = useState(null)

    const handleSeedArrangers = async () => {
        setSeedingArrangers(true)
        setSeedResult(null)
        try {
            const res = await apiClient.post('/api/admin/dev/seed-arrangers')
            setSeedResult({
                type: 'success',
                text: `Seeded ${res.data.keyboardsProcessed} keyboard catalog(s) from dev-seed/arranger-catalog-seed.json.`
            })
        } catch (err) {
            console.error('Failed to seed arrangers:', err)
            setSeedResult({
                type: 'error',
                text: err.response?.data?.message || 'Failed to seed arranger catalog (requires local profile).'
            })
        } finally {
            setSeedingArrangers(false)
        }
    }

    const handleSeedSongConfigs = async () => {
        setSeedingSongConfigs(true)
        setSongConfigSeedResult(null)
        try {
            const res = await apiClient.post('/api/admin/dev/seed-song-arranger-configs')
            setSongConfigSeedResult({
                type: 'success',
                text: `Created ${res.data.created} song arranger config(s) (skipped ${res.data.skipped}).`
            })
        } catch (err) {
            console.error('Failed to seed song arranger configs:', err)
            setSongConfigSeedResult({
                type: 'error',
                text: err.response?.data?.message || 'Failed to seed song arranger configs (requires local profile).'
            })
        } finally {
            setSeedingSongConfigs(false)
        }
    }

    return (
        <div className="max-w-5xl mx-auto px-1 sm:px-0 text-left space-y-6 pb-12">
            <div>
                <h2 className="text-2xl sm:text-3xl font-heading font-bold text-amber-50">Manage</h2>
                <p className="text-xs text-gray-400 mt-1">Catalog administration, access control &amp; tools</p>
            </div>

            <div className="flex flex-wrap gap-2 border-b border-amber-900/30 pb-2">
                <button
                    type="button"
                    onClick={() => setActiveTab('users')}
                    className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                        activeTab === 'users'
                            ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                            : 'text-gray-400 hover:text-amber-200'
                    }`}
                >
                    Allowed Users
                </button>
                <button
                    type="button"
                    onClick={() => setActiveTab('arrangers')}
                    className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                        activeTab === 'arrangers'
                            ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                            : 'text-gray-400 hover:text-amber-200'
                    }`}
                >
                    Arranger Catalog
                </button>
                <button
                    type="button"
                    onClick={() => setActiveTab('tags')}
                    className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                        activeTab === 'tags'
                            ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                            : 'text-gray-400 hover:text-amber-200'
                    }`}
                >
                    Tag Management
                </button>
                <button
                    type="button"
                    onClick={() => setActiveTab('ai')}
                    className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                        activeTab === 'ai'
                            ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                            : 'text-gray-400 hover:text-amber-200'
                    }`}
                >
                    AI Assistant
                </button>
                <button
                    type="button"
                    onClick={() => setActiveTab('export')}
                    className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                        activeTab === 'export'
                            ? 'bg-amber-500/20 text-amber-300 border border-amber-500/40'
                            : 'text-gray-400 hover:text-amber-200'
                    }`}
                >
                    Backups / Export
                </button>
                {devMode && (
                    <button
                        type="button"
                        onClick={() => setActiveTab('debug')}
                        className={`px-4 py-2 rounded-lg text-sm font-medium transition-colors ${
                            activeTab === 'debug'
                                ? 'bg-red-500/20 text-red-300 border border-red-500/40'
                                : 'text-gray-400 hover:text-red-300'
                        }`}
                    >
                        Debug / Test Tools
                    </button>
                )}
            </div>

            {activeTab === 'users' && <AllowedUsersManager />}
            {activeTab === 'arrangers' && <ArrangerManager />}
            {activeTab === 'tags' && <TagManager />}
            {activeTab === 'ai' && <AiAssistant initialSongId={initialSongId} />}
            {activeTab === 'export' && <DataExportPanel />}

            {devMode && activeTab === 'debug' && (
                <div className="space-y-6">
                    <div className="max-w-2xl mx-auto glass-panel space-y-3">
                        <h3 className="text-lg font-heading font-bold text-amber-200">Seed Sample Arranger Catalog</h3>
                        <p className="text-xs text-gray-400">
                            Loads keyboards, voices, and styles from <code className="text-amber-300">dev-seed/arranger-catalog-seed.json</code> (local profile only).
                        </p>
                        {seedResult && (
                            <div className={`p-3 rounded-lg text-xs ${seedResult.type === 'success' ? 'bg-green-500/15 text-green-200 border border-green-500/30' : 'bg-red-500/15 text-red-200 border border-red-500/30'}`}>
                                {seedResult.text}
                            </div>
                        )}
                        <button
                            type="button"
                            onClick={handleSeedArrangers}
                            disabled={seedingArrangers}
                            className="btn-primary text-sm disabled:opacity-50"
                        >
                            {seedingArrangers ? 'Seeding Arrangers...' : 'Seed Sample Arranger Catalog'}
                        </button>
                    </div>

                    <div className="max-w-2xl mx-auto glass-panel space-y-3">
                        <h3 className="text-lg font-heading font-bold text-amber-200">Seed Sample Song Arranger Configs</h3>
                        <p className="text-xs text-gray-400">
                            Links seeded songs to arranger styles &amp; voices from <code className="text-amber-300">dev-seed/song-arranger-configs-seed.json</code> (seed Songs and Arrangers first).
                        </p>
                        {songConfigSeedResult && (
                            <div className={`p-3 rounded-lg text-xs ${songConfigSeedResult.type === 'success' ? 'bg-green-500/15 text-green-200 border border-green-500/30' : 'bg-red-500/15 text-red-200 border border-red-500/30'}`}>
                                {songConfigSeedResult.text}
                            </div>
                        )}
                        <button
                            type="button"
                            onClick={handleSeedSongConfigs}
                            disabled={seedingSongConfigs}
                            className="btn-primary text-sm disabled:opacity-50"
                        >
                            {seedingSongConfigs ? 'Seeding Song Configs...' : 'Seed Sample Song Arranger Configs'}
                        </button>
                    </div>
                    {DevDebugTools && (
                        <Suspense fallback={<div className="text-center py-6 text-amber-200/60 text-sm">Loading Debug Tools...</div>}>
                            <DevDebugTools />
                        </Suspense>
                    )}
                </div>
            )}
        </div>
    )
}

export default ManagePage
