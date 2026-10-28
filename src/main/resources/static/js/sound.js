// Sound for the site: short effects for answers and the escape game, and background music in
// the game. Effects are made here with the Web Audio API (no files, nothing to license); the
// music is two CC0 loops in /audio (see audio/CREDITS.md).
//
// Both can be switched off from the speaker button in the header or from the game's side panel.
// The choice is remembered on this device. Nothing plays until the visitor has clicked something,
// which browsers require anyway.
(function () {
  'use strict';

  const KEY = 'cssim-sound';
  const TRACKS = { maze: '/audio/maze.mp3', boss: '/audio/boss.mp3' };
  // The MP3s start with ~42 ms of encoder silence and end with ~12 ms; skipping both gives a
  // seamless loop instead of a hiccup every 18 seconds.
  const LOOP_START = 0.045;
  const LOOP_TAIL = 0.014;
  const MUSIC_LEVEL = 0.18;
  const EFFECTS_LEVEL = 0.5;

  const prefs = { effects: true, music: true };
  try {
    const saved = JSON.parse(localStorage.getItem(KEY) || '{}');
    if (typeof saved.effects === 'boolean') prefs.effects = saved.effects;
    if (typeof saved.music === 'boolean') prefs.music = saved.music;
  } catch (e) { /* storage blocked: use the defaults */ }

  let ctx = null;
  let effectsBus = null;
  let musicBus = null;
  const buffers = {};
  let wanted = null;          // the track the current view asks for, or null
  let playing = null;         // { name, source, gain }

  function audio() {
    if (ctx) return ctx;
    const Context = window.AudioContext || window.webkitAudioContext;
    if (!Context) return null;
    ctx = new Context();
    effectsBus = ctx.createGain();
    effectsBus.gain.value = EFFECTS_LEVEL;
    effectsBus.connect(ctx.destination);
    musicBus = ctx.createGain();
    musicBus.gain.value = MUSIC_LEVEL;
    musicBus.connect(ctx.destination);
    return ctx;
  }

  function save() {
    try { localStorage.setItem(KEY, JSON.stringify(prefs)); } catch (e) { /* not saved */ }
  }

  // ---------------------------------------------------------------- effects

  /** One soft tone: a quick attack and a smooth fade, so nothing clicks or blares. */
  function tone(freq, start, length, { type = 'sine', level = 0.3, slideTo = null } = {}) {
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(freq, start);
    if (slideTo) osc.frequency.exponentialRampToValueAtTime(slideTo, start + length);
    gain.gain.setValueAtTime(0.0001, start);
    gain.gain.exponentialRampToValueAtTime(level, start + 0.012);
    gain.gain.exponentialRampToValueAtTime(0.0001, start + length);
    osc.connect(gain).connect(effectsBus);
    osc.start(start);
    osc.stop(start + length + 0.02);
  }

  /** A short burst of filtered noise: a whoosh or a thud. */
  function noise(start, length, { from = 2000, to = 400, level = 0.2, q = 1 } = {}) {
    const frames = Math.ceil(ctx.sampleRate * length);
    const buffer = ctx.createBuffer(1, frames, ctx.sampleRate);
    const data = buffer.getChannelData(0);
    for (let i = 0; i < frames; i++) data[i] = Math.random() * 2 - 1;
    const source = ctx.createBufferSource();
    source.buffer = buffer;
    const filter = ctx.createBiquadFilter();
    filter.type = 'bandpass';
    filter.Q.value = q;
    filter.frequency.setValueAtTime(from, start);
    filter.frequency.exponentialRampToValueAtTime(to, start + length);
    const gain = ctx.createGain();
    gain.gain.setValueAtTime(0.0001, start);
    gain.gain.exponentialRampToValueAtTime(level, start + 0.02);
    gain.gain.exponentialRampToValueAtTime(0.0001, start + length);
    source.connect(filter).connect(gain).connect(effectsBus);
    source.start(start);
  }

  const EFFECTS = {
    // Moving about the maze: barely there, so walking never gets tiring.
    step: (t) => tone(180, t, 0.07, { type: 'triangle', level: 0.12, slideTo: 140 }),
    turn: (t) => noise(t, 0.09, { from: 900, to: 1600, level: 0.05, q: 0.8 }),
    bump: (t) => tone(110, t, 0.14, { type: 'sine', level: 0.25, slideTo: 70 }),
    // Picking an answer and the verdict.
    select: (t) => tone(660, t, 0.06, { type: 'sine', level: 0.12 }),
    correct: (t) => { tone(659, t, 0.14, { level: 0.22 }); tone(988, t + 0.09, 0.26, { level: 0.2 }); },
    wrong: (t) => { tone(330, t, 0.16, { type: 'triangle', level: 0.2 }); tone(247, t + 0.12, 0.3, { type: 'triangle', level: 0.18 }); },
    // Game moments.
    question: (t) => { tone(520, t, 0.1, { level: 0.14 }); tone(780, t + 0.07, 0.16, { level: 0.12 }); },
    key: (t) => [784, 988, 1319].forEach((f, i) => tone(f, t + i * 0.07, 0.22, { level: 0.16 })),
    barrier: (t) => { noise(t, 0.45, { from: 400, to: 3200, level: 0.16, q: 1.4 }); tone(392, t + 0.1, 0.3, { level: 0.1, slideTo: 784 }); },
    floor: (t) => [523, 659, 784, 1047].forEach((f, i) => tone(f, t + i * 0.09, 0.32, { level: 0.15 })),
    hit: (t) => { noise(t, 0.2, { from: 1800, to: 300, level: 0.22 }); tone(150, t, 0.25, { level: 0.25, slideTo: 80 }); },
    life: (t) => [440, 349, 262].forEach((f, i) => tone(f, t + i * 0.13, 0.3, { type: 'triangle', level: 0.16 })),
    win: (t) => [523, 659, 784, 1047, 1319].forEach((f, i) => tone(f, t + i * 0.11, 0.5, { level: 0.15 })),
    lose: (t) => [392, 330, 262, 196].forEach((f, i) => tone(f, t + i * 0.16, 0.4, { type: 'triangle', level: 0.15 })),
  };

  function play(name) {
    if (!prefs.effects || !EFFECTS[name] || !audio()) return;
    if (ctx.state === 'suspended') ctx.resume();
    EFFECTS[name](ctx.currentTime + 0.01);
  }

  // ---------------------------------------------------------------- music

  async function load(name) {
    if (!buffers[name]) {
      buffers[name] = fetch(TRACKS[name])
        .then((response) => {
          if (!response.ok) throw new Error(`music ${response.status}`);
          return response.arrayBuffer();
        })
        .then((data) => new Promise((resolve, reject) => ctx.decodeAudioData(data, resolve, reject)));
    }
    return buffers[name];
  }

  function fadeOut(track, seconds) {
    if (!track) return;
    const now = ctx.currentTime;
    track.gain.gain.cancelScheduledValues(now);
    track.gain.gain.setValueAtTime(track.gain.gain.value, now);
    track.gain.gain.linearRampToValueAtTime(0, now + seconds);
    track.source.stop(now + seconds + 0.05);
  }

  /** Brings what is playing in line with what is wanted and allowed. */
  async function sync() {
    const target = prefs.music && !document.hidden ? wanted : null;
    if (playing && playing.name === target) return;
    if (!ctx && !target) return;
    if (!audio()) return;

    fadeOut(playing, 0.8);
    playing = null;
    if (!target) return;

    let buffer;
    try {
      buffer = await load(target);
    } catch (e) {
      buffers[target] = null;   // try again next time
      return;
    }
    // The wanted track may have changed while it was loading.
    const now = prefs.music && !document.hidden ? wanted : null;
    if (now !== target || (playing && playing.name === target)) return;

    if (ctx.state === 'suspended') ctx.resume();
    const source = ctx.createBufferSource();
    source.buffer = buffer;
    source.loop = true;
    source.loopStart = LOOP_START;
    source.loopEnd = buffer.duration - LOOP_TAIL;
    const gain = ctx.createGain();
    gain.gain.setValueAtTime(0, ctx.currentTime);
    gain.gain.linearRampToValueAtTime(1, ctx.currentTime + 1.5);
    source.connect(gain).connect(musicBus);
    source.start(0, LOOP_START);
    playing = { name: target, source, gain };
  }

  /** Asks for a track ('maze' or 'boss'), or null for silence. */
  function music(name) {
    wanted = name && TRACKS[name] ? name : null;
    sync();
  }

  // ---------------------------------------------------------------- switches

  /** Every [data-sound] button on the page is a switch for one setting. */
  function renderSwitches() {
    document.querySelectorAll('[data-sound]').forEach((button) => {
      const on = prefs[button.dataset.sound];
      button.setAttribute('aria-checked', String(on));
      const state = button.querySelector('.switch-state');
      if (state) state.textContent = on ? 'On' : 'Off';
    });
    const header = document.getElementById('sound-button');
    if (header) {
      const anyOn = prefs.effects || prefs.music;
      header.classList.toggle('is-muted', !anyOn);
      header.setAttribute('aria-label', anyOn ? 'Sound settings (sound is on)' : 'Sound settings (sound is off)');
    }
  }

  function set(setting, on) {
    prefs[setting] = on;
    save();
    renderSwitches();
    if (setting === 'music') sync();
    if (setting === 'effects' && on) play('select');
  }

  function bind() {
    document.querySelectorAll('[data-sound]').forEach((button) => {
      button.addEventListener('click', () => set(button.dataset.sound, !prefs[button.dataset.sound]));
    });

    // The header menu: opens on click, closes on Escape or a click elsewhere.
    const toggle = document.getElementById('sound-button');
    const menu = document.getElementById('sound-menu');
    if (toggle && menu) {
      const close = () => { menu.hidden = true; toggle.setAttribute('aria-expanded', 'false'); };
      toggle.addEventListener('click', (event) => {
        event.stopPropagation();
        const open = menu.hidden;
        menu.hidden = !open;
        toggle.setAttribute('aria-expanded', String(open));
        if (open) menu.querySelector('[data-sound]').focus();
      });
      menu.addEventListener('click', (event) => event.stopPropagation());
      document.addEventListener('click', close);
      document.addEventListener('keydown', (event) => {
        if (event.key === 'Escape' && !menu.hidden) { close(); toggle.focus(); }
      });
    }

    // Quiet while the tab is in the background; pick up again on return.
    document.addEventListener('visibilitychange', sync);
    renderSwitches();
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', bind);
  else bind();

  window.Sound = { play, music };
})();
