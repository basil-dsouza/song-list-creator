import { useEffect, useState } from 'react'
import apiClient from '../api/client'
import ConfirmDialog from './ConfirmDialog'

function AllowedUsersManager() {
    const [adminEmails, setAdminEmails] = useState([])
    const [allowedUsers, setAllowedUsers] = useState([])
    const [loading, setLoading] = useState(true)
    const [email, setEmail] = useState('')
    const [note, setNote] = useState('')
    const [submitting, setSubmitting] = useState(false)
    const [statusMsg, setStatusMsg] = useState(null)
    const [confirmRemoveEmail, setConfirmRemoveEmail] = useState(null)

    const reloadUsers = async () => {
        try {
            const res = await apiClient.get('/api/admin/allowed-users')
            setAdminEmails(res.data?.adminEmails || [])
            setAllowedUsers(res.data?.allowedUsers || [])
        } catch (err) {
            console.error('Failed to load allowed users:', err)
            setStatusMsg({
                type: 'error',
                text: err.response?.data?.error || 'Failed to load allowed users.'
            })
        } finally {
            setLoading(false)
        }
    }

    useEffect(() => {
        let cancelled = false
        apiClient.get('/api/admin/allowed-users')
            .then(res => {
                if (cancelled) return
                setAdminEmails(res.data?.adminEmails || [])
                setAllowedUsers(res.data?.allowedUsers || [])
            })
            .catch(err => {
                console.error('Failed to load allowed users:', err)
                if (!cancelled) {
                    setStatusMsg({
                        type: 'error',
                        text: err.response?.data?.error || 'Failed to load allowed users.'
                    })
                }
            })
            .finally(() => {
                if (!cancelled) setLoading(false)
            })
        return () => { cancelled = true }
    }, [])

    const handleAdd = async (e) => {
        e.preventDefault()
        if (!email.trim()) return
        setSubmitting(true)
        setStatusMsg(null)
        try {
            await apiClient.post('/api/admin/allowed-users', {
                email: email.trim(),
                note: note.trim() || null
            })
            setEmail('')
            setNote('')
            setStatusMsg({ type: 'success', text: 'Editor added to allowlist.' })
            await reloadUsers()
        } catch (err) {
            console.error('Failed to add allowed user:', err)
            setStatusMsg({
                type: 'error',
                text: err.response?.data?.error || 'Failed to add user to allowlist.'
            })
        } finally {
            setSubmitting(false)
        }
    }

    const handleRemoveConfirmed = async () => {
        const targetEmail = confirmRemoveEmail
        setConfirmRemoveEmail(null)
        if (!targetEmail) return
        setStatusMsg(null)
        try {
            await apiClient.delete('/api/admin/allowed-users', {
                params: { email: targetEmail }
            })
            setStatusMsg({ type: 'success', text: `Removed "${targetEmail}" from allowlist.` })
            await reloadUsers()
        } catch (err) {
            console.error('Failed to remove allowed user:', err)
            setStatusMsg({
                type: 'error',
                text: err.response?.data?.error || 'Failed to remove user.'
            })
        }
    }

    return (
        <div className="space-y-6">
            {/* Read-only Configured Admins */}
            <div className="glass-panel space-y-2">
                <h3 className="text-lg font-heading font-bold text-amber-200">Configured Administrators</h3>
                <p className="text-xs text-gray-400">
                    Managed via the server&apos;s <code className="text-amber-300">app.auth.admin-emails</code> configuration. Admins automatically have full Editor + Manage access.
                </p>
                {adminEmails.length === 0 ? (
                    <p className="text-xs text-gray-500 italic">No admin emails configured.</p>
                ) : (
                    <div className="flex flex-wrap gap-2 pt-1">
                        {adminEmails.map(adminEmail => (
                            <span
                                key={adminEmail}
                                className="px-3 py-1 rounded-full text-xs font-mono bg-amber-500/15 border border-amber-500/30 text-amber-200"
                            >
                                {adminEmail}
                            </span>
                        ))}
                    </div>
                )}
            </div>

            {/* Add Editor Form */}
            <div className="glass-panel space-y-4">
                <div>
                    <h3 className="text-lg font-heading font-bold text-amber-200">Allowlisted Editors</h3>
                    <p className="text-xs text-gray-400 mt-1">
                        Users listed below can sign in with Google and create, edit, and delete shared songs, persisted set lists, and song arranger configs.
                    </p>
                </div>

                {statusMsg && (
                    <div className={`p-3 rounded-lg text-xs border ${
                        statusMsg.type === 'success'
                            ? 'bg-green-500/15 text-green-200 border-green-500/30'
                            : 'bg-red-500/15 text-red-200 border-red-500/30'
                    }`}>
                        {statusMsg.text}
                    </div>
                )}

                <form onSubmit={handleAdd} className="grid grid-cols-1 sm:grid-cols-12 gap-3 items-end">
                    <div className="sm:col-span-5">
                        <label className="block text-xs text-amber-200/70 mb-1">Google Email</label>
                        <input
                            type="email"
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            placeholder="musician@gmail.com"
                            className="input-field text-sm w-full"
                            required
                        />
                    </div>
                    <div className="sm:col-span-5">
                        <label className="block text-xs text-amber-200/70 mb-1">Note (optional)</label>
                        <input
                            type="text"
                            value={note}
                            onChange={(e) => setNote(e.target.value)}
                            placeholder="e.g. Guitarist, Worship Lead"
                            className="input-field text-sm w-full"
                        />
                    </div>
                    <div className="sm:col-span-2">
                        <button
                            type="submit"
                            disabled={submitting || !email.trim()}
                            className="btn-primary w-full text-sm disabled:opacity-50"
                        >
                            {submitting ? 'Adding...' : 'Add Editor'}
                        </button>
                    </div>
                </form>

                {loading ? (
                    <p className="text-xs text-amber-200/60 py-4 text-center">Loading allowlist...</p>
                ) : allowedUsers.length === 0 ? (
                    <p className="text-xs text-gray-500 italic py-4 text-center">
                        No editors on the allowlist yet.
                    </p>
                ) : (
                    <div className="divide-y divide-amber-900/20 border-t border-amber-900/20">
                        {allowedUsers.map(user => (
                            <div
                                key={user.email}
                                className="py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2"
                            >
                                <div className="min-w-0">
                                    <div className="flex items-center gap-2 flex-wrap">
                                        <span className="font-mono text-sm text-amber-50 break-all">{user.email}</span>
                                        {user.note && (
                                            <span className="text-xs px-2 py-0.5 rounded bg-white/5 border border-white/10 text-gray-300">
                                                {user.note}
                                            </span>
                                        )}
                                    </div>
                                    <p className="text-[11px] text-gray-500 mt-0.5">
                                        {user.addedBy ? `Added by ${user.addedBy}` : 'Allowlisted'}
                                        {user.addedAt ? ` on ${new Date(user.addedAt).toLocaleDateString()}` : ''}
                                    </p>
                                </div>
                                <button
                                    type="button"
                                    onClick={() => setConfirmRemoveEmail(user.email)}
                                    className="px-3 py-1.5 rounded bg-red-900/30 hover:bg-red-900/50 text-red-300 text-xs self-start sm:self-center shrink-0"
                                >
                                    Remove
                                </button>
                            </div>
                        ))}
                    </div>
                )}
            </div>

            {confirmRemoveEmail && (
                <ConfirmDialog
                    title="Remove Editor Access"
                    message={`Remove edit access for "${confirmRemoveEmail}"?`}
                    confirmLabel="Remove"
                    destructive
                    onConfirm={handleRemoveConfirmed}
                    onCancel={() => setConfirmRemoveEmail(null)}
                />
            )}
        </div>
    )
}

export default AllowedUsersManager
