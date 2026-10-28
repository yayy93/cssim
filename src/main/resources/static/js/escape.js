// Escape game, played inside the website. Three maze floors and a boss floor, the same rules
// as the Unity version, drawn as flat shapes on a canvas in the site's own colours (the
// --scene-* tokens in theme.css), so it matches the landing page previews in light and dark.
//
// It only redraws when something changes: a step, a turn, an answer. There is no animation
// loop and no 3D library, so it stays light on older laptops and phones.
//
// Questions come from /api/scenarios and are graded by the server through
// /api/scenarios/{id}/answer, which never touches the player's official score.
(function () {
  'use strict';

  const RULES = {
    maxHp: 100,
    lives: 3,
    wrongCost: 20,
    points: 100,
    bossHp: 350,
    baseDamage: 20,
    damagePerFloor: 10,
  };

  // Floors 1-3 are mazes; floor 4 is the sentinel. Harder questions as you climb.
  const FLOORS = [
    { size: 5, barriers: 2, difficulty: 'BEGINNER' },
    { size: 6, barriers: 3, difficulty: 'INTERMEDIATE' },
    { size: 7, barriers: 4, difficulty: 'ADVANCED' },
  ];
  const BOSS_FLOOR = FLOORS.length + 1;

  // Grid directions: north, east, south, west. y grows southwards.
  const DIRS = [[0, -1], [1, 0], [0, 1], [-1, 0]];
  const MAX_DEPTH = 6;
  const NEAR = 0.32;

  const $ = (sel, root = document) => root.querySelector(sel);
  const sound = (name) => window.Sound && window.Sound.play(name);

  let view = null;            // the #view-escape section
  let canvas = null;
  let ctx = null;
  let mapCanvas = null;
  let mapCtx = null;
  let player = 'there';       // first name to greet
  let game = null;

  // ---------------------------------------------------------------- server

  async function request(path, body) {
    const response = await fetch(path, {
      method: body ? 'POST' : 'GET',
      credentials: 'same-origin',
      headers: body ? { 'Content-Type': 'application/json' } : {},
      body: body ? JSON.stringify(body) : undefined,
    });
    if (!response.ok) throw new Error(response.status === 401 ? 'signed-out' : `Request failed (${response.status})`);
    return response.json();
  }

  async function pool(difficulty) {
    if (!game.pools[difficulty]) {
      const questions = await request(`/api/scenarios?difficulty=${difficulty}`);
      game.pools[difficulty] = shuffle(questions);
      game.poolIndex[difficulty] = 0;
    }
    return game.pools[difficulty];
  }

  /** The next question from a floor's pool, cycling when it runs out. */
  async function nextQuestion(difficulty) {
    const questions = await pool(difficulty);
    if (!questions.length) return null;
    const index = game.poolIndex[difficulty] % questions.length;
    game.poolIndex[difficulty] += 1;
    return questions[index];
  }

  // ---------------------------------------------------------------- maze

  function seeded(seed) {
    return () => {
      seed = (seed + 0x6d2b79f5) | 0;
      let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  function shuffle(list) {
    const copy = list.slice();
    for (let i = copy.length - 1; i > 0; i--) {
      const j = Math.floor(Math.random() * (i + 1));
      [copy[i], copy[j]] = [copy[j], copy[i]];
    }
    return copy;
  }

  /** A perfect maze: exactly one route between any two cells, so barriers cannot be walked round. */
  function carve(size, seed) {
    const rand = seeded(seed);
    const walls = Array.from({ length: size * size }, () => [true, true, true, true]);
    const seen = new Array(size * size).fill(false);
    const stack = [[0, 0]];
    seen[0] = true;
    while (stack.length) {
      const [x, y] = stack[stack.length - 1];
      const choices = [];
      DIRS.forEach(([dx, dy], d) => {
        const nx = x + dx;
        const ny = y + dy;
        if (nx >= 0 && ny >= 0 && nx < size && ny < size && !seen[ny * size + nx]) choices.push(d);
      });
      if (!choices.length) { stack.pop(); continue; }
      const d = choices[Math.floor(rand() * choices.length)];
      const nx = x + DIRS[d][0];
      const ny = y + DIRS[d][1];
      walls[y * size + x][d] = false;
      walls[ny * size + nx][(d + 2) % 4] = false;
      seen[ny * size + nx] = true;
      stack.push([nx, ny]);
    }
    return { size, walls };
  }

  const inside = (maze, x, y) => x >= 0 && y >= 0 && x < maze.size && y < maze.size;
  const wallAt = (maze, x, y, d) => !inside(maze, x, y) || maze.walls[y * maze.size + x][d];

  /** One name for the edge between two cells, whichever side it is seen from. */
  function edgeKey(x, y, d) {
    if (d === 0) return `${x},${y - 1},2`;
    if (d === 3) return `${x - 1},${y},1`;
    return `${x},${y},${d}`;
  }

  /** The only route between two cells; each step after the first records the direction it took. */
  function route(maze, from, to) {
    const start = { x: from.x, y: from.y };
    const prev = new Map([[`${start.x},${start.y}`, null]]);
    const nodes = new Map([[`${start.x},${start.y}`, start]]);
    const queue = [start];
    while (queue.length) {
      const cell = queue.shift();
      if (cell.x === to.x && cell.y === to.y) break;
      DIRS.forEach(([dx, dy], d) => {
        if (wallAt(maze, cell.x, cell.y, d)) return;
        const next = { x: cell.x + dx, y: cell.y + dy, d };
        const key = `${next.x},${next.y}`;
        if (!prev.has(key)) { prev.set(key, cell); nodes.set(key, next); queue.push(next); }
      });
    }
    const path = [];
    for (let cell = nodes.get(`${to.x},${to.y}`); cell; cell = prev.get(`${cell.x},${cell.y}`)) path.unshift(cell);
    return path;
  }

  function distances(maze, from) {
    const dist = new Map([[`${from.x},${from.y}`, 0]]);
    const queue = [from];
    while (queue.length) {
      const cell = queue.shift();
      DIRS.forEach(([dx, dy], d) => {
        if (wallAt(maze, cell.x, cell.y, d)) return;
        const key = `${cell.x + dx},${cell.y + dy}`;
        if (!dist.has(key)) { dist.set(key, dist.get(`${cell.x},${cell.y}`) + 1); queue.push({ x: cell.x + dx, y: cell.y + dy }); }
      });
    }
    return dist;
  }

  /** Builds a floor: exit in the deepest cell, the key on a detour, barriers on the only routes. */
  function buildFloor(level) {
    const spec = FLOORS[level - 1];
    const maze = carve(spec.size, 9170 + level * 37);
    const start = { x: 0, y: 0 };
    const fromStart = distances(maze, start);

    let exit = start;
    fromStart.forEach((dist, key) => {
      const [x, y] = key.split(',').map(Number);
      if (dist > (fromStart.get(`${exit.x},${exit.y}`) || 0)) exit = { x, y };
    });

    const mainRoute = route(maze, start, exit);
    const onRoute = new Set(mainRoute.map((c) => `${c.x},${c.y}`));
    let key = null;
    let best = -1;
    fromStart.forEach((dist, cell) => {
      if (!onRoute.has(cell) && dist > best) { best = dist; const [x, y] = cell.split(',').map(Number); key = { x, y }; }
    });
    if (!key) key = mainRoute[Math.max(1, Math.floor(mainRoute.length / 2))];

    const barriers = new Set();
    const place = (path, count) => {
      const steps = path.length - 1;
      for (let i = 1; i <= count && steps >= 1; i++) {
        const index = Math.min(steps, Math.max(1, Math.round((i * steps) / (count + 1))));
        const from = path[index - 1];
        barriers.add(edgeKey(from.x, from.y, path[index].d));
      }
    };
    const firstLeg = Math.ceil(spec.barriers / 2);
    place(route(maze, start, key), firstLeg);
    place(route(maze, key, exit), spec.barriers - firstLeg);

    // Face an open side at the start, so the first view is a corridor rather than a wall.
    const facing = [0, 1, 2, 3].find((d) => !wallAt(maze, 0, 0, d));
    return { maze, start, exit, key, barriers, facing };
  }

  // ---------------------------------------------------------------- game flow

  function newGame() {
    game = {
      level: 1,
      levelsCleared: 0,
      score: 0,
      hp: RULES.maxHp,
      lives: RULES.lives,
      pools: {},
      poolIndex: {},
      busy: false,
      over: false,
      bossHp: RULES.bossHp,
      bossTurn: 0,
    };
    startFloor();
  }

  function startFloor() {
    game.hasKey = false;
    game.seen = new Set();
    if (game.level === BOSS_FLOOR) {
      game.floor = null;
      game.bossHp = RULES.bossHp;
      if (window.Sound) window.Sound.music('boss');
      say(`The sentinel guards the way out. Each right answer hits it for ${damage()}.`);
    } else {
      game.floor = buildFloor(game.level);
      game.pos = { ...game.floor.start };
      game.facing = game.floor.facing;
      if (window.Sound) window.Sound.music('maze');
      say('Find the access key, then reach the firewall.');
    }
    render();
  }

  function damage() {
    return RULES.baseDamage + game.levelsCleared * RULES.damagePerFloor;
  }

  function difficulty() {
    return game.level === BOSS_FLOOR ? 'ADVANCED' : FLOORS[game.level - 1].difficulty;
  }

  function turn(by) {
    if (!ready() || !game.floor) return;
    game.facing = (game.facing + by + 4) % 4;
    sound('turn');
    render();
  }

  async function step(backwards) {
    if (!ready() || !game.floor) return;
    const { maze, barriers } = game.floor;
    const d = backwards ? (game.facing + 2) % 4 : game.facing;
    const { x, y } = game.pos;

    if (wallAt(maze, x, y, d)) {
      sound('bump');
      say('A wall. Try turning.');
      return;
    }
    const edge = edgeKey(x, y, d);
    if (barriers.has(edge)) {
      say('A firewall barrier blocks the way. Answer a question to get through.');
      const cleared = await askQuestion('barrier');
      if (cleared) {
        barriers.delete(edge);
        sound('barrier');
        say('Barrier cleared. Keep going.');
        render();
      }
      return;
    }

    const next = { x: x + DIRS[d][0], y: y + DIRS[d][1] };
    const { exit, key } = game.floor;
    if (next.x === exit.x && next.y === exit.y && !game.hasKey) {
      sound('bump');
      say('The firewall holds. Find the access key first.');
      return;
    }
    game.pos = next;

    if (next.x === key.x && next.y === key.y && !game.hasKey) {
      game.hasKey = true;
      sound('key');
      say('You found the access key. Now head for the firewall.');
    } else if (next.x === exit.x && next.y === exit.y) {
      game.levelsCleared += 1;
      game.level += 1;
      sound('floor');
      flash(game.level === BOSS_FLOOR ? 'Final floor' : `Floor ${game.level}`);
      startFloor();
      return;
    } else {
      sound('step');
      say(game.hasKey ? 'Head for the firewall.' : 'Find the access key.');
    }
    render();
  }

  async function faceSentinel() {
    if (!ready() || game.level !== BOSS_FLOOR) return;
    const hit = await askQuestion('sentinel');
    if (hit) {
      game.bossHp = Math.max(0, game.bossHp - damage());
      game.bossTurn += 1;
      sound('hit');
      if (game.bossHp === 0) {
        finish(true);
        return;
      }
      say(`Hit. The sentinel is down to ${game.bossHp}.`);
    }
    render();
  }

  /** Asks one question. Resolves true when answered correctly. A wrong answer costs health. */
  function askQuestion(context) {
    return new Promise((resolve) => {
      game.busy = true;
      nextQuestion(difficulty()).then((question) => {
        if (!question) {
          game.busy = false;
          say('No questions are available right now.');
          resolve(false);
          return;
        }
        showQuestion(question, context, (correct) => {
          game.busy = false;
          resolve(correct);
          if (!correct) hurt();
          render();
          focusControls();
        });
      }).catch((error) => {
        game.busy = false;
        say(error.message === 'signed-out' ? 'You were signed out. Sign in again to keep playing.' : 'Could not load a question. Check your connection and try again.');
        resolve(false);
      });
    });
  }

  function hurt() {
    game.hp = Math.max(0, game.hp - RULES.wrongCost);
    if (game.hp > 0) return;

    game.lives -= 1;
    if (game.lives > 0) sound('life');
    if (game.lives <= 0) {
      finish(false);
      return;
    }
    game.hp = RULES.maxHp;
    if (game.level === BOSS_FLOOR) {
      game.bossHp = RULES.bossHp;
      flash('Life lost. The sentinel recovers.');
    } else {
      // Cleared barriers and the key are kept: losing a life never undoes a floor.
      game.pos = { ...game.floor.start };
      game.facing = game.floor.facing;
      flash('Life lost. Back to the entrance.');
    }
  }

  function ready() {
    return game && !game.busy && !game.over;
  }

  function finish(won) {
    game.over = true;
    sound(won ? 'win' : 'lose');
    if (window.Sound) window.Sound.music(null);
    render();
    const end = $('#escape-end', view);
    $('#escape-end-title', view).textContent = won ? `You escaped, ${player}!` : `Out of lives, ${player}.`;
    $('#escape-end-text', view).textContent = won
      ? 'You got past every barrier and beat the sentinel.'
      : 'Every wrong answer is something you now know. Try again and you will get further.';
    $('#escape-end-score', view).textContent = game.score.toLocaleString();
    end.hidden = false;
    $('#escape-again', view).focus();
  }

  // ---------------------------------------------------------------- question panel

  function showQuestion(question, context, done) {
    const panel = $('#escape-question', view);
    $('#eq-context', view).textContent = context === 'sentinel' ? 'Firewall sentinel' : 'Firewall barrier';
    $('#eq-title', view).textContent = question.title;
    $('#eq-text', view).textContent = question.scenarioText;

    const evidence = $('#eq-evidence', view);
    evidence.replaceChildren();
    evidence.hidden = !question.evidence.length;
    question.evidence.forEach((item) => {
      const row = document.createElement('div');
      row.className = 'evidence-row';
      const label = document.createElement('div');
      label.className = 'evidence-label';
      label.textContent = item.label;
      const value = document.createElement('div');
      value.className = 'evidence-value';
      value.textContent = item.value;
      row.append(label, value);
      evidence.appendChild(row);
    });

    const options = $('#eq-options', view);
    options.replaceChildren();
    options.classList.remove('is-locked');
    const result = $('#eq-result', view);
    result.hidden = true;

    question.options.forEach((option) => {
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'option';
      button.textContent = option.text;
      button.dataset.option = option.id;
      button.addEventListener('click', async () => {
        if (options.classList.contains('is-locked')) return;
        options.classList.add('is-locked');
        try {
          const check = await request(`/api/scenarios/${question.id}/answer`, { selectedOptionId: option.id });
          options.querySelectorAll('.option').forEach((b) => {
            if (b.dataset.option === check.correctOptionId) b.classList.add('is-correct');
            else if (b === button) b.classList.add('is-wrong');
          });
          if (check.correct) game.score += RULES.points;
          // The hit, barrier or life sound follows on Continue; this is just the verdict.
          sound(check.correct ? 'correct' : 'wrong');
          const correctText = (question.options.find((o) => o.id === check.correctOptionId) || {}).text;
          window.Feedback.render($('#eq-feedback', view), {
            correct: check.correct,
            name: player,
            points: check.correct ? RULES.points : 0,
            picked: option.text,
            best: correctText,
            explanation: check.explanation,
            cost: check.correct ? null : `${RULES.wrongCost} health`,
          });
          result.hidden = false;
          const next = $('#eq-continue', view);
          next.onclick = () => { panel.hidden = true; done(check.correct); };
          next.focus();
        } catch (error) {
          options.classList.remove('is-locked');
          say('Could not check that answer. Try again.');
        }
      });
      options.appendChild(button);
    });

    panel.hidden = false;
    panel.scrollTop = 0;
    sound('question');
    const first = options.querySelector('.option');
    if (first) first.focus();
  }

  // ---------------------------------------------------------------- messages and HUD

  function say(text) {
    const status = $('#escape-status', view);
    if (status) status.textContent = text;
  }

  function flash(text) {
    const banner = $('#escape-banner', view);
    banner.textContent = text;
    banner.hidden = false;
    clearTimeout(flash.timer);
    flash.timer = setTimeout(() => { banner.hidden = true; }, 1800);
  }

  function renderHud() {
    const boss = game.level === BOSS_FLOOR;
    $('#eh-level', view).textContent = boss ? 'FINAL FLOOR / BOSS' : `LEVEL ${game.level} / ${FLOORS.length}`;
    $('#eh-key', view).textContent = boss ? '' : game.hasKey ? 'KEY: acquired' : 'KEY: not found';
    $('#eh-score', view).textContent = game.score.toLocaleString();
    $('#eh-hp', view).textContent = `${game.hp} / ${RULES.maxHp}`;
    $('#eh-hp-fill', view).style.width = `${(game.hp / RULES.maxHp) * 100}%`;
    $('#eh-lives', view).querySelectorAll('i').forEach((pip, i) => pip.classList.toggle('is-lost', i >= game.lives));

    $('#escape-boss', view).hidden = !boss;
    $('#escape-move', view).hidden = boss;
    $('#escape-fight', view).hidden = !boss;
    $('#escape-map-wrap', view).hidden = boss;
    if (boss) {
      $('#eb-hp', view).textContent = `${game.bossHp} / ${RULES.bossHp}`;
      $('#eb-fill', view).style.width = `${(game.bossHp / RULES.bossHp) * 100}%`;
    }
  }

  // ---------------------------------------------------------------- drawing

  function hex(value) {
    const h = value.trim().replace('#', '');
    return [parseInt(h.slice(0, 2), 16), parseInt(h.slice(2, 4), 16), parseInt(h.slice(4, 6), 16)];
  }

  function palette() {
    const css = getComputedStyle(document.documentElement);
    const get = (name) => hex(css.getPropertyValue(name));
    return {
      sky: get('--scene-sky'), wall: get('--scene-wall'), floor: get('--scene-floor'),
      ceiling: get('--scene-ceiling'), edge: get('--scene-edge'), core: get('--scene-core'),
      barrier: get('--flag'), key: get('--gold'), accent: get('--accent'),
    };
  }

  const mix = (a, b, t) => a.map((v, i) => Math.round(v + (b[i] - v) * t));
  const rgb = (c, alpha = 1) => `rgba(${c[0]},${c[1]},${c[2]},${alpha})`;
  // The same exponential-squared fog the previews use, measured in cells.
  const fogAt = (z) => 1 - Math.exp(-Math.pow(0.16 * z, 2));

  function render() {
    if (!game || !canvas) return;
    renderHud();
    if (game.level === BOSS_FLOOR) drawArena();
    else { drawCorridor(); drawMap(); }
  }

  function sizeCanvas() {
    if (!canvas) return;
    // Capped at 1.5x: a full Retina canvas is four times the pixels for no visible gain here.
    const ratio = Math.min(window.devicePixelRatio || 1, 1.5);
    const width = Math.max(1, Math.round(canvas.clientWidth * ratio));
    const height = Math.max(1, Math.round(canvas.clientHeight * ratio));
    if (canvas.width !== width || canvas.height !== height) {
      canvas.width = width;
      canvas.height = height;
    }
    if (mapCanvas) {
      const size = Math.round(mapCanvas.clientWidth * ratio);
      mapCanvas.width = size;
      mapCanvas.height = size;
    }
  }

  function drawCorridor() {
    sizeCanvas();
    const W = canvas.width;
    const H = canvas.height;
    const c = palette();
    const F = W * 0.55;
    const cx = W / 2;
    const cy = H / 2;
    const proj = (x, y, z) => [cx + (x / z) * F, cy - ((y - 0.5) / z) * F];

    ctx.fillStyle = rgb(c.sky);
    ctx.fillRect(0, 0, W, H);

    const { maze, barriers, key, exit } = game.floor;
    const fwd = game.facing;
    const left = (fwd + 3) % 4;
    const right = (fwd + 1) % 4;
    const at = (d, side = 0) => {
      const [fx, fy] = DIRS[fwd];
      const [rx, ry] = DIRS[right];
      return { x: game.pos.x + fx * d + rx * side, y: game.pos.y + fy * d + ry * side };
    };

    // How far the corridor runs before a wall closes it.
    let last = 0;
    while (last < MAX_DEPTH && !wallAt(maze, at(last).x, at(last).y, fwd)) last++;

    const quad = (pts, fill, stroke, width = 1) => {
      ctx.beginPath();
      pts.forEach(([x, y], i) => (i ? ctx.lineTo(x, y) : ctx.moveTo(x, y)));
      ctx.closePath();
      if (fill) { ctx.fillStyle = fill; ctx.fill(); }
      if (stroke) { ctx.strokeStyle = stroke; ctx.lineWidth = width; ctx.stroke(); }
    };
    const shade = (base, z, extra = 0) => rgb(mix(mix(base, c.edge, extra), c.sky, fogAt(z)));
    const line = (z) => rgb(mix(c.edge, c.sky, fogAt(z)));
    const stroke = Math.max(1, W / 700);

    // Furthest first, so nearer walls paint over what they hide.
    for (let d = last; d >= 0; d--) {
      const cell = at(d);
      if (!inside(maze, cell.x, cell.y)) continue;
      game.seen.add(`${cell.x},${cell.y}`);
      const zn = Math.max(d - 0.5, NEAR);
      const zf = d + 0.5;
      const zm = (zn + zf) / 2;

      // Floor tile and ceiling.
      quad([proj(-0.5, 0, zn), proj(0.5, 0, zn), proj(0.5, 0, zf), proj(-0.5, 0, zf)], shade(c.floor, zm), line(zm), stroke);
      quad([proj(-0.5, 1, zn), proj(0.5, 1, zn), proj(0.5, 1, zf), proj(-0.5, 1, zf)], shade(c.ceiling, zm));

      // Both sides: a wall, or an opening into the next corridor.
      [[left, -1], [right, 1]].forEach(([dir, s]) => {
        const inner = 0.5 * s;
        const outer = 1.5 * s;
        if (wallAt(maze, cell.x, cell.y, dir)) {
          quad([proj(inner, 0, zn), proj(inner, 0, zf), proj(inner, 1, zf), proj(inner, 1, zn)],
            shade(c.wall, zm, 0.12), line(zm), stroke);
          return;
        }
        const side = at(d, s);
        game.seen.add(`${side.x},${side.y}`);
        quad([proj(inner, 0, zn), proj(outer, 0, zn), proj(outer, 0, zf), proj(inner, 0, zf)], shade(c.floor, zm), line(zm), stroke);
        quad([proj(inner, 1, zn), proj(outer, 1, zn), proj(outer, 1, zf), proj(inner, 1, zf)], shade(c.ceiling, zm));
        if (wallAt(maze, side.x, side.y, fwd)) {
          quad([proj(inner, 0, zf), proj(outer, 0, zf), proj(outer, 1, zf), proj(inner, 1, zf)], shade(c.wall, zf), line(zf), stroke);
        }
        if (barriers.has(edgeKey(cell.x, cell.y, dir))) {
          drawBarrier([proj(inner, 0.05, zn), proj(inner, 0.05, zf), proj(inner, 0.95, zf), proj(inner, 0.95, zn)], zm, c, stroke);
        }
      });

      // Things in the cell: the key and the firewall.
      if (d > 0 && cell.x === key.x && cell.y === key.y && !game.hasKey) drawKey(proj, d, c);
      if (d > 0 && cell.x === exit.x && cell.y === exit.y) {
        const z = Math.max(d - 0.3, NEAR);
        quad([proj(-0.42, 0.04, z), proj(0.42, 0.04, z), proj(0.42, 0.94, z), proj(-0.42, 0.94, z)],
          rgb(mix(c.accent, c.sky, fogAt(z)), 0.35), rgb(mix(c.accent, c.sky, fogAt(z))), stroke * 2);
      }

      // What closes the corridor ahead: a wall, or a barrier in the opening.
      if (d === last && wallAt(maze, cell.x, cell.y, fwd)) {
        quad([proj(-0.5, 0, zf), proj(0.5, 0, zf), proj(0.5, 1, zf), proj(-0.5, 1, zf)], shade(c.wall, zf), line(zf), stroke);
      }
      if (!wallAt(maze, cell.x, cell.y, fwd) && barriers.has(edgeKey(cell.x, cell.y, fwd))) {
        // Right up against a barrier it would fill the screen, so it is drawn a little further
        // back: a glowing slab in the doorway, as in the previews, with the corridor still in view.
        const zb = d === 0 ? 0.9 : zf;
        drawBarrier([proj(-0.47, 0.03, zb), proj(0.47, 0.03, zb), proj(0.47, 0.95, zb), proj(-0.47, 0.95, zb)], zb, c, stroke);
      }
    }
  }

  function drawBarrier(pts, z, c, stroke) {
    const colour = mix(c.barrier, c.sky, fogAt(z) * 0.6);
    // A soft glow behind the slab, like the light it throws in the previews.
    const [x0, y0] = pts[0];
    const [x2, y2] = pts[2];
    const gx = (x0 + x2) / 2;
    const gy = (y0 + y2) / 2;
    const radius = Math.max(Math.abs(x2 - x0), Math.abs(y2 - y0));
    const glow = ctx.createRadialGradient(gx, gy, 0, gx, gy, radius);
    glow.addColorStop(0, rgb(colour, 0.28));
    glow.addColorStop(1, rgb(colour, 0));
    ctx.fillStyle = glow;
    ctx.fillRect(gx - radius, gy - radius, radius * 2, radius * 2);

    ctx.beginPath();
    pts.forEach(([x, y], i) => (i ? ctx.lineTo(x, y) : ctx.moveTo(x, y)));
    ctx.closePath();
    ctx.fillStyle = rgb(colour, 0.42);
    ctx.fill();
    ctx.strokeStyle = rgb(colour);
    ctx.lineWidth = stroke * 2;
    ctx.stroke();
  }

  function drawKey(proj, d, c) {
    const [x, y] = proj(0, 0.45, d);
    const [, top] = proj(0, 0.45 + 0.09, d);
    const r = Math.max(3, y - top);
    const colour = mix(c.key, c.sky, fogAt(d) * 0.5);
    const glow = ctx.createRadialGradient(x, y, 0, x, y, r * 5);
    glow.addColorStop(0, rgb(colour, 0.35));
    glow.addColorStop(1, rgb(colour, 0));
    ctx.fillStyle = glow;
    ctx.fillRect(x - r * 5, y - r * 5, r * 10, r * 10);
    ctx.beginPath();
    ctx.moveTo(x, y - r); ctx.lineTo(x + r, y); ctx.lineTo(x, y + r); ctx.lineTo(x - r, y);
    ctx.closePath();
    ctx.fillStyle = rgb(colour);
    ctx.fill();
  }

  /** The final floor: a wide room with the sentinel, a see-through cube round a glowing core. */
  function drawArena() {
    sizeCanvas();
    const W = canvas.width;
    const H = canvas.height;
    const c = palette();
    const F = W * 0.55;
    const cx = W / 2;
    const cy = H / 2;
    const proj = (x, y, z) => [cx + (x / z) * F, cy - ((y - 0.5) / z) * F];
    const quad = (pts, fill, stroke) => {
      ctx.beginPath();
      pts.forEach(([x, y], i) => (i ? ctx.lineTo(x, y) : ctx.moveTo(x, y)));
      ctx.closePath();
      if (fill) { ctx.fillStyle = fill; ctx.fill(); }
      if (stroke) { ctx.strokeStyle = stroke; ctx.lineWidth = Math.max(1, W / 700); ctx.stroke(); }
    };
    const shade = (base, z, extra = 0) => rgb(mix(mix(base, c.edge, extra), c.sky, fogAt(z) * 0.5));
    const edge = rgb(c.edge);

    ctx.fillStyle = rgb(c.sky);
    ctx.fillRect(0, 0, W, H);
    const back = 6;
    const near = 0.6;
    quad([proj(-2.4, 0, near), proj(2.4, 0, near), proj(2.4, 0, back), proj(-2.4, 0, back)], shade(c.floor, 3), edge);
    quad([proj(-2.4, 1.6, near), proj(2.4, 1.6, near), proj(2.4, 1.6, back), proj(-2.4, 1.6, back)], shade(c.ceiling, 3));
    quad([proj(-2.4, 0, near), proj(-2.4, 0, back), proj(-2.4, 1.6, back), proj(-2.4, 1.6, near)], shade(c.wall, 3, 0.12), edge);
    quad([proj(2.4, 0, near), proj(2.4, 0, back), proj(2.4, 1.6, back), proj(2.4, 1.6, near)], shade(c.wall, 3, 0.12), edge);
    quad([proj(-2.4, 0, back), proj(2.4, 0, back), proj(2.4, 1.6, back), proj(-2.4, 1.6, back)], shade(c.wall, back), edge);
    // Two light strips running towards the sentinel.
    [-1, 1].forEach((s) => quad([proj(s * 1.0, 1.58, 1.2), proj(s * 1.08, 1.58, 1.2), proj(s * 1.08, 1.58, back), proj(s * 1.0, 1.58, back)], rgb(c.accent)));

    // The sentinel: a cube outline turned a little more with every hit.
    const [sx, sy] = proj(0, 0.62, 3.6);
    const [, top] = proj(0, 0.62 + 0.42, 3.6);
    const size = sy - top;
    const glow = ctx.createRadialGradient(sx, sy, 0, sx, sy, size * 3);
    glow.addColorStop(0, rgb(c.barrier, 0.35));
    glow.addColorStop(1, rgb(c.barrier, 0));
    ctx.fillStyle = glow;
    ctx.fillRect(sx - size * 3, sy - size * 3, size * 6, size * 6);

    const angle = 0.6 + game.bossTurn * 0.35;
    const tilt = 0.5;
    const point = (x, y, z) => {
      const rx = x * Math.cos(angle) - z * Math.sin(angle);
      const rz = x * Math.sin(angle) + z * Math.cos(angle);
      const ry = y * Math.cos(tilt) - rz * Math.sin(tilt);
      return [sx + rx * size, sy - ry * size];
    };
    const corners = [];
    for (let i = 0; i < 8; i++) corners.push(point(i & 1 ? 1 : -1, i & 2 ? 1 : -1, i & 4 ? 1 : -1));
    const faces = [[0, 1, 3, 2], [4, 5, 7, 6], [0, 1, 5, 4], [2, 3, 7, 6], [0, 2, 6, 4], [1, 3, 7, 5]];
    faces.forEach((f) => quad(f.map((i) => corners[i]), rgb(c.barrier, 0.16), rgb(c.barrier)));
    ctx.beginPath();
    ctx.arc(sx, sy, size * 0.42, 0, Math.PI * 2);
    ctx.fillStyle = rgb(c.core);
    ctx.fill();
  }

  /** A small map of the cells you have seen, so nobody gets lost. */
  function drawMap() {
    if (!mapCtx) return;
    const { maze, barriers, key, exit } = game.floor;
    const c = palette();
    const S = mapCanvas.width;
    const cell = S / maze.size;
    mapCtx.fillStyle = rgb(c.sky);
    mapCtx.fillRect(0, 0, S, S);
    mapCtx.lineWidth = Math.max(1, cell / 10);
    mapCtx.lineCap = 'round';

    for (let y = 0; y < maze.size; y++) {
      for (let x = 0; x < maze.size; x++) {
        if (!game.seen.has(`${x},${y}`)) continue;
        const px = x * cell;
        const py = y * cell;
        // Explored squares in the wall colour: clearly set apart from the unexplored background.
        mapCtx.fillStyle = rgb(c.wall);
        mapCtx.fillRect(px, py, cell, cell);
        mapCtx.strokeStyle = rgb(mix(c.edge, [0, 0, 0], 0.25));
        const lines = [[px, py, px + cell, py], [px + cell, py, px + cell, py + cell], [px, py + cell, px + cell, py + cell], [px, py, px, py + cell]];
        lines.forEach(([x1, y1, x2, y2], d) => {
          if (!wallAt(maze, x, y, d)) return;
          mapCtx.beginPath(); mapCtx.moveTo(x1, y1); mapCtx.lineTo(x2, y2); mapCtx.stroke();
        });
        [1, 2].forEach((d) => {
          if (!barriers.has(`${x},${y},${d}`)) return;
          const [x1, y1, x2, y2] = lines[d];
          mapCtx.strokeStyle = rgb(c.barrier);
          mapCtx.beginPath(); mapCtx.moveTo(x1, y1); mapCtx.lineTo(x2, y2); mapCtx.stroke();
        });
        if (x === key.x && y === key.y && !game.hasKey) dot(px, py, cell, c.key);
        if (x === exit.x && y === exit.y) dot(px, py, cell, c.accent);
      }
    }

    // You are here: a triangle pointing the way you face.
    const px = (game.pos.x + 0.5) * cell;
    const py = (game.pos.y + 0.5) * cell;
    const a = (game.facing * Math.PI) / 2;
    const r = cell * 0.32;
    mapCtx.fillStyle = rgb(c.accent);
    mapCtx.beginPath();
    mapCtx.moveTo(px + Math.sin(a) * r, py - Math.cos(a) * r);
    mapCtx.lineTo(px + Math.sin(a + 2.4) * r, py - Math.cos(a + 2.4) * r);
    mapCtx.lineTo(px + Math.sin(a - 2.4) * r, py - Math.cos(a - 2.4) * r);
    mapCtx.closePath();
    mapCtx.fill();

    function dot(x, y, size, colour) {
      mapCtx.fillStyle = rgb(colour);
      mapCtx.beginPath();
      mapCtx.arc(x + size / 2, y + size / 2, size * 0.22, 0, Math.PI * 2);
      mapCtx.fill();
    }
  }

  // ---------------------------------------------------------------- controls

  function focusControls() {
    const target = game && game.level === BOSS_FLOOR ? $('#escape-fight button', view) : $('[data-move="forward"]', view);
    if (target) target.focus({ preventScroll: true });
  }

  function onKey(event) {
    if (!view || view.hidden || !game || event.altKey || event.ctrlKey || event.metaKey) return;
    if (!$('#escape-question', view).hidden || !$('#escape-end', view).hidden) return;
    const tag = (event.target.tagName || '').toLowerCase();
    if (tag === 'input' || tag === 'textarea' || tag === 'select') return;
    const k = event.key.toLowerCase();
    let handled = true;
    if (game.level === BOSS_FLOOR) {
      if (k === 'enter' || k === ' ') faceSentinel(); else handled = false;
    } else if (k === 'arrowup' || k === 'w') step(false);
    else if (k === 'arrowdown' || k === 's') step(true);
    else if (k === 'arrowleft' || k === 'a') turn(-1);
    else if (k === 'arrowright' || k === 'd') turn(1);
    else handled = false;
    if (handled) event.preventDefault();
  }

  function bind() {
    view = $('#view-escape');
    if (!view || view.dataset.bound) return;
    view.dataset.bound = 'true';
    canvas = $('#escape-canvas', view);
    ctx = canvas.getContext('2d');
    mapCanvas = $('#escape-map', view);
    mapCtx = mapCanvas.getContext('2d');

    view.querySelectorAll('[data-move]').forEach((button) => {
      button.addEventListener('click', () => {
        const move = button.dataset.move;
        if (move === 'forward') step(false);
        else if (move === 'back') step(true);
        else if (move === 'left') turn(-1);
        else if (move === 'right') turn(1);
      });
    });
    $('#escape-fight button', view).addEventListener('click', faceSentinel);
    $('#escape-again', view).addEventListener('click', () => {
      $('#escape-end', view).hidden = true;
      newGame();
      focusControls();
    });
    document.addEventListener('keydown', onKey);
    new ResizeObserver(() => render()).observe(canvas);
    // Recolour when the visitor switches light or dark mode, a frame later so the new colours
    // have been applied before they are read.
    const recolour = () => requestAnimationFrame(() => render());
    new MutationObserver(recolour).observe(document.documentElement, { attributes: true, attributeFilter: ['data-theme'] });
    window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', recolour);
  }

  /** Opens the game. Keeps a run in progress if the player comes back to it. */
  function open(user) {
    bind();
    player = user && user.username ? user.username : 'there';
    if (!game || game.over) {
      $('#escape-end', view).hidden = true;
      $('#escape-question', view).hidden = true;
      newGame();
    } else {
      if (window.Sound) window.Sound.music(game.level === BOSS_FLOOR ? 'boss' : 'maze');
      render();
    }
    focusControls();
  }

  window.EscapeGame = { open };
})();
