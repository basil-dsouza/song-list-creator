const CHROMATIC_SHARP = ['C', 'C#', 'D', 'D#', 'E', 'F', 'F#', 'G', 'G#', 'A', 'A#', 'B']
const FLAT_TO_SHARP = {
  Db: 'C#',
  Eb: 'D#',
  Gb: 'F#',
  Ab: 'G#',
  Bb: 'A#',
}

function transposeChordRoot(root, semitones) {
  const normalized = FLAT_TO_SHARP[root] || root
  const idx = CHROMATIC_SHARP.indexOf(normalized)
  if (idx === -1) return root
  const nextIdx = (idx + semitones + 120) % 12
  return CHROMATIC_SHARP[nextIdx]
}

function transposeChord(chord, semitones) {
  if (!chord || !semitones) return chord
  return chord.replace(/^([A-G][#b]?)(.*)$/, (_, root, suffix) => {
    const rest = suffix.replace(/\/([A-G][#b]?)/, (__, bass) => `/${transposeChordRoot(bass, semitones)}`)
    return `${transposeChordRoot(root, semitones)}${rest}`
  })
}

function transposeLyrics(lyrics, semitones) {
  if (!lyrics || !semitones) return lyrics
  return lyrics.replace(/\[([^\]]+)\]/g, (_, chord) => `[${transposeChord(chord, semitones)}]`)
}

function computeTags(songs) {
  const counts = new Map()
  for (const song of songs) {
    const seen = new Set()
    for (const raw of song.tags || []) {
      const tag = String(raw || '').trim()
      if (tag && !seen.has(tag)) {
        seen.add(tag)
        counts.set(tag, (counts.get(tag) || 0) + 1)
      }
    }
  }
  return Array.from(counts.entries())
    .map(([name, count]) => ({ name, count }))
    .sort((a, b) => a.name.localeCompare(b.name))
}

function buildAuthResponse(auth) {
  if (auth.role === 'ANONYMOUS') {
    return {
      authenticated: false,
      email: null,
      name: null,
      picture: null,
      role: 'ANONYMOUS',
      devMode: auth.devMode,
      googleClientId: auth.googleClientId,
    }
  }
  const emailMap = {
    VIEWER: 'viewer@example.com',
    EDITOR: 'editor@example.com',
    ADMIN: 'admin@example.com',
  }
  const nameMap = {
    VIEWER: 'Test Viewer',
    EDITOR: 'Test Editor',
    ADMIN: 'Test Admin',
  }
  return {
    authenticated: true,
    email: emailMap[auth.role] || 'user@example.com',
    name: nameMap[auth.role] || 'Test User',
    picture: null,
    role: auth.role,
    devMode: auth.devMode,
    googleClientId: auth.googleClientId,
  }
}

export function createSeedState({ role = 'ANONYMOUS', devMode = false, googleClientId = null } = {}) {
  const styles = [
    {
      id: 301,
      keyboardId: 100,
      name: 'PianoBallad',
      genre: 'Ballad',
      subGenre: 'Piano',
      bankCategory: 'Ballad',
      bankPage: 1,
      slotNumber: 1,
      timeSig: '4/4',
      feel: 'Straight',
      styleClass: 'Pro',
      defaultBpm: 72,
      bpmMin: 60,
      bpmMax: 90,
      energyTags: ['Soft', 'Worship'],
      favorite: true,
      notes: 'Warm acoustic ballad',
      otsEntries: [{ slot: 1, part: 'R1', voiceName: 'ConcertGrand' }],
    },
    {
      id: 302,
      keyboardId: 100,
      name: 'AcousticPop',
      genre: 'Pop',
      subGenre: 'Acoustic',
      bankCategory: 'Pop & Rock',
      bankPage: 2,
      slotNumber: 4,
      timeSig: '4/4',
      feel: 'Swing',
      styleClass: 'Session',
      defaultBpm: 118,
      bpmMin: 100,
      bpmMax: 135,
      energyTags: ['Upbeat'],
      favorite: false,
      notes: 'Bright acoustic strumming',
      otsEntries: [{ slot: 1, part: 'R1', voiceName: 'WarmPad' }],
    },
  ]

  const voices = [
    {
      id: 201,
      keyboardId: 100,
      name: 'ConcertGrand',
      bankCategory: 'Piano',
      bankPage: 1,
      slotNumber: 1,
      voiceType: 'S.Art!',
      tags: ['Warm', 'Acoustic'],
      favorite: true,
      notes: 'Primary piano patch',
    },
    {
      id: 202,
      keyboardId: 100,
      name: 'WarmPad',
      bankCategory: 'Synth Pad',
      bankPage: 1,
      slotNumber: 3,
      voiceType: 'Live!',
      tags: ['Ambient', 'Worship'],
      favorite: false,
      notes: 'Soft pad layer',
    },
  ]

  const keyboards = [
    {
      keyboard: {
        id: 100,
        manufacturer: 'Yamaha',
        model: 'PSR-SX700',
        series: 'PSR-SX',
        notes: 'Main gig keyboard',
        referenceUrl: 'https://example.com/sx700',
        styleSections: ['Main A', 'Main B', 'Main C', 'Main D'],
        otsCount: 4,
        voiceParts: ['R1', 'R2', 'R3', 'Left'],
      },
      styleCount: styles.length,
      voiceCount: voices.length,
    },
  ]

  const songs = [
    {
      id: 1,
      title: 'Amazing Grace',
      artist: 'John Newton',
      key: 'C',
      timeSignature: '3/4',
      tempo: '72 BPM',
      tags: ['Hymn', 'Worship'],
      lyrics: '[C]Amazing [F]grace how [C]sweet the sound\n[G]That saved a wretch like [C]me',
    },
    {
      id: 2,
      title: 'Oceans',
      artist: 'Hillsong United',
      key: 'D',
      timeSignature: '4/4',
      tempo: '66 BPM',
      tags: ['Worship', 'Modern'],
      lyrics: '[Bm]You call me out upon the [G]waters',
    },
    {
      id: 3,
      title: 'Joyful Joyful',
      artist: 'Beethoven',
      key: 'G',
      timeSignature: '4/4',
      tempo: '118 BPM',
      tags: ['Hymn', 'Upbeat'],
      lyrics: '[G]Joyful joyful [D]we adore Thee',
    },
  ]

  const arrangerConfigsBySong = {
    1: [
      {
        config: {
          id: 501,
          songId: 1,
          keyboardId: 100,
          label: 'Ballad Piano',
          default: true,
          tempo: '72',
          registration: 'Bank 1 / 1',
          otsSlot: 1,
          notes: 'Soft intro',
        },
        keyboardModel: 'PSR-SX700',
        style: styles[0],
        voices: [
          {
            voiceId: 201,
            voiceName: 'ConcertGrand',
            part: 'R1',
            slotNumber: 1,
            bankCategory: 'Piano',
            bankPage: 1,
          },
        ],
      },
    ],
  }

  const setLists = [
    {
      id: 10,
      name: 'Sunday Morning',
      keyboardId: 100,
      songs: [
        { songId: 1, transposition: 0, arrangerConfigId: 501 },
        { songId: 2, transposition: 2, arrangerConfigId: null },
      ],
    },
  ]

  return {
    auth: { role, devMode, googleClientId },
    songs,
    keyboards,
    styles,
    voices,
    arrangerConfigsBySong,
    setLists,
    adminEmails: ['admin@example.com'],
    allowedUsers: [
      {
        email: 'editor@example.com',
        note: 'Band leader',
        addedBy: 'admin@example.com',
        addedAt: '2026-01-15T12:00:00Z',
      },
    ],
    nextSongId: 4,
    nextSetListId: 11,
  }
}

export async function setupMockApi(page, options = {}) {
  const { failRoutes = {}, ...stateOptions } = options
  const activeFailRoutes = { ...failRoutes }
  const state = createSeedState(stateOptions)
  const requests = []
  const consumedOnce = new Set()

  const clearFailRoute = (key) => {
    delete activeFailRoutes[key]
  }

  const fulfillJson = (route, status, body) =>
    route.fulfill({
      status,
      contentType: 'application/json',
      body: JSON.stringify(body),
    })

  const findArrangerConfig = (songId, keyboardId, arrangerConfigId) => {
    const list = state.arrangerConfigsBySong[songId] || []
    if (arrangerConfigId === -1) return null
    if (arrangerConfigId != null) {
      return list.find(dto => Number(dto.config.id) === Number(arrangerConfigId)) || null
    }
    if (keyboardId != null) {
      return (
        list.find(dto => Number(dto.config.keyboardId) === Number(keyboardId) && dto.config.default) ||
        list.find(dto => Number(dto.config.keyboardId) === Number(keyboardId)) ||
        null
      )
    }
    return list.find(dto => dto.config.default) || list[0] || null
  }

  await page.route((url) => url.pathname.startsWith('/api/'), async (route) => {
    const request = route.request()
    const method = request.method().toUpperCase()
    const url = new URL(request.url())
    const pathname = url.pathname
    const rawBody = request.postData()
    let body = null
    if (rawBody) {
      try {
        body = JSON.parse(rawBody)
      } catch {
        body = rawBody
      }
    }

    requests.push({ method, pathname, search: url.search, body })

    const failKeyMethod = `${method} ${pathname}`
    const failConfig = activeFailRoutes[failKeyMethod] || activeFailRoutes[pathname]
    const activeKey = activeFailRoutes[failKeyMethod] ? failKeyMethod : pathname
    if (failConfig && !(failConfig.once && consumedOnce.has(activeKey))) {
      if (failConfig.once) consumedOnce.add(activeKey)
      return fulfillJson(route, failConfig.status ?? 500, failConfig.body ?? { error: 'Mocked failure' })
    }

    // Auth routes
    if (method === 'GET' && pathname === '/api/auth/me') {
      return fulfillJson(route, 200, buildAuthResponse(state.auth))
    }
    if (method === 'POST' && pathname === '/api/auth/dev-login') {
      state.auth.role = body?.role || 'ANONYMOUS'
      return fulfillJson(route, 200, buildAuthResponse(state.auth))
    }
    if (method === 'POST' && pathname === '/api/auth/logout') {
      state.auth.role = 'ANONYMOUS'
      return fulfillJson(route, 200, buildAuthResponse(state.auth))
    }

    // Song specific static sub-routes (must come before /api/songs/:id)
    if (method === 'GET' && pathname === '/api/songs/tags') {
      return fulfillJson(route, 200, computeTags(state.songs))
    }
    if (method === 'POST' && pathname === '/api/songs/format') {
      return fulfillJson(route, 200, { formattedText: '[C]Formatted [G]lyrics' })
    }
    if (method === 'GET' && pathname === '/api/songs') {
      return fulfillJson(route, 200, state.songs)
    }
    if (method === 'POST' && pathname === '/api/songs') {
      const created = {
        id: state.nextSongId++,
        title: body?.title || 'Untitled',
        artist: body?.artist || '',
        key: body?.key || 'C',
        timeSignature: body?.timeSignature || null,
        tempo: body?.tempo || null,
        tags: body?.tags || [],
        lyrics: body?.lyrics || '',
      }
      state.songs.push(created)
      return fulfillJson(route, 201, created)
    }

    // Song transpose route
    const transposeMatch = pathname.match(/^\/api\/songs\/(\d+)\/transpose$/)
    if (method === 'GET' && transposeMatch) {
      const song = state.songs.find(s => Number(s.id) === Number(transposeMatch[1]))
      if (!song) return fulfillJson(route, 404, { error: 'Song not found' })
      const semitones = parseInt(url.searchParams.get('semitones') || '0', 10) || 0
      return fulfillJson(route, 200, {
        ...song,
        key: transposeChord(song.key, semitones),
        lyrics: transposeLyrics(song.lyrics, semitones),
      })
    }

    // Song arranger config routes
    const songCfgDeleteMatch = pathname.match(/^\/api\/songs\/(\d+)\/arranger-configs\/(\d+)$/)
    if (method === 'DELETE' && songCfgDeleteMatch) {
      const songId = Number(songCfgDeleteMatch[1])
      const cfgId = Number(songCfgDeleteMatch[2])
      state.arrangerConfigsBySong[songId] = (state.arrangerConfigsBySong[songId] || [])
        .filter(dto => Number(dto.config.id) !== cfgId)
      return route.fulfill({ status: 204 })
    }
    const songCfgMatch = pathname.match(/^\/api\/songs\/(\d+)\/arranger-configs$/)
    if (method === 'GET' && songCfgMatch) {
      const songId = Number(songCfgMatch[1])
      return fulfillJson(route, 200, state.arrangerConfigsBySong[songId] || [])
    }

    // Generic /api/songs/:id
    const songMatch = pathname.match(/^\/api\/songs\/(\d+)$/)
    if (songMatch) {
      const songId = Number(songMatch[1])
      const idx = state.songs.findIndex(s => Number(s.id) === songId)
      if (idx === -1) return fulfillJson(route, 404, { error: 'Song not found' })
      if (method === 'GET') {
        return fulfillJson(route, 200, state.songs[idx])
      }
      if (method === 'PUT') {
        state.songs[idx] = { ...state.songs[idx], ...body, id: songId }
        return fulfillJson(route, 200, state.songs[idx])
      }
      if (method === 'DELETE') {
        state.songs.splice(idx, 1)
        return route.fulfill({ status: 204 })
      }
    }

    // Arranger config resolve
    if (method === 'POST' && pathname === '/api/arranger-configs/resolve') {
      const keyboardId = body?.keyboardId ?? null
      const entries = Array.isArray(body?.entries) ? body.entries : []
      const resolved = entries.map(entry =>
        findArrangerConfig(Number(entry.songId), keyboardId, entry.arrangerConfigId ?? null)
      )
      return fulfillJson(route, 200, resolved)
    }

    // Set lists
    if (method === 'GET' && pathname === '/api/setlists') {
      return fulfillJson(route, 200, state.setLists)
    }
    if (method === 'POST' && pathname === '/api/setlists') {
      const created = {
        id: state.nextSetListId++,
        name: body?.name || 'Untitled Set List',
        keyboardId: body?.keyboardId ?? null,
        songs: Array.isArray(body?.songs) ? body.songs : [],
      }
      state.setLists.push(created)
      return fulfillJson(route, 201, created)
    }

    const setListAddSongMatch = pathname.match(/^\/api\/setlists\/(\d+)\/songs\/(\d+)$/)
    if (method === 'POST' && setListAddSongMatch) {
      const setList = state.setLists.find(sl => Number(sl.id) === Number(setListAddSongMatch[1]))
      if (!setList) return fulfillJson(route, 404, { error: 'Set list not found' })
      const songId = Number(setListAddSongMatch[2])
      const cfgParam = url.searchParams.get('arrangerConfigId')
      const arrangerConfigId = cfgParam !== null ? Number(cfgParam) : null
      setList.songs.push({ songId, transposition: 0, arrangerConfigId })
      return fulfillJson(route, 200, setList)
    }

    const setListSongsMatch = pathname.match(/^\/api\/setlists\/(\d+)\/songs$/)
    if (method === 'GET' && setListSongsMatch) {
      const setList = state.setLists.find(sl => Number(sl.id) === Number(setListSongsMatch[1]))
      if (!setList) return fulfillJson(route, 404, { error: 'Set list not found' })
      const result = (setList.songs || [])
        .map(entry => {
          const song = state.songs.find(s => Number(s.id) === Number(entry.songId))
          if (!song) return null
          const transposition = entry.transposition || 0
          return {
            song,
            transposition,
            transposedLyrics: transposeLyrics(song.lyrics, transposition),
            arrangerConfig: findArrangerConfig(song.id, setList.keyboardId, entry.arrangerConfigId ?? null),
          }
        })
        .filter(Boolean)
      return fulfillJson(route, 200, result)
    }

    const setListMatch = pathname.match(/^\/api\/setlists\/(\d+)$/)
    if (setListMatch) {
      const slId = Number(setListMatch[1])
      const idx = state.setLists.findIndex(sl => Number(sl.id) === slId)
      if (idx === -1) return fulfillJson(route, 404, { error: 'Set list not found' })
      if (method === 'GET') {
        return fulfillJson(route, 200, state.setLists[idx])
      }
      if (method === 'PUT') {
        state.setLists[idx] = { ...state.setLists[idx], ...body, id: slId }
        return fulfillJson(route, 200, state.setLists[idx])
      }
      if (method === 'DELETE') {
        state.setLists.splice(idx, 1)
        return route.fulfill({ status: 204 })
      }
    }

    // Keyboards / Styles / Voices
    if (method === 'GET' && pathname === '/api/keyboards') {
      return fulfillJson(route, 200, state.keyboards)
    }
    const adminKbMatch = pathname.match(/^\/api\/admin\/keyboards\/(\d+)$/)
    if (method === 'PUT' && adminKbMatch) {
      const kbId = Number(adminKbMatch[1])
      const entry = state.keyboards.find(k => Number(k.keyboard.id) === kbId)
      if (!entry) return fulfillJson(route, 404, { error: 'Keyboard not found' })
      entry.keyboard = { ...entry.keyboard, ...body, id: kbId }
      return fulfillJson(route, 200, entry.keyboard)
    }
    if (method === 'POST' && pathname === '/api/admin/keyboards') {
      const createdKb = { id: 101, ...body }
      state.keyboards.push({ keyboard: createdKb, styleCount: 0, voiceCount: 0 })
      return fulfillJson(route, 201, createdKb)
    }
    const styleFavMatch = pathname.match(/^\/api\/keyboards\/(\d+)\/styles\/(\d+)\/favorite$/)
    if (method === 'PUT' && styleFavMatch) {
      const style = state.styles.find(s => Number(s.id) === Number(styleFavMatch[2]))
      if (!style) return fulfillJson(route, 404, { error: 'Style not found' })
      style.favorite = Boolean(body?.favorite)
      return fulfillJson(route, 200, style)
    }
    const voiceFavMatch = pathname.match(/^\/api\/keyboards\/(\d+)\/voices\/(\d+)\/favorite$/)
    if (method === 'PUT' && voiceFavMatch) {
      const voice = state.voices.find(v => Number(v.id) === Number(voiceFavMatch[2]))
      if (!voice) return fulfillJson(route, 404, { error: 'Voice not found' })
      voice.favorite = Boolean(body?.favorite)
      return fulfillJson(route, 200, voice)
    }
    const stylesMatch = pathname.match(/^\/api\/keyboards\/(\d+)\/styles$/)
    if (method === 'GET' && stylesMatch) {
      const kbId = Number(stylesMatch[1])
      return fulfillJson(route, 200, state.styles.filter(s => Number(s.keyboardId) === kbId))
    }
    const voicesMatch = pathname.match(/^\/api\/keyboards\/(\d+)\/voices$/)
    if (method === 'GET' && voicesMatch) {
      const kbId = Number(voicesMatch[1])
      return fulfillJson(route, 200, state.voices.filter(v => Number(v.keyboardId) === kbId))
    }

    // Admin routes
    if (method === 'GET' && pathname === '/api/admin/export/songs') {
      const payload = {
        exportedAt: '2026-12-22T23:00:00Z',
        version: 1,
        type: 'songs',
        count: state.songs.length,
        songs: state.songs,
      }
      return route.fulfill({
        status: 200,
        contentType: 'application/json; charset=utf-8',
        headers: { 'Content-Disposition': 'attachment; filename="songs-export-2026-12-22.json"' },
        body: JSON.stringify(payload, null, 2),
      })
    }
    if (method === 'GET' && pathname === '/api/admin/export/setlists') {
      const payload = {
        exportedAt: '2026-12-22T23:00:00Z',
        version: 1,
        type: 'setlists',
        count: state.setLists.length,
        setLists: state.setLists,
      }
      return route.fulfill({
        status: 200,
        contentType: 'application/json; charset=utf-8',
        headers: { 'Content-Disposition': 'attachment; filename="setlists-export-2026-12-22.json"' },
        body: JSON.stringify(payload, null, 2),
      })
    }
    if (method === 'GET' && pathname === '/api/admin/allowed-users') {
      return fulfillJson(route, 200, {
        adminEmails: state.adminEmails,
        allowedUsers: state.allowedUsers,
      })
    }
    if (method === 'POST' && pathname === '/api/admin/allowed-users') {
      const email = String(body?.email || '').trim().toLowerCase()
      state.allowedUsers.push({
        email,
        note: body?.note || null,
        addedBy: 'admin@example.com',
        addedAt: '2026-12-22T00:00:00Z',
      })
      return fulfillJson(route, 201, { email })
    }
    if (method === 'DELETE' && pathname === '/api/admin/allowed-users') {
      const email = String(url.searchParams.get('email') || '').trim().toLowerCase()
      state.allowedUsers = state.allowedUsers.filter(u => u.email.toLowerCase() !== email)
      return route.fulfill({ status: 204 })
    }
    if (method === 'PUT' && pathname === '/api/admin/tags/rename') {
      const oldTag = String(body?.oldTag || '')
      const newTag = String(body?.newTag || '')
      let updatedSongs = 0
      for (const song of state.songs) {
        if ((song.tags || []).includes(oldTag)) {
          const next = new Set(song.tags.map(t => (t === oldTag ? newTag : t)))
          song.tags = Array.from(next)
          updatedSongs++
        }
      }
      return fulfillJson(route, 200, { updatedSongs })
    }
    if (method === 'DELETE' && pathname === '/api/admin/tags') {
      const tag = String(url.searchParams.get('tag') || '')
      let updatedSongs = 0
      for (const song of state.songs) {
        if ((song.tags || []).includes(tag)) {
          song.tags = song.tags.filter(t => t !== tag)
          updatedSongs++
        }
      }
      return fulfillJson(route, 200, { updatedSongs })
    }

    return fulfillJson(route, 404, { error: `Unmocked route: ${method} ${pathname}` })
  })

  return { requests, state, clearFailRoute }
}

export function expectNoPageErrors(page) {
  const errors = []
  page.on('pageerror', (err) => {
    errors.push(err)
  })
  return () => {
    if (errors.length > 0) {
      throw new Error(`Unexpected page error(s):\n${errors.map(e => e.stack || e.message).join('\n')}`)
    }
  }
}
