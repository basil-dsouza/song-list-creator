export function parseSongEntriesParam(songsParam) {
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

export function encodeSongEntriesParam(songs) {
    return (songs || []).map(s => {
        const sid = s.songId || s.id
        const trans = s.transposition || 0
        const cfg = s.arrangerConfigId
        if (cfg === -1) return `${sid}:${trans}:none`
        if (cfg && cfg > 0) return `${sid}:${trans}:${cfg}`
        return `${sid}:${trans}`
    }).join(',')
}
