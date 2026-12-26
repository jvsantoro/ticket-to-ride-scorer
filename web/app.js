'use strict';
/* Ticket to Ride Scorer — web version (same rules and features as the Android app). */

// ---------------------------------------------------------------------------
// Rules
// ---------------------------------------------------------------------------

const BASE_ROUTES = { 1: 1, 2: 2, 3: 4, 4: 7, 5: 10, 6: 15 };
const VARIANTS = {
  USA: { label: 'USA', description: 'Base game · 10-point Longest Path bonus', routes: BASE_ROUTES, trains: 45, longest: 10, globe: 0, stations: 0, stationPts: 0 },
  EUROPE: { label: 'Europe', description: 'Unused stations +4 each · 10-point European Express', routes: { ...BASE_ROUTES, 8: 21 }, trains: 45, longest: 10, globe: 0, stations: 3, stationPts: 4 },
  USA_1910: { label: 'USA · 1910 tickets', description: '15-point Globetrotter instead of Longest Path', routes: BASE_ROUTES, trains: 45, longest: 0, globe: 15, stations: 0, stationPts: 0 },
  USA_MEGA: { label: 'USA · Mega game', description: 'Both Longest Path (10) and Globetrotter (15)', routes: BASE_ROUTES, trains: 45, longest: 10, globe: 15, stations: 0, stationPts: 0 },
};
const COLORS = {
  RED: { label: 'Red', hex: '#B3261E' }, BLUE: { label: 'Blue', hex: '#1F5FA8' }, GREEN: { label: 'Green', hex: '#2E7D4F' },
  YELLOW: { label: 'Yellow', hex: '#D4A017' }, BLACK: { label: 'Black', hex: '#3B3B3B' },
};
const COLOR_IDS = Object.keys(COLORS);
const FINAL_TRAINS = 2;
const MIN_PLAYERS = 2, MAX_PLAYERS = 5;

const V = (g) => VARIANTS[g.variant];
const longestName = (g) => (g.variant === 'EUROPE' ? 'European Express' : 'Longest Path');
const player = (g, id) => g.players.find((p) => p.id === id);
const routesOf = (g, pid) => g.routes.filter((r) => r.playerId === pid);
const trainsLeft = (g, pid) => V(g).trains - routesOf(g, pid).reduce((a, r) => a + r.length, 0);
const routePoints = (g, pid) => routesOf(g, pid).reduce((a, r) => a + r.points, 0);
const isFinalRound = (g) => g.players.some((p) => trainsLeft(g, p.id) <= FINAL_TRAINS);
const ticketsOf = (g, pid) => g.tickets[pid] || [];
function stationsLeft(g, pid) {
  const v = V(g);
  const n = g.stations[pid];
  return Math.max(0, Math.min(v.stations, n == null ? v.stations : n));
}

function scores(g) {
  const v = V(g);
  const counts = g.players.map((p) => ticketsOf(g, p.id).filter((t) => t.completed).length);
  const maxDone = Math.max(0, ...counts);
  return g.players.map((p, i) => {
    const t = ticketsOf(g, p.id);
    const hasLongest = v.longest > 0 && g.longest.includes(p.id);
    const globetrotter = v.globe > 0 && maxDone > 0 && counts[i] === maxDone; // ties all get it
    const s = {
      player: p,
      routes: routePoints(g, p.id),
      gained: t.filter((x) => x.completed).reduce((a, x) => a + x.points, 0),
      lost: t.filter((x) => !x.completed).reduce((a, x) => a + x.points, 0),
      completed: counts[i],
      missed: t.length - counts[i],
      longestBonus: hasLongest ? v.longest : 0,
      globeBonus: globetrotter ? v.globe : 0,
      stationPts: v.stations > 0 ? stationsLeft(g, p.id) * v.stationPts : 0,
      hasLongest,
    };
    s.total = s.routes + s.gained - s.lost + s.longestBonus + s.globeBonus + s.stationPts;
    return s;
  });
}

/** Rulebook tiebreaks: most points, then most completed tickets, then the Longest Path holder. */
const rankCmp = (a, b) => b.total - a.total || b.completed - a.completed || Number(b.hasLongest) - Number(a.hasLongest);
function standings(g) {
  const sorted = scores(g).sort(rankCmp);
  const out = [];
  sorted.forEach((s, i) => {
    const place = i > 0 && rankCmp(sorted[i - 1], s) === 0 ? out[i - 1].place : i + 1;
    out.push({ place, s });
  });
  return out;
}
const wonOnTiebreak = (st) => st.length > 1 && st[0].s.total === st[1].s.total && st[0].place !== st[1].place;

function summaryText(g) {
  const date = new Date(g.finishedAt || g.startedAt).toLocaleDateString(undefined, { dateStyle: 'medium' });
  return `Ticket to Ride (${V(g).label}) · ${date}\n` + standings(g).map((x) => `${x.place}. ${x.s.player.name} — ${x.s.total} pts`).join('\n');
}

// ---------------------------------------------------------------------------
// Storage (on this phone only)
// ---------------------------------------------------------------------------

const store = {
  load(key, fallback) {
    try { const v = localStorage.getItem(key); return v ? JSON.parse(v) : fallback; } catch (e) { return fallback; }
  },
  save(key, value) {
    try { if (value == null) localStorage.removeItem(key); else localStorage.setItem(key, JSON.stringify(value)); } catch (e) { /* storage full or blocked */ }
  },
};

// ---------------------------------------------------------------------------
// State
// ---------------------------------------------------------------------------

const state = {
  screen: 'setup',
  game: null,
  history: store.load('ttr.history', []),
  viewing: null,
  lastAction: null,
  openRoutes: new Set(),
  openPlayer: null,
  setup: null,
};
{
  const cur = store.load('ttr.current', null);
  state.game = cur && !cur.finishedAt ? cur : null;
  const last = state.history[0];
  state.setup = {
    variant: last ? last.variant : 'USA',
    players: last ? last.players.map((p) => ({ name: p.name, color: p.color })) : [{ name: '', color: 'RED' }, { name: '', color: 'BLUE' }],
  };
}
const inProgress = () => !!state.game && !state.game.finishedAt;
function saveGame(g) {
  state.game = g;
  if (!g.finishedAt) store.save('ttr.current', g);
}

// ---------------------------------------------------------------------------
// Small helpers
// ---------------------------------------------------------------------------

const $ = (s, root = document) => root.querySelector(s);
const esc = (s) => String(s).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const reduceMotion = () => window.matchMedia('(prefers-reduced-motion: reduce)').matches;
const plural = (n, w) => `${n} ${w}${n === 1 ? '' : 's'}`;

function shade(hex, amount) {
  const n = parseInt(hex.slice(1), 16);
  const f = (c) => Math.round(c * (1 - amount));
  return `rgb(${f(n >> 16)},${f((n >> 8) & 255)},${f(n & 255)})`;
}

const ICON = {
  back: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M19 12H5M12 19l-7-7 7-7"/></svg>',
  share: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 3v12M7 8l5-5 5 5M5 13v6a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-6"/></svg>',
  check: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M5 12l5 5L20 7"/></svg>',
  x: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18"/></svg>',
  trash: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13"/></svg>',
  down: '<svg viewBox="0 0 24 24" width="24" height="24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M6 9l6 6 6-6"/></svg>',
};

/** Boxcar in side profile, in the player's color (same drawing as the Android app). */
function boxcar(hex, width = 48, x = 0, y = 0, standalone = true) {
  const s = shade(hex, 0.35);
  const ink = 'currentColor';
  const wheels = [8, 13, 27, 32].map((cx) => `<circle cx="${cx}" cy="21" r="2.6" fill="${ink}"/><circle cx="${cx}" cy="21" r="0.9" fill="${hex}"/>`).join('');
  const parts = `<rect x="0" y="15" width="2.5" height="1.6" fill="${ink}"/><rect x="37.5" y="15" width="2.5" height="1.6" fill="${ink}"/>` +
    `<rect x="2" y="2.5" width="36" height="15" rx="1.5" fill="${hex}"/><rect x="1" y="1" width="38" height="2.2" fill="${s}"/>` +
    `<rect x="3" y="17" width="34" height="2" fill="${ink}"/><rect x="15" y="4.5" width="10" height="11.5" fill="${s}"/>` +
    `<rect x="16" y="5.5" width="8" height="9.5" fill="${hex}"/><path d="M20 5.5V15M8.5 4.5V16M31.5 4.5V16" stroke="${s}" stroke-width="0.6"/>` + wheels;
  if (!standalone) return `<g transform="translate(${x} ${y}) scale(${width / 40})">${parts}</g>`;
  return `<svg class="car-icon" width="${width}" height="${width * 0.6}" viewBox="0 0 40 24" aria-hidden="true">${parts}</svg>`;
}

// ---------------------------------------------------------------------------
// Rendering
// ---------------------------------------------------------------------------

function header({ title, subtitle, back, actions = '' }) {
  return `<div class="bar">${back ? `<button class="icon-btn" data-act="back" aria-label="Back">${ICON.back}</button>` : ''}` +
    `<div class="titles">${subtitle ? `<div class="sub">${esc(subtitle)}</div>` : ''}<h1>${esc(title)}</h1></div>${actions}</div>` +
    '<div class="track" aria-hidden="true"></div>';
}

const screens = {
  setup() {
    const su = state.setup;
    const g = state.game;
    let main = '';
    if (inProgress()) {
      main += `<button class="stub wide" data-act="resume" style="--stub-val: var(--stub-accent)"><span class="lbl">Game in progress · ${esc(g.players.map((p) => p.name).join(', '))}</span><span class="val">Resume</span></button>` +
        '<button class="text-btn" data-act="discard">Discard the game in progress</button>';
    }
    main += '<h2 class="eyebrow">Choose your map</h2><div role="radiogroup" aria-label="Map" style="display:flex;flex-direction:column;gap:10px">';
    for (const [id, v] of Object.entries(VARIANTS)) {
      main += `<button class="option" role="radio" aria-checked="${su.variant === id}" data-act="variant" data-v="${id}"><span class="radio"></span><span><span class="t">${esc(v.label)}</span><br><span class="d">${esc(v.description)}</span></span></button>`;
    }
    main += `</div><h2 class="eyebrow">Passengers (${su.players.length})</h2><p class="muted small">Tap a train car to change that player's color.</p>`;
    su.players.forEach((p, i) => {
      main += `<div class="player-row"><button class="car-btn" data-act="color" data-i="${i}" aria-label="Change color, now ${COLORS[p.color].label}">${boxcar(COLORS[p.color].hex, 48)}</button>` +
        `<input class="input" data-name="${i}" value="${esc(p.name)}" placeholder="Player ${i + 1}" maxlength="20" autocapitalize="words" autocomplete="off" enterkeyhint="next" aria-label="Player ${i + 1} name">` +
        (su.players.length > MIN_PLAYERS ? `<button class="x-btn" data-act="removePlayer" data-i="${i}" aria-label="Remove player">✕</button>` : '<span style="width:44px;flex:none"></span>') +
        '</div>';
    });
    if (su.players.length < MAX_PLAYERS) main += '<button class="add-btn" data-act="addPlayer">+ Add player</button>';
    return {
      top: header({ title: 'Ticket to Ride', subtitle: 'Score keeper', actions: '<button class="pill-btn" data-act="history">History</button>' }),
      main,
      foot: '<div class="row"><button class="primary-btn" data-act="start">Start game</button></div>',
    };
  },

  scoreboard() {
    const g = state.game;
    let main = '';
    if (isFinalRound(g)) {
      main += `<div class="banner" id="final-banner"><div class="eyebrow" style="margin:0">Last call</div><h2>Final round!</h2><p>Someone is down to ${FINAL_TRAINS} or fewer trains. Every player, including them, gets one last turn.</p></div>`;
    }
    if (state.lastAction) {
      const a = state.lastAction;
      main += `<div class="stub wide" style="--stub-val: var(--stub-accent)" role="status"><span class="lbl">${esc(a.text)}</span><span class="val">${esc(a.points)}</span></div>`;
    }
    for (const p of g.players) main += scorePlayerCard(g, p);
    return {
      top: header({
        title: V(g).label, subtitle: 'Ticket to Ride Scorer', back: true,
        actions: `<button class="pill-btn" data-act="undo" ${g.routes.length ? '' : 'disabled'}>Undo</button>`,
      }),
      main,
      foot: '<div class="row"><button class="primary-btn" data-act="endGame">End game · score tickets</button></div>',
    };
  },

  endgame() {
    const g = state.game;
    if (state.openPlayer == null || !player(g, state.openPlayer)) state.openPlayer = g.players[0].id;
    let main = '<p class="muted">Enter every destination ticket each player kept. Completed tickets add their value; unfinished ones subtract it. Tap a player to open them.</p>';
    for (const s of scores(g)) main += s.player.id === state.openPlayer ? openTicketCard(g, s) : closedTicketCard(g, s);
    return {
      top: header({ title: 'Final scoring', back: true }),
      main,
      foot: '<div class="row"><button class="primary-btn" data-act="finish">See final scores</button></div>',
    };
  },

  results() {
    const g = state.viewing || state.game;
    const st = standings(g);
    const winners = st.filter((x) => x.place === 1).map((x) => x.s.player.name);
    let main = `<div class="winner">${bunting()}<div style="height:10px"></div>${trophy()}<div class="label">${winners.length === 1 ? 'WINNER' : 'SHARED VICTORY'}</div>` +
      `<div class="names">${esc(winners.join(' & '))}</div>` +
      (wonOnTiebreak(st) ? `<div class="note">Tied on points: decided by most completed tickets, then ${longestName(g)}.</div>` : '') + '</div>';
    for (const x of st) main += standingCard(g, x);
    return {
      top: header({
        title: 'Final scores', subtitle: V(g).label, back: true,
        actions: `<button class="icon-btn" data-act="share" aria-label="Share">${ICON.share}</button>`,
      }),
      main,
      foot: state.viewing ? '' : '<div class="row"><button class="outline-btn" data-act="edit">Edit</button><button class="primary-btn" data-act="newGame">New game</button></div>',
    };
  },

  history() {
    const games = state.history;
    let main = '';
    if (!games.length) {
      main = '<p class="muted">No finished games yet.</p>';
    } else {
      const wins = {};
      for (const g of games) for (const x of standings(g)) if (x.place === 1) wins[x.s.player.name] = (wins[x.s.player.name] || 0) + 1;
      main += '<h2 class="eyebrow">Wins</h2><div class="stubs">' +
        Object.entries(wins).sort((a, b) => b[1] - a[1]).map(([n, c]) => `<span class="stub" style="--stub-val: var(--stub-accent)">${esc(n.toUpperCase())}<span class="val">${c}</span></span>`).join('') +
        `</div><h2 class="eyebrow">Games (${games.length})</h2>`;
      for (const g of games) {
        const st = standings(g);
        const when = new Date(g.finishedAt || g.startedAt).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });
        main += `<div class="card" style="--pc:${COLORS[st[0].s.player.color].hex}"><div class="hist-row">` +
          `<button class="info" data-act="viewGame" data-id="${g.id}" style="border:0;background:transparent;text-align:left;color:inherit"><div class="when">${esc(when)} · ${esc(V(g).label)}</div>` +
          `<div>${st.map((x) => `${esc(x.s.player.name)} ${x.s.total}`).join('&nbsp;&nbsp; ')}</div></button>` +
          `<button class="del-btn" data-act="deleteGame" data-id="${g.id}" aria-label="Delete game">${ICON.trash}</button></div></div>`;
      }
    }
    return { top: header({ title: 'History', subtitle: 'Past journeys', back: true }), main, foot: '' };
  },
};

function scorePlayerCard(g, p) {
  const hex = COLORS[p.color].hex;
  const trains = trainsLeft(g, p.id);
  const claimed = g.routes.map((r, i) => ({ ...r, i })).filter((r) => r.playerId === p.id);
  const buttons = Object.entries(V(g).routes).map(([len, pts]) => {
    len = Number(len);
    return `<button class="route" data-act="claim" data-pid="${p.id}" data-len="${len}" ${trains < len ? 'disabled' : ''} aria-label="Claim a ${len}-train route, plus ${pts}">` +
      `<span class="cars">${'<i></i>'.repeat(len)}</span><span><b>${len}</b> <span class="dot">·</span> <b class="pts">+${pts}</b></span></button>`;
  }).join('');
  let routesList = '';
  if (claimed.length) {
    const open = state.openRoutes.has(p.id);
    routesList = `<button class="text-btn" data-act="toggleRoutes" data-pid="${p.id}">${open ? 'Hide claimed routes' : `Show claimed routes (${claimed.length})`}</button>`;
    if (open) {
      routesList += '<p class="muted small" style="margin-top:-6px">In the order claimed. Tap a route to remove it.</p><div class="stubs">' +
        claimed.map((r) => `<button class="stub light" data-act="removeRoute" data-i="${r.i}" aria-label="Remove ${r.length}-train route">${r.length} TRAINS<span class="val">+${r.points}</span><span class="x" aria-hidden="true">✕</span></button>`).join('') + '</div>';
    }
  }
  return `<div class="card" data-card="${p.id}" style="--pc:${hex}"><div class="body">` +
    `<div class="head">${boxcar(hex, 48)}<div class="who"><div class="name">${esc(p.name)}</div>` +
    `<div class="small ${trains <= FINAL_TRAINS ? 'warn' : 'muted'}">${trains} trains left · ${plural(claimed.length, 'route')}</div></div>` +
    `<div class="score" data-roll="route-${p.id}" data-val="${routePoints(g, p.id)}">${routePoints(g, p.id)}</div></div>` +
    `<div class="routes">${buttons}</div>${routesList}</div></div>`;
}

function closedTicketCard(g, s) {
  const p = s.player;
  const n = ticketsOf(g, p.id).length;
  return `<button class="card" data-act="openPlayer" data-pid="${p.id}" style="--pc:${COLORS[p.color].hex}"><div class="body"><div class="head">` +
    `${boxcar(COLORS[p.color].hex, 40)}<div class="who"><div class="name" style="font-size:20px">${esc(p.name)}</div>` +
    `<div class="muted small">${n ? `${plural(n, 'ticket')} entered` : 'No tickets entered yet'}</div></div>` +
    `<div class="score sm" data-roll="total-${p.id}" data-val="${s.total}">${s.total}</div><span class="muted">${ICON.down}</span></div></div></button>`;
}

function openTicketCard(g, s) {
  const p = s.player;
  const v = V(g);
  const tickets = ticketsOf(g, p.id);
  let detail = `Routes ${s.routes} · Tickets +${s.gained} / −${s.lost}`;
  if (s.longestBonus) detail += ` · ${longestName(g)} +${s.longestBonus}`;
  if (s.stationPts) detail += ` · Stations +${s.stationPts}`;
  if (s.globeBonus) detail += ` · Globetrotter +${s.globeBonus}`;
  let html = `<div class="card" data-card="${p.id}" style="--pc:${COLORS[p.color].hex}"><div class="body">` +
    `<div class="head">${boxcar(COLORS[p.color].hex, 48)}<div class="who"><div class="name">${esc(p.name)}</div></div>` +
    `<div class="score md" data-roll="total-${p.id}" data-val="${s.total}">${s.total}</div></div><div class="muted small">${esc(detail)}</div>`;
  if (tickets.length) {
    html += '<div class="stubs">' + tickets.map((t, i) =>
      `<button class="stub ${t.completed ? 'done' : 'missed'}" data-act="removeTicket" data-pid="${p.id}" data-i="${i}" aria-label="Remove ticket">${t.completed ? 'DONE' : 'MISSED'}` +
      `<span class="val">${t.completed ? '+' : '−'}${t.points}</span><span class="x" aria-hidden="true">✕</span></button>`).join('') +
      '</div><p class="muted small">Tap a ticket to remove it.</p>';
  }
  html += `<label class="field">Ticket value<input class="input" id="tv-${p.id}" data-ticket="${p.id}" inputmode="numeric" pattern="[0-9]*" maxlength="2" autocomplete="off" enterkeyhint="done"></label>` +
    `<div class="two" id="tb-${p.id}"><button class="done-btn" data-act="ticket" data-done="1" data-pid="${p.id}" disabled>${ICON.check}Completed</button>` +
    `<button class="miss-btn" data-act="ticket" data-done="0" data-pid="${p.id}" disabled>${ICON.x}Unfinished</button></div>`;
  if (v.longest) {
    html += `<label class="check"><input type="checkbox" data-act="longest" data-pid="${p.id}" ${s.hasLongest ? 'checked' : ''}>` +
      `<span>${longestName(g)} <b style="color:var(--primary)">+${v.longest}</b> <span class="muted small">· tick every tied player</span></span></label>`;
  }
  if (v.stations) {
    const left = stationsLeft(g, p.id);
    html += `<div class="stepper"><span>Unused stations (+${v.stationPts} each)</span>` +
      `<button class="step-btn" data-act="stations" data-pid="${p.id}" data-d="-1" ${left > 0 ? '' : 'disabled'} aria-label="One fewer station">−</button>` +
      `<b style="min-width:24px;text-align:center">${left}</b>` +
      `<button class="step-btn" data-act="stations" data-pid="${p.id}" data-d="1" ${left < v.stations ? '' : 'disabled'} aria-label="One more station">+</button></div>`;
  }
  if (v.globe) {
    html += `<p style="margin:0">${s.globeBonus ? `Globetrotter +${s.globeBonus} (most tickets completed)` : `Globetrotter: ${s.completed} completed`}</p>`;
  }
  return html + '</div></div>';
}

function standingCard(g, x) {
  const s = x.s;
  const v = V(g);
  const lens = routesOf(g, s.player.id).map((r) => r.length);
  const line = (label, pts) => `<div><span>${esc(label)}</span><b class="${pts < 0 ? 'neg' : ''}">${pts > 0 ? '+' + pts : pts < 0 ? '−' + -pts : '0'}</b></div>`;
  let lines = line(`Routes (${lens.length})`, s.routes);
  if (lens.length) lines += `<div class="lens">Lengths claimed, in order: ${lens.join(', ')}</div>`;
  lines += line(`Tickets completed (${s.completed})`, s.gained) + line(`Tickets not completed (${s.missed})`, -s.lost);
  if (v.longest) lines += line(longestName(g), s.longestBonus);
  if (v.globe) lines += line('Globetrotter', s.globeBonus);
  if (v.stations) lines += line(`Unused stations (${stationsLeft(g, s.player.id)})`, s.stationPts);
  return `<div class="card" style="--pc:${COLORS[s.player.color].hex}"><div class="body"><div class="head">` +
    `<span class="place ${x.place === 1 ? 'first' : ''}">${x.place}</span>${boxcar(COLORS[s.player.color].hex, 40)}` +
    `<div class="who"><div class="name">${esc(s.player.name)}</div></div><div class="score md">${s.total}</div></div>` +
    `<div class="lines">${lines}</div></div></div>`;
}

function bunting() {
  const flags = ['#B3261E', '#1F5FA8', '#D4A017', '#2E7D4F', '#FBF5E6'];
  let f = '';
  for (let i = 0; i < 11; i++) f += `<path d="M${i * 10 + 1} 1h8l-4 13z" fill="${flags[i % 5]}"/>`;
  return `<svg viewBox="0 0 110 15" width="100%" height="22" preserveAspectRatio="none" aria-hidden="true"><path d="M0 1H110" style="stroke:var(--brass)" stroke-width="1"/>${f}</svg>`;
}
function trophy() {
  const c = 'currentColor';
  return `<svg viewBox="0 0 24 24" width="52" height="52" style="color:var(--stub-accent)" aria-hidden="true"><path d="M6 3h12c0 8-3 11-6 11S6 11 6 3z" fill="${c}"/>` +
    `<path d="M6 5.5a2.5 2.5 0 0 0 0 5M18 5.5a2.5 2.5 0 0 1 0 5" fill="none" stroke="${c}" stroke-width="1.6"/>` +
    `<rect x="11" y="14" width="2" height="4" fill="${c}"/><rect x="7" y="18" width="10" height="3" fill="${c}"/></svg>`;
}

// Score roll-up: remember what each score showed last and count to the new value.
const shown = new Map();
function rollScores() {
  document.querySelectorAll('[data-roll]').forEach((el) => {
    const key = el.dataset.roll;
    const to = Number(el.dataset.val);
    const from = shown.has(key) ? shown.get(key) : to;
    shown.set(key, to);
    if (from === to || reduceMotion()) { el.textContent = to; return; }
    const start = performance.now();
    const tick = (now) => {
      const t = Math.min(1, (now - start) / 450);
      el.textContent = Math.round(from + (to - from) * (1 - Math.pow(1 - t, 3)));
      if (t < 1) requestAnimationFrame(tick);
    };
    el.textContent = from;
    requestAnimationFrame(tick);
  });
}

function render() {
  const view = screens[state.screen]();
  $('#top').innerHTML = view.top;
  $('#main').innerHTML = view.main;
  $('#foot').innerHTML = view.foot || '';
  document.body.dataset.screen = state.screen;
  rollScores();
  wakeLock(state.screen === 'scoreboard');
}

function go(screen) {
  state.screen = screen;
  render();
  window.scrollTo(0, 0);
}

// ---------------------------------------------------------------------------
// Effects: whistle, passing train, confetti, screen awake
// ---------------------------------------------------------------------------

const whistle = new Audio('whistle.mp3');
whistle.preload = 'auto';
function playWhistle() {
  try { whistle.currentTime = 0; const p = whistle.play(); if (p) p.catch(() => {}); } catch (e) { /* no sound */ }
  if (navigator.vibrate) navigator.vibrate([120, 80, 300]);
}

function runTrain(pid, cars) {
  if (reduceMotion()) return;
  const card = document.querySelector(`[data-card="${pid}"]`);
  if (!card) return;
  const hex = COLORS[player(state.game, pid).color].hex;
  const carW = 22, gap = 3, locoW = 30;
  const w = locoW + cars * (carW + gap);
  let svg = `<svg class="train" width="${w}" height="18" viewBox="0 0 ${w} 18" aria-hidden="true">`;
  for (let i = 0; i < cars; i++) svg += boxcar(hex, carW, i * (carW + gap), 18 - carW * 0.6, false);
  const lx = cars * (carW + gap);
  const css = getComputedStyle(document.documentElement);
  const loco = css.getPropertyValue('--stub-dark').trim(), brass = css.getPropertyValue('--stub-accent').trim(), ink = 'currentColor';
  svg += `<rect x="${lx}" y="3" width="9" height="12" fill="${loco}"/><rect x="${lx + 2}" y="4.5" width="5" height="3.5" fill="${brass}"/>` +
    `<rect x="${lx}" y="8" width="19" height="7" rx="2" fill="${loco}"/><rect x="${lx + 16}" y="3" width="3" height="5" fill="${loco}"/>` +
    `<rect x="${lx}" y="14.5" width="30" height="1.2" fill="${brass}"/>` +
    [5, 13, 21].map((x) => `<circle cx="${lx + x}" cy="15.8" r="2.2" fill="${ink}"/>`).join('') + '</svg>';
  card.insertAdjacentHTML('beforeend', svg);
  const el = card.lastElementChild;
  el.style.setProperty('--from', `${-w}px`);
  el.style.setProperty('--to', `${card.clientWidth}px`);
  el.addEventListener('animationend', () => el.remove());
}

function confetti() {
  if (reduceMotion()) return;
  const canvas = $('#confetti');
  const ctx = canvas.getContext('2d');
  const dpr = window.devicePixelRatio || 1;
  const W = (canvas.width = innerWidth * dpr), H = (canvas.height = innerHeight * dpr);
  const colors = [...Object.values(COLORS).map((c) => c.hex), '#E9C46A', '#FBF5E6'];
  const pieces = Array.from({ length: 110 }, () => ({
    x: Math.random(), drift: (Math.random() - 0.5) * 0.3, delay: Math.random() * 0.35, speed: 0.7 + Math.random() * 0.6,
    w: 6 + Math.random() * 6, h: 9 + Math.random() * 8, spin: (Math.random() - 0.5) * 8 * Math.PI, c: colors[(Math.random() * colors.length) | 0],
  }));
  const start = performance.now();
  const frame = (now) => {
    const t = Math.min(1, (now - start) / 3600);
    ctx.clearRect(0, 0, W, H);
    for (const p of pieces) {
      const l = Math.max(0, Math.min(1, (t - p.delay) / (1 - p.delay)));
      if (l <= 0) continue;
      const y = (-0.08 + l * p.speed * 1.25) * H;
      const x = (p.x + p.drift * l + 0.02 * Math.sin(l * 18 + p.x * 10)) * W;
      ctx.save();
      ctx.globalAlpha = l > 0.8 ? (1 - l) / 0.2 : 1;
      ctx.translate(x, y);
      ctx.rotate(p.spin * l);
      ctx.fillStyle = p.c;
      const h = p.h * dpr * (0.35 + 0.65 * Math.abs(Math.cos(l * 9 + p.x * 6)));
      ctx.fillRect((-p.w * dpr) / 2, -h / 2, p.w * dpr, h);
      ctx.restore();
    }
    if (t < 1) requestAnimationFrame(frame); else ctx.clearRect(0, 0, W, H);
  };
  requestAnimationFrame(frame);
}

let lock = null;
async function wakeLock(on) {
  try {
    if (on && !lock && 'wakeLock' in navigator && document.visibilityState === 'visible') {
      lock = await navigator.wakeLock.request('screen');
      lock.addEventListener('release', () => { lock = null; });
    } else if (!on && lock) {
      await lock.release();
      lock = null;
    }
  } catch (e) { lock = null; }
}
document.addEventListener('visibilitychange', () => { if (document.visibilityState === 'visible') wakeLock(state.screen === 'scoreboard'); });

// ---------------------------------------------------------------------------
// Actions
// ---------------------------------------------------------------------------

function back() {
  const s = state.screen;
  if (s === 'scoreboard' || s === 'history') go('setup');
  else if (s === 'endgame') go(state.game && state.game.finishedAt ? 'results' : 'scoreboard');
  else if (s === 'results') {
    if (state.viewing) { state.viewing = null; go('history'); } else go('endgame');
  }
}

function startGame() {
  const su = state.setup;
  const now = Date.now();
  saveGame({
    id: now, startedAt: now, variant: su.variant,
    players: su.players.map((p, i) => ({ id: i, name: p.name.trim() || `Player ${i + 1}`, color: p.color })),
    routes: [], tickets: {}, longest: [], stations: {}, finishedAt: null,
  });
  state.lastAction = null;
  state.openRoutes = new Set();
  state.openPlayer = null;
  shown.clear(); // new game: scores start at 0 instead of counting down from the last game
  go('scoreboard');
}

function claim(pid, len) {
  const g = state.game;
  const pts = V(g).routes[len];
  if (pts == null || trainsLeft(g, pid) < len) return;
  const wasFinal = isFinalRound(g);
  saveGame({ ...g, routes: [...g.routes, { playerId: pid, length: len, points: pts }] });
  state.lastAction = { text: `${player(g, pid).name} claimed a ${len}-train route`, points: `+${pts}` };
  render();
  runTrain(pid, len);
  if (!wasFinal && isFinalRound(state.game)) {
    playWhistle(); // inside the tap, so iPhone allows the sound
    setTimeout(() => window.scrollTo({ top: 0, behavior: reduceMotion() ? 'auto' : 'smooth' }), 150);
  } else if (navigator.vibrate) navigator.vibrate(10);
}

function addTicket(pid, completed) {
  const input = document.getElementById(`tv-${pid}`);
  const val = parseInt(input && input.value, 10);
  if (!(val > 0)) return;
  const g = state.game;
  saveGame({ ...g, tickets: { ...g.tickets, [pid]: [...ticketsOf(g, pid), { points: val, completed }] } });
  render();
  const again = document.getElementById(`tv-${pid}`);
  if (again) again.focus(); // keep the keyboard up for the next ticket
}

const actions = {
  back,
  history: () => go('history'),
  resume: () => { if (inProgress()) go('scoreboard'); },
  discard: () => {
    if (!confirm('Discard the game in progress?')) return;
    state.game = null; store.save('ttr.current', null); state.lastAction = null; render();
  },
  variant: (d) => { state.setup.variant = d.v; render(); },
  color: (d) => {
    const ps = state.setup.players, i = Number(d.i);
    const used = new Set(ps.filter((_, j) => j !== i).map((p) => p.color));
    let k = COLOR_IDS.indexOf(ps[i].color);
    for (let n = 0; n < COLOR_IDS.length; n++) { k = (k + 1) % COLOR_IDS.length; if (!used.has(COLOR_IDS[k])) break; }
    ps[i].color = COLOR_IDS[k];
    render();
  },
  removePlayer: (d) => { state.setup.players.splice(Number(d.i), 1); render(); },
  addPlayer: () => {
    const used = new Set(state.setup.players.map((p) => p.color));
    state.setup.players.push({ name: '', color: COLOR_IDS.find((c) => !used.has(c)) });
    render();
  },
  start: () => { if (!inProgress() || confirm('Start a new game? The game in progress will be discarded.')) startGame(); },
  undo: () => {
    const g = state.game;
    const last = g.routes[g.routes.length - 1];
    if (!last) return;
    saveGame({ ...g, routes: g.routes.slice(0, -1) });
    state.lastAction = { text: `Undid ${player(g, last.playerId).name}'s ${last.length}-train route`, points: `−${last.points}` };
    render();
  },
  claim: (d) => claim(Number(d.pid), Number(d.len)),
  toggleRoutes: (d) => {
    const pid = Number(d.pid);
    if (state.openRoutes.has(pid)) state.openRoutes.delete(pid); else state.openRoutes.add(pid);
    render();
  },
  removeRoute: (d) => {
    const g = state.game, i = Number(d.i), r = g.routes[i];
    if (!r) return;
    saveGame({ ...g, routes: g.routes.filter((_, j) => j !== i) });
    state.lastAction = { text: `Removed ${player(g, r.playerId).name}'s ${r.length}-train route`, points: `−${r.points}` };
    render();
  },
  endGame: () => go('endgame'),
  openPlayer: (d) => { state.openPlayer = Number(d.pid); render(); },
  ticket: (d) => addTicket(Number(d.pid), d.done === '1'),
  removeTicket: (d) => {
    const g = state.game, pid = Number(d.pid), i = Number(d.i);
    saveGame({ ...g, tickets: { ...g.tickets, [pid]: ticketsOf(g, pid).filter((_, j) => j !== i) } });
    render();
  },
  longest: (d) => {
    const g = state.game, pid = Number(d.pid);
    saveGame({ ...g, longest: g.longest.includes(pid) ? g.longest.filter((x) => x !== pid) : [...g.longest, pid] });
    render();
  },
  stations: (d) => {
    const g = state.game, pid = Number(d.pid);
    const n = Math.max(0, Math.min(V(g).stations, stationsLeft(g, pid) + Number(d.d)));
    saveGame({ ...g, stations: { ...g.stations, [pid]: n } });
    render();
  },
  finish: () => {
    const g = state.game;
    const done = { ...g, finishedAt: g.finishedAt || Date.now() };
    state.game = done;
    state.history = [done, ...state.history.filter((x) => x.id !== done.id)];
    store.save('ttr.history', state.history);
    store.save('ttr.current', null);
    state.viewing = null;
    go('results');
    confetti();
    if (navigator.vibrate) navigator.vibrate(200);
  },
  edit: () => go('endgame'),
  newGame: () => {
    state.game = null; store.save('ttr.current', null); state.viewing = null; state.lastAction = null;
    const g = state.history[0];
    if (g) state.setup = { variant: g.variant, players: g.players.map((p) => ({ name: p.name, color: p.color })) };
    go('setup');
  },
  share: async () => {
    const text = summaryText(state.viewing || state.game);
    try {
      if (navigator.share) await navigator.share({ text });
      else { await navigator.clipboard.writeText(text); alert('Scores copied.'); }
    } catch (e) { /* cancelled */ }
  },
  viewGame: (d) => { state.viewing = state.history.find((g) => String(g.id) === d.id) || null; if (state.viewing) go('results'); },
  deleteGame: (d) => {
    if (!confirm('Delete this game?')) return;
    state.history = state.history.filter((g) => String(g.id) !== d.id);
    store.save('ttr.history', state.history);
    render();
  },
};

document.addEventListener('click', (e) => {
  const el = e.target.closest('[data-act]');
  if (!el || el.disabled) return;
  const fn = actions[el.dataset.act];
  if (!fn) return;
  if (el.type === 'checkbox') { fn(el.dataset); return; } // let the box tick, then re-render
  e.preventDefault();
  fn(el.dataset);
});

document.addEventListener('input', (e) => {
  const el = e.target;
  if (el.dataset.name != null) {
    state.setup.players[Number(el.dataset.name)].name = el.value.slice(0, 20);
  } else if (el.dataset.ticket != null) {
    el.value = el.value.replace(/\D/g, '').slice(0, 2);
    const ok = parseInt(el.value, 10) > 0;
    document.querySelectorAll(`#tb-${el.dataset.ticket} button`).forEach((b) => { b.disabled = !ok; });
  }
});

document.addEventListener('keydown', (e) => {
  if (e.key !== 'Enter') return;
  const el = e.target;
  if (el.dataset.ticket != null) { e.preventDefault(); addTicket(Number(el.dataset.ticket), true); }
  else if (el.dataset.name != null) {
    e.preventDefault();
    const next = document.querySelector(`[data-name="${Number(el.dataset.name) + 1}"]`);
    if (next) next.focus(); else el.blur();
  }
});

// While typing, hide the bottom bar and keep the field (and the ticket buttons) above the keyboard.
document.addEventListener('focusin', (e) => {
  const el = e.target;
  if (!el.matches('input.input')) return;
  document.body.classList.add('typing');
  const target = el.dataset.ticket != null ? document.getElementById(`tb-${el.dataset.ticket}`) : el;
  setTimeout(() => target && target.scrollIntoView({ block: 'center', behavior: reduceMotion() ? 'auto' : 'smooth' }), 350);
});
document.addEventListener('focusout', (e) => {
  if (e.target.matches('input.input')) setTimeout(() => {
    if (!document.activeElement || !document.activeElement.matches('input.input')) document.body.classList.remove('typing');
  }, 50);
});

render();

if ('serviceWorker' in navigator && location.protocol === 'https:') {
  navigator.serviceWorker.register('sw.js').catch(() => {});
}
