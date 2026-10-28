/* Cybersecurity Training Simulator - browser client.
   Plain ES modules-free JavaScript so it runs from the Spring Boot static folder
   with no build step. */

(() => {
  'use strict';

  const state = {
    user: null,
    labs: [],
    attempt: null,
    scenarios: [],
    index: 0,
    answered: false,
    adminLabId: null,
    simAvailable: false,
  };

  // ---------------------------------------------------------------- helpers

  const $ = (sel) => document.querySelector(sel);
  const $$ = (sel) => Array.from(document.querySelectorAll(sel));

  /** Creates an element, optionally with class, text, and attributes. */
  function el(tag, options = {}, children = []) {
    const node = document.createElement(tag);
    if (options.className) node.className = options.className;
    if (options.text != null) node.textContent = options.text;
    Object.entries(options.attrs || {}).forEach(([k, v]) => {
      if (v != null && v !== false) node.setAttribute(k, v === true ? '' : v);
    });
    children.forEach((child) => child && node.appendChild(child));
    return node;
  }

  /** Line icons (24px grid, drawn with the current text colour). Static strings only. */
  const ICONS = {
    mail: '<rect x="3" y="5" width="18" height="14" rx="2.5"/><path d="m3.5 7 8.5 6 8.5-6"/>',
    link: '<path d="M10 14a4 4 0 0 0 5.66 0l3-3a4 4 0 0 0-5.66-5.66l-1 1"/><path d="M14 10a4 4 0 0 0-5.66 0l-3 3a4 4 0 0 0 5.66 5.66l1-1"/>',
    key: '<circle cx="8" cy="15" r="4"/><path d="m10.8 12.2 9.2-9.2M16 7l3 3M14 9l2 2"/>',
    shield: '<path d="M12 3 19 6v5c0 5-3 8.5-7 10-4-1.5-7-5-7-10V6z"/><path d="m9 12 2 2 4-4"/>',
    users: '<circle cx="9" cy="8" r="3.5"/><path d="M3 20c0-3.3 2.7-6 6-6s6 2.7 6 6"/><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8M18 14.3c1.8.8 3 2.9 3 5.7"/>',
    terminal: '<rect x="3" y="4" width="18" height="16" rx="2.5"/><path d="m7 9 3 3-3 3M12.5 15H17"/>',
    play: '<path d="M8 5.5v13l10.5-6.5z"/>',
    grid: '<rect x="4" y="4" width="7" height="7" rx="1.5"/><rect x="13" y="4" width="7" height="7" rx="1.5"/><rect x="4" y="13" width="7" height="7" rx="1.5"/><rect x="13" y="13" width="7" height="7" rx="1.5"/>',
    game: '<rect x="2.5" y="7" width="19" height="11" rx="5.5"/><path d="M7.5 10.5v4M5.5 12.5h4M15.5 11.5h.01M18 13.5h.01"/>',
    arrow: '<path d="M5 12h14M13 6l6 6-6 6"/>',
  };
  const TOPIC_ICONS = {
    Phishing: 'mail', URLs: 'link', Passwords: 'key', MFA: 'shield', 'Social engineering': 'users', 'Log analysis': 'terminal',
  };
  /** What each kind of evidence is shown as: the title bar of its window. */
  const EVIDENCE_WINDOWS = {
    PHISHING_EMAIL: 'Inbox', URL_INSPECTION: 'Browser', LOG_ANALYSIS: 'Terminal', POLICY_DECISION: 'Details',
  };
  const LEVELS = { BEGINNER: 1, INTERMEDIATE: 2, ADVANCED: 3 };

  function icon(name, size = 22) {
    const span = el('span', { className: 'icon', attrs: { 'aria-hidden': 'true' } });
    span.innerHTML = `<svg viewBox="0 0 24 24" width="${size}" height="${size}" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${ICONS[name] || ICONS.shield}</svg>`;
    return span;
  }

  const titleCase = (word) => (word ? word.charAt(0) + word.slice(1).toLowerCase() : '');

  /** How many colours the lesson palette in theme.css has (.lesson-1 to .lesson-6). */
  const LESSON_COLOURS = 6;

  /** Each lab gets a lesson colour by its place in the list, so the order is stable. */
  function lessonClass(labId) {
    const index = state.labs.findIndex((lab) => lab.id === labId);
    return `lesson-${(Math.max(index, 0) % LESSON_COLOURS) + 1}`;
  }

  /** Colours the lab runner and the results page in the current lesson's colour. */
  function paintLesson(labId) {
    ['#view-lab', '#view-result'].forEach((selector) => {
      const view = $(selector);
      [...view.classList].filter((name) => name.startsWith('lesson-')).forEach((name) => view.classList.remove(name));
      view.classList.add(lessonClass(labId));
    });
  }

  /** A few plain things to look out for, by lab topic, shown before the first question. */
  const TOPIC_TIPS = {
    Phishing: [
      'Check the sender\'s real address, not just the name that shows.',
      'Be wary of a deadline or a threat. Pressure is the trick.',
      'Look at where a link really goes before you click it.',
    ],
    URLs: [
      'Read a web address from right to left. The real site is just before the first single slash.',
      'Watch for look-alike spellings, like the digit 1 in place of the letter l.',
      'A padlock means the connection is private, not that the site is honest.',
    ],
    Passwords: [
      'Length beats complexity. A long passphrase is stronger than a short jumble.',
      'Never reuse a password. One leak opens every account that shares it.',
      'A password manager remembers them so you don\'t have to.',
    ],
    MFA: [
      'Never read out or forward a sign-in code, even to someone who says they are IT.',
      'Only approve a sign-in prompt if you just tried to sign in yourself.',
      'An app or a security key is safer than a text message code.',
    ],
    'Social engineering': [
      'Someone with a real reason can wait while you check who they are.',
      'Call back on a number you already know, not one they give you.',
      'Found USB drives and people following you through doors are deliberate tricks.',
    ],
    'Log analysis': [
      'Look for patterns, like many failed sign-ins and then one that works.',
      'Notice times and places that don\'t add up, like two countries an hour apart.',
      'Regular check-ins at odd hours can be malware calling home.',
    ],
  };
  const DEFAULT_TIPS = [
    'Slow down. Most attacks work by making you rush.',
    'Ask what the message wants you to do, and why.',
    'When in doubt, check through a route you already trust.',
  ];

  /** The signed-in learner's name, for feedback that talks to them. */
  function learnerName() {
    return state.user && state.user.username ? state.user.username : 'there';
  }

  class ApiError extends Error {
    constructor(status, body) {
      super((body && body.message) || `Request failed (${status})`);
      this.status = status;
      this.fieldErrors = (body && body.fieldErrors) || {};
    }
  }

  async function api(path, { method = 'GET', body } = {}) {
    const response = await fetch(path, {
      method,
      credentials: 'same-origin',
      headers: body ? { 'Content-Type': 'application/json' } : {},
      body: body ? JSON.stringify(body) : undefined,
    });

    if (response.status === 204) return null;

    let payload = null;
    const text = await response.text();
    if (text) {
      try {
        payload = JSON.parse(text);
      } catch (_) {
        payload = { message: text };
      }
    }

    if (!response.ok) throw new ApiError(response.status, payload);
    return payload;
  }

  let toastTimer = null;
  function toast(message) {
    const node = $('#toast');
    node.textContent = message;
    node.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { node.hidden = true; }, 3200);
  }

  function formatDate(iso) {
    if (!iso) return '-';
    return new Date(iso).toLocaleString(undefined, {
      dateStyle: 'medium', timeStyle: 'short',
    });
  }

  /** Sends the user back to sign-in when the session has expired. */
  function handleError(error) {
    if (error instanceof ApiError && error.status === 401) {
      state.user = null;
      showView('auth');
      toast('Your session expired. Please sign in again.');
      return;
    }
    toast(error.message || 'Something went wrong.');
  }

  // ---------------------------------------------------------------- views

  function showView(name) {
    // Music belongs to the escape game; anywhere else is quiet.
    if (name !== 'escape' && window.Sound) window.Sound.music(null);
    $$('.view').forEach((view) => { view.hidden = view.id !== `view-${name}`; });
    $$('.nav-link').forEach((link) => link.classList.toggle('is-active', link.dataset.view === name));

    const signedIn = Boolean(state.user);
    $('#nav').hidden = !signedIn;
    $('#user-chip').hidden = !signedIn;
    $('#nav-admin').hidden = !signedIn || state.user.role !== 'ADMIN';
    window.scrollTo(0, 0);
  }

  function setSession(user) {
    state.user = user;
    if (user) {
      $('#user-name').textContent = user.username;
      $('#user-role').textContent = user.role;
    }
  }

  // ---------------------------------------------------------------- auth

  function bindAuth() {
    $$('.tab').forEach((tab) => tab.addEventListener('click', () => {
      $$('.tab').forEach((t) => t.classList.toggle('is-active', t === tab));
      $('#login-form').hidden = tab.dataset.tab !== 'login';
      $('#register-form').hidden = tab.dataset.tab !== 'register';
    }));

    // The landing page's "Sign up" button links to /index.html#register.
    if (window.location.hash === '#register') {
      $('.tab[data-tab="register"]').click();
    }

    $('#login-form').addEventListener('submit', async (event) => {
      event.preventDefault();
      const data = Object.fromEntries(new FormData(event.target));
      const errorNode = $('#login-error');
      errorNode.hidden = true;
      try {
        const user = await api('/api/auth/login', { method: 'POST', body: data });
        setSession(user);
        event.target.reset();
        await openHome();
      } catch (error) {
        errorNode.textContent = error.message;
        errorNode.hidden = false;
      }
    });

    $('#register-form').addEventListener('submit', async (event) => {
      event.preventDefault();
      const data = Object.fromEntries(new FormData(event.target));
      const errorNode = $('#register-error');
      errorNode.hidden = true;
      try {
        await api('/api/auth/register', { method: 'POST', body: data });
        const user = await api('/api/auth/login', {
          method: 'POST',
          body: { username: data.username, password: data.password },
        });
        setSession(user);
        event.target.reset();
        toast('Account created. Welcome.');
        await openLabs();
      } catch (error) {
        const fields = Object.values(error.fieldErrors || {});
        errorNode.textContent = fields.length ? `${error.message} ${fields.join(' ')}` : error.message;
        errorNode.hidden = false;
      }
    });

    $('#logout-btn').addEventListener('click', async () => {
      try {
        await api('/api/auth/logout', { method: 'POST' });
      } catch (_) {
        // Signing out locally matters more than the response.
      }
      setSession(null);
      showView('auth');
    });
  }

  // ---------------------------------------------------------------- labs

  async function openLabs() {
    try {
      const [labs, progress] = await Promise.all([
        api('/api/labs'),
        api('/api/users/me/progress').catch(() => null),
      ]);
      state.labs = labs;
      state.best = new Map(((progress && progress.labProgress) || []).map((p) => [p.labId, p]));
      await detectSimulation();
      renderLabs();
      showView('labs');
    } catch (error) {
      handleError(error);
    }
  }

  /** The Unity build is optional, so only offer it when it has actually been built. */
  async function detectSimulation() {
    try {
      const response = await fetch('/sim/index.html', { method: 'HEAD', credentials: 'same-origin' });
      state.simAvailable = response.ok;
    } catch (_) {
      state.simAvailable = false;
    }
  }

  function renderLabs() {
    renderSimLauncher();

    const grid = $('#lab-grid');
    grid.replaceChildren();

    if (!state.labs.length) {
      grid.appendChild(el('p', { className: 'empty', text: 'No labs have been published yet.' }));
      return;
    }

    state.labs.forEach((lab, index) => {
      const start = el('button', { className: 'btn btn-primary', text: 'Start lab' });
      start.addEventListener('click', () => startLab(lab.id));

      const actions = el('div', { className: 'row-actions card-actions' }, [start]);

      const level = LEVELS[lab.difficulty] || 1;
      const best = state.best && state.best.get(lab.id);
      const bestBlock = best && best.attempts > 0
        ? el('div', { className: 'lab-best' }, [
          el('div', { className: 'lab-best-row' }, [el('span', { text: 'Your best' }), el('strong', { text: `${best.bestPercentage}%` })]),
          el('div', { className: 'lab-best-track' }, [el('span', { attrs: { style: `width: ${best.bestPercentage}%` } })]),
        ])
        : null;
      if (bestBlock) start.textContent = 'Try again';

      grid.appendChild(el('article', { className: `lab-card ${lessonClass(lab.id)}` }, [
        el('div', { className: 'lab-card-top' }, [
          el('span', { className: 'topic-icon' }, [icon(TOPIC_ICONS[lab.topic], 22)]),
          el('span', { className: 'meter', attrs: { 'data-level': level, title: titleCase(lab.difficulty) } }, [
            el('span', { className: 'meter-bars', attrs: { 'aria-hidden': 'true' } }, [el('i'), el('i'), el('i')]),
            el('span', { text: titleCase(lab.difficulty) }),
          ]),
        ]),
        el('div', { className: 'lab-card-body' }, [
          el('p', { className: 'lab-meta', text: `${String(index + 1).padStart(2, '0')}  /  ${lab.category}` }),
          el('h3', { text: lab.title }),
          el('p', { text: lab.description }),
          el('p', {
            className: 'hint',
            text: `${lab.scenarioCount} question${lab.scenarioCount === 1 ? '' : 's'}, ${lab.totalPoints} points`,
          }),
          bestBlock,
          actions,
        ]),
      ]));
    });
  }

  /** The Unity escape run draws on every lab, so it is launched once rather than per card. */
  function renderSimLauncher() {
    const host = $('#sim-launcher');
    host.replaceChildren();
    host.hidden = !state.simAvailable;
    if (!state.simAvailable) return;

    const play = el('button', { className: 'btn btn-primary', text: 'Play the escape run' });
    play.addEventListener('click', () => { window.location.href = '/sim/index.html'; });

    const console_ = el('button', { className: 'btn btn-small', text: 'SOC console' });
    console_.title = 'The seated operations console, which walks one lab at a time';
    console_.addEventListener('click', () => { window.location.href = '/sim/index.html?mode=console'; });

    host.appendChild(el('div', { className: 'sim-card' }, [
      el('div', {}, [
        el('h3', { text: 'Firewall Escape' }),
        el('p', {
          className: 'hint',
          text: 'Three maze floors and a boss. Find the key, breach the firewall, and answer '
            + 'a security question at every barrier. 3 lives, 100 points per correct answer.',
        }),
      ]),
      el('div', { className: 'row-actions' }, [play, console_]),
    ]));
  }

  // ---------------------------------------------------------------- lab runner

  async function startLab(labId) {
    try {
      const [attempt, scenarios] = await Promise.all([
        api('/api/attempts', { method: 'POST', body: { labId } }),
        api(`/api/labs/${labId}/scenarios`),
      ]);

      state.attempt = attempt;
      state.scenarios = scenarios;
      paintLesson(labId);
      const lab = state.labs.find((l) => l.id === labId);
      $('#lab-eyebrow').textContent = lab ? `${lab.topic}  ·  ${titleCase(lab.difficulty)}` : 'Lesson';
      // Resuming: the server already knows how many scenarios were answered.
      state.index = Math.min(attempt.answeredCount, scenarios.length - 1);
      if (attempt.answeredCount >= scenarios.length) {
        return finishLab();
      }
      state.streak = 0;
      if (attempt.answeredCount > 0) {
        toast(`Welcome back. Picking up at question ${attempt.answeredCount + 1}.`);
        renderScenario();
      } else {
        renderIntro(labId);
      }
      showView('lab');
    } catch (error) {
      handleError(error);
    }
  }

  /** The "before you start" card: what the lab covers and what to look out for. */
  function renderIntro(labId) {
    const lab = state.labs.find((l) => l.id === labId) || {};
    $('#lab-title').textContent = state.attempt.labTitle;
    $('#lab-position').textContent = `${state.scenarios.length} questions`;
    $('#lab-score').textContent = state.attempt.score;
    $('#lab-progress').style.width = '0%';

    $('#intro-text').textContent = lab.description || '';
    const tips = $('#intro-tips');
    tips.replaceChildren();
    (TOPIC_TIPS[lab.topic] || DEFAULT_TIPS).forEach((tip) => tips.appendChild(el('li', { text: tip })));
    $('#intro-length').textContent = `${state.scenarios.length} questions. You get feedback after each one, and you can stop and come back any time.`;

    $('#lab-intro').hidden = false;
    $('#scenario-card').hidden = true;
  }

  function renderScenario() {
    const scenario = state.scenarios[state.index];
    state.answered = false;
    $('#lab-intro').hidden = true;
    $('#scenario-card').hidden = false;

    $('#lab-title').textContent = state.attempt.labTitle;
    $('#lab-position').textContent = `Question ${state.index + 1} of ${state.scenarios.length}`;
    $('#lab-score').textContent = state.attempt.score;
    $('#lab-progress').style.width = `${(state.index / state.scenarios.length) * 100}%`;

    $('#scenario-title').textContent = scenario.title;
    $('#scenario-text').textContent = scenario.scenarioText;

    const evidence = $('#scenario-evidence');
    evidence.replaceChildren();
    evidence.hidden = !scenario.evidence.length;
    evidence.dataset.window = EVIDENCE_WINDOWS[scenario.type] || 'Details';
    scenario.evidence.forEach((item) => {
      evidence.appendChild(el('div', { className: 'evidence-row' }, [
        el('div', { className: 'evidence-label', text: item.label }),
        el('div', { className: 'evidence-value', text: item.value }),
      ]));
    });

    const options = $('#scenario-options');
    options.className = 'options';
    options.replaceChildren();
    scenario.options.forEach((option) => {
      const input = el('input', {
        attrs: { type: 'radio', name: 'answer', value: option.id, id: `opt-${option.id}` },
      });
      options.appendChild(el('label', {
        className: 'option',
        attrs: { 'data-option': option.id },
      }, [input, el('span', { text: option.text })]));
    });

    $('#feedback').hidden = true;
    $('#answer-form').hidden = false;
    $('#submit-answer').hidden = false;
    $('#submit-answer').disabled = false;
  }

  function bindRunner() {
    $('#answer-form').addEventListener('submit', async (event) => {
      event.preventDefault();
      if (state.answered) return;

      const selected = $('#scenario-options input:checked');
      if (!selected) {
        toast('Choose an answer first.');
        return;
      }

      $('#submit-answer').disabled = true;
      try {
        const feedback = await api(`/api/attempts/${state.attempt.id}/responses`, {
          method: 'POST',
          body: { scenarioId: state.scenarios[state.index].id, selectedOptionId: selected.value },
        });
        showFeedback(feedback, selected.value);
      } catch (error) {
        $('#submit-answer').disabled = false;
        handleError(error);
      }
    });

    $('#next-scenario').addEventListener('click', async () => {
      if (state.index + 1 >= state.scenarios.length) {
        await finishLab();
        return;
      }
      state.index += 1;
      renderScenario();
    });

    $('#intro-start').addEventListener('click', () => {
      renderScenario();
      const first = $('#scenario-options input');
      if (first) first.focus();
    });

    $('#exit-lab').addEventListener('click', () => {
      toast('Progress saved. You can resume this lab later.');
      openLabs();
    });
  }

  function showFeedback(feedback, selectedOptionId) {
    state.answered = true;
    state.attempt.score = feedback.runningScore;
    $('#lab-score').textContent = feedback.runningScore;
    $('#lab-progress').style.width = `${(feedback.answeredCount / feedback.totalScenarios) * 100}%`;

    const options = $('#scenario-options');
    options.classList.add('is-locked');
    options.querySelectorAll('input').forEach((input) => { input.disabled = true; });
    options.querySelectorAll('.option').forEach((label) => {
      const id = label.dataset.option;
      if (id === feedback.correctOptionId) label.classList.add('is-correct');
      else if (id === selectedOptionId) label.classList.add('is-wrong');
    });

    state.streak = feedback.correct ? (state.streak || 0) + 1 : 0;
    if (window.Sound) window.Sound.play(feedback.correct ? 'correct' : 'wrong');
    const scenario = state.scenarios[state.index];
    const textOf = (id) => (scenario.options.find((o) => o.id === id) || {}).text;
    window.Feedback.render($('#feedback-body'), {
      correct: feedback.correct,
      name: learnerName(),
      points: feedback.pointsAwarded,
      picked: textOf(selectedOptionId),
      best: textOf(feedback.correctOptionId),
      explanation: feedback.explanation,
      streak: state.streak,
    });

    $('#next-scenario').textContent = feedback.answeredCount >= feedback.totalScenarios
      ? 'See my results'
      : 'Next question';
    $('#submit-answer').hidden = true;
    $('#feedback').hidden = false;
    $('#feedback').scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }

  async function finishLab() {
    try {
      const result = await api(`/api/attempts/${state.attempt.id}/complete`, { method: 'POST' });
      renderResult(result);
      showView('result');
      if (window.Sound && result.percentage >= 80) window.Sound.play('win');
    } catch (error) {
      handleError(error);
    }
  }

  function renderResult(result) {
    paintLesson(result.labId);
    $('#result-title').textContent = `${result.labTitle} complete`;
    const name = learnerName();
    const missed = result.totalScenarios - result.correctCount;
    $('#result-message').textContent = result.percentage >= 80
      ? `Great work, ${name}. You got ${result.correctCount} of ${result.totalScenarios} right.`
      : result.percentage >= 50
        ? `Good effort, ${name}. You got ${result.correctCount} of ${result.totalScenarios}. Read the ${missed === 1 ? 'one' : missed} you missed below, then try again.`
        : `Thanks for sticking with it, ${name}. Read the takeaways below, then try again. Most people improve a lot on a second go.`;
    $('#result-percent').textContent = `${result.percentage}%`;
    const ring = $('#result-ring');
    ring.style.strokeDashoffset = '100';
    requestAnimationFrame(() => requestAnimationFrame(() => { ring.style.strokeDashoffset = String(100 - result.percentage); }));
    $('#result-band').textContent = result.performanceBand;
    $('#result-points').textContent = `${result.score} / ${result.maxScore}`;
    $('#result-correct').textContent = `${result.correctCount} / ${result.totalScenarios}`;

    const review = $('#result-review');
    review.replaceChildren();
    // Missed questions first: they are the ones worth reading.
    const ordered = result.review.slice().sort((a, b) => Number(a.correct) - Number(b.correct));
    ordered.forEach((item) => {
      const children = [
        el('h3', { text: item.title }),
        el('p', {
          className: 'review-answer',
          text: item.correct
            ? 'You got this one.'
            : `You picked "${item.selectedOptionText || 'nothing'}". The safer answer is "${item.correctOptionText || '-'}".`,
        }),
      ];
      if (item.explanation) {
        const { first, rest } = window.Feedback.takeaway(item.explanation);
        const remember = el('p', { className: 'fb-remember' });
        remember.append(el('strong', { text: 'Remember: ' }), first);
        children.push(remember);
        if (rest) {
          const why = el('details', { className: 'fb-why' });
          why.append(el('summary', { text: 'Why?' }), el('p', { text: rest }));
          children.push(why);
        }
      }

      review.appendChild(el('li', {}, [
        el('div', { className: `review-item ${item.correct ? 'ok' : 'bad'}` }, children),
      ]));
    });
  }

  // ---------------------------------------------------------------- home

  async function openHome() {
    showView('home');
    // Practice maze is only offered when the Unity build exists, so probe before rendering.
    await detectSimulation();
    if (!state.labs.length) {
      try {
        state.labs = await api('/api/labs');
      } catch (_) {
        // Non-fatal: the lab list is only needed for the count in the lede.
      }
    }
    await detectSimulation();
    $('#home-greeting').textContent = state.user ? `Welcome back, ${state.user.username}` : 'Welcome back';

    // The unfinished attempt, if there is one, decides whether Continue is offered at all.
    let unfinished = null;
    let progress = null;
    try {
      progress = await api('/api/users/me/progress');
      unfinished = (progress.recentAttempts || []).find((a) => a.status !== 'COMPLETED') || null;
    } catch (_) {
      // A home screen that cannot reach progress should still offer the other two actions.
      unfinished = null;
    }

    renderHomeStats(progress);
    renderHomeActions(unfinished);
  }

  function renderHomeStats(progress) {
    const host = $('#home-stats');
    host.replaceChildren();
    const total = state.labs.length || 6;
    const stats = [
      [`${progress ? progress.labsCompleted : 0}/${total}`, 'Labs completed'],
      [progress && progress.completedAttempts ? `${progress.averagePercentage}%` : '-', 'Average score'],
      [progress ? progress.totalScore.toLocaleString() : '0', 'Points earned'],
    ];
    stats.forEach(([value, label]) => host.appendChild(el('div', { className: 'home-stat' }, [
      el('span', { className: 'home-stat-value', text: value }),
      el('span', { className: 'home-stat-label', text: label }),
    ])));
  }

  function renderHomeActions(unfinished) {
    const host = $('#home-actions');
    host.replaceChildren();

    // Continue comes first when it exists: resuming is the cheapest useful thing to do,
    // and burying it is what makes people start over and lose their place.
    if (unfinished) {
      host.appendChild(homeAction({
        title: 'Continue',
        glyph: 'play',
        detail: `${unfinished.labTitle}. Pick up where you stopped.`,
        primary: true,
        onPick: () => startLab(unfinished.labId),
      }));
    }

    host.appendChild(homeAction({
      title: 'Start a lab',
      glyph: 'grid',
      detail: 'Work through scenarios and get an explanation after every answer',
      primary: !unfinished,
      onPick: () => openLabs(),
    }));

    host.appendChild(homeAction({
      title: 'Escape game',
      glyph: 'game',
      detail: 'Find the key and answer a question at every barrier. Practice only, it never changes your score.',
      onPick: () => openEscape(),
    }));
  }

  function homeAction({ title, detail, glyph, primary = false, onPick }) {
    const card = el('button', { className: `home-action${primary ? ' is-primary' : ''}` }, [
      el('span', { className: 'home-action-icon' }, [icon(glyph, 20)]),
      el('span', { className: 'home-action-title', text: title }),
      el('span', { className: 'home-action-detail', text: detail }),
      el('span', { className: 'home-action-go' }, [icon('arrow', 18)]),
    ]);
    card.addEventListener('click', onPick);
    return card;
  }

  // ---------------------------------------------------------------- escape game

  function openEscape() {
    showView('escape');
    window.EscapeGame.open(state.user);
  }

  // ---------------------------------------------------------------- progress

  async function openProgress() {
    try {
      const progress = await api('/api/users/me/progress');
      renderProgress(progress);
      showView('progress');
    } catch (error) {
      handleError(error);
    }
  }

  function renderProgress(progress) {
    const stats = $('#progress-stats');
    stats.replaceChildren();
    [
      ['Labs completed', progress.labsCompleted],
      ['Attempts', progress.totalAttempts],
      ['Best points', `${progress.totalScore} / ${progress.totalPossible}`],
      ['Average', `${progress.averagePercentage}%`],
      ['Standing', progress.performanceBand],
    ].forEach(([label, value]) => {
      stats.appendChild(el('div', { className: 'stat' }, [
        el('div', { className: 'stat-value', text: String(value) }),
        el('div', { className: 'stat-label', text: label }),
      ]));
    });

    // Subjects first: this is the part that answers "what should I do next?".
    const topicsBody = $('#progress-topics tbody');
    topicsBody.replaceChildren();
    const topics = progress.topicProgress || [];
    if (!topics.length) {
      topicsBody.appendChild(el('tr', {}, [
        el('td', { className: 'empty', text: 'No topics yet.', attrs: { colspan: 6 } }),
      ]));
    }
    topics.forEach((topic) => {
      topicsBody.appendChild(el('tr', {}, [
        el('td', { text: topic.topic }),
        el('td', { text: String(topic.labCount) }),
        el('td', { text: String(topic.attempts) }),
        el('td', { text: `${topic.bestScore} / ${topic.maxScore}` }),
        el('td', { text: `${topic.percentage}%` }),
        el('td', { text: topic.band }),
      ]));
    });

    const labsBody = $('#progress-labs tbody');
    labsBody.replaceChildren();
    if (!progress.labProgress.length) {
      labsBody.appendChild(el('tr', {}, [
        el('td', { className: 'empty', text: 'No completed labs yet.', attrs: { colspan: 5 } }),
      ]));
    }
    progress.labProgress.forEach((lab) => {
      labsBody.appendChild(el('tr', {}, [
        el('td', { text: lab.labTitle }),
        el('td', { text: String(lab.attempts) }),
        el('td', { text: `${lab.bestScore} / ${lab.maxScore}` }),
        el('td', { text: `${lab.bestPercentage}%` }),
        el('td', { text: formatDate(lab.lastCompletedAt) }),
      ]));
    });

    const attemptsBody = $('#progress-attempts tbody');
    attemptsBody.replaceChildren();
    if (!progress.recentAttempts.length) {
      attemptsBody.appendChild(el('tr', {}, [
        el('td', { className: 'empty', text: 'No attempts yet.', attrs: { colspan: 5 } }),
      ]));
    }
    progress.recentAttempts.forEach((attempt) => {
      const action = el('button', {
        className: 'btn btn-small',
        text: attempt.status === 'COMPLETED' ? 'Review' : 'Resume',
      });
      action.addEventListener('click', () => {
        if (attempt.status === 'COMPLETED') reviewAttempt(attempt.id);
        else startLab(attempt.labId);
      });

      attemptsBody.appendChild(el('tr', {}, [
        el('td', { text: attempt.labTitle }),
        el('td', { text: attempt.status === 'COMPLETED' ? 'Completed' : 'In progress' }),
        el('td', { text: `${attempt.score} / ${attempt.maxScore}` }),
        el('td', { text: formatDate(attempt.startTime) }),
        el('td', {}, [action]),
      ]));
    });
  }

  async function reviewAttempt(attemptId) {
    try {
      const result = await api(`/api/attempts/${attemptId}/result`);
      renderResult(result);
      showView('result');
    } catch (error) {
      handleError(error);
    }
  }

  // ---------------------------------------------------------------- admin

  async function openAdmin() {
    try {
      state.labs = await api('/api/labs');
      renderAdminList();
      showView('admin');
    } catch (error) {
      handleError(error);
    }
  }

  function renderAdminList() {
    const list = $('#admin-lab-list');
    list.replaceChildren();
    state.labs.forEach((lab) => {
      const button = el('button', { className: state.adminLabId === lab.id ? 'is-active' : '' }, [
        el('strong', { text: lab.title }),
        el('small', { text: `${lab.scenarioCount} scenarios - ${lab.difficulty}` }),
      ]);
      button.addEventListener('click', () => openAdminLab(lab.id));
      list.appendChild(el('li', {}, [button]));
    });
  }

  function labForm(lab, onSubmit) {
    const form = el('form', { className: 'form' });
    const value = lab || { title: '', description: '', difficulty: 'BEGINNER', category: '', displayOrder: state.labs.length + 1 };

    form.appendChild(field('Title', 'title', value.title));
    form.appendChild(fieldTextarea('Description', 'description', value.description));

    const row = el('div', { className: 'field-row' });
    row.appendChild(fieldSelect('Difficulty', 'difficulty', ['BEGINNER', 'INTERMEDIATE', 'ADVANCED'], value.difficulty));
    row.appendChild(field('Category', 'category', value.category));
    form.appendChild(row);
    form.appendChild(field('Display order', 'displayOrder', value.displayOrder, 'number'));

    const actions = el('div', { className: 'row-actions' }, [
      el('button', { className: 'btn btn-primary', text: lab ? 'Save changes' : 'Create lab', attrs: { type: 'submit' } }),
    ]);
    form.appendChild(actions);

    form.addEventListener('submit', (event) => {
      event.preventDefault();
      const data = Object.fromEntries(new FormData(form));
      data.displayOrder = Number(data.displayOrder) || 0;
      onSubmit(data);
    });
    return form;
  }

  function field(label, name, value, type = 'text') {
    return el('div', { className: 'field' }, [
      el('label', {}, [
        el('span', { text: label }),
        el('input', { attrs: { name, type, value: value ?? '', required: true } }),
      ]),
    ]);
  }

  function fieldTextarea(label, name, value) {
    const textarea = el('textarea', { attrs: { name, required: true } });
    textarea.value = value ?? '';
    return el('div', { className: 'field' }, [el('label', {}, [el('span', { text: label }), textarea])]);
  }

  function fieldSelect(label, name, values, selected) {
    const select = el('select', { attrs: { name } });
    values.forEach((v) => {
      const option = el('option', { text: v, attrs: { value: v } });
      if (v === selected) option.selected = true;
      select.appendChild(option);
    });
    return el('div', { className: 'field' }, [el('label', {}, [el('span', { text: label }), select])]);
  }

  function showNewLabForm() {
    state.adminLabId = null;
    renderAdminList();
    const detail = $('#admin-detail');
    detail.replaceChildren(el('h2', { text: 'New lab' }));
    detail.appendChild(labForm(null, async (data) => {
      try {
        const created = await api('/api/admin/labs', { method: 'POST', body: data });
        toast('Lab created.');
        state.labs = await api('/api/labs');
        openAdminLab(created.id);
      } catch (error) {
        handleError(error);
      }
    }));
  }

  async function openAdminLab(labId) {
    state.adminLabId = labId;
    renderAdminList();
    try {
      const [lab, scenarios] = await Promise.all([
        api(`/api/labs/${labId}`),
        api(`/api/admin/labs/${labId}/scenarios`),
      ]);
      renderAdminDetail(lab, scenarios);
    } catch (error) {
      handleError(error);
    }
  }

  function renderAdminDetail(lab, scenarios) {
    const detail = $('#admin-detail');
    detail.replaceChildren(el('h2', { text: 'Edit lab' }));

    detail.appendChild(labForm(lab, async (data) => {
      try {
        await api(`/api/admin/labs/${lab.id}`, { method: 'PUT', body: data });
        toast('Lab saved.');
        state.labs = await api('/api/labs');
        renderAdminList();
      } catch (error) {
        handleError(error);
      }
    }));

    const deleteBtn = el('button', { className: 'btn btn-danger btn-small', text: 'Delete this lab' });
    deleteBtn.addEventListener('click', async () => {
      if (!confirm(`Delete "${lab.title}" and all of its scenarios?`)) return;
      try {
        await api(`/api/admin/labs/${lab.id}`, { method: 'DELETE' });
        toast('Lab deleted.');
        state.adminLabId = null;
        state.labs = await api('/api/labs');
        renderAdminList();
        $('#admin-detail').replaceChildren(el('p', { className: 'empty', text: 'Select a lab to edit.' }));
      } catch (error) {
        handleError(error);
      }
    });
    detail.appendChild(deleteBtn);

    detail.appendChild(el('h2', { text: `Scenarios (${scenarios.length})` }));
    scenarios.forEach((scenario) => {
      const edit = el('button', { className: 'btn btn-small', text: 'Edit' });
      edit.addEventListener('click', () => showScenarioForm(lab, scenario));

      const remove = el('button', { className: 'btn btn-small btn-danger', text: 'Delete' });
      remove.addEventListener('click', async () => {
        if (!confirm(`Delete scenario "${scenario.title}"?`)) return;
        try {
          await api(`/api/admin/labs/${lab.id}/scenarios/${scenario.id}`, { method: 'DELETE' });
          toast('Scenario deleted.');
          openAdminLab(lab.id);
        } catch (error) {
          handleError(error);
        }
      });

      detail.appendChild(el('div', { className: 'scenario-admin-item' }, [
        el('span', { text: `${scenario.orderIndex}. ${scenario.title}` }),
        el('div', { className: 'row-actions' }, [edit, remove]),
      ]));
    });

    const add = el('button', { className: 'btn btn-primary', text: 'Add scenario' });
    add.addEventListener('click', () => showScenarioForm(lab, null, scenarios.length + 1));
    detail.appendChild(el('div', { className: 'row-actions' }, [add]));
  }

  function showScenarioForm(lab, scenario, nextOrder = 1) {
    const detail = $('#admin-detail');
    detail.replaceChildren(el('h2', { text: scenario ? 'Edit scenario' : 'New scenario' }));

    const value = scenario || {
      orderIndex: nextOrder, type: 'MULTIPLE_CHOICE', title: '', scenarioText: '',
      evidence: [], explanation: '', points: 10,
      options: [{ text: '', correct: true }, { text: '', correct: false }],
    };

    const form = el('form', { className: 'form' });
    form.appendChild(field('Title', 'title', value.title));
    form.appendChild(fieldTextarea('Scenario text', 'scenarioText', value.scenarioText));

    const row = el('div', { className: 'field-row' });
    row.appendChild(fieldSelect('Type', 'type',
      ['PHISHING_EMAIL', 'URL_INSPECTION', 'LOG_ANALYSIS', 'POLICY_DECISION', 'MULTIPLE_CHOICE'], value.type));
    row.appendChild(field('Points', 'points', value.points, 'number'));
    form.appendChild(row);
    form.appendChild(field('Order', 'orderIndex', value.orderIndex, 'number'));

    // Evidence rows (label / value pairs shown in the grey panel).
    form.appendChild(el('h3', { text: 'Evidence' }));
    const evidenceBox = el('div');
    form.appendChild(evidenceBox);
    const addEvidence = (item = { label: '', value: '' }) => {
      const remove = el('button', { className: 'btn btn-small btn-danger', text: 'x', attrs: { type: 'button' } });
      const rowNode = el('div', { className: 'editor-row' }, [
        el('input', { attrs: { placeholder: 'Label', value: item.label, 'data-evidence-label': true } }),
        el('input', { attrs: { placeholder: 'Value', value: item.value, 'data-evidence-value': true } }),
        remove,
      ]);
      remove.addEventListener('click', () => rowNode.remove());
      evidenceBox.appendChild(rowNode);
    };
    (value.evidence || []).forEach(addEvidence);
    const addEvidenceBtn = el('button', { className: 'btn btn-small', text: 'Add evidence row', attrs: { type: 'button' } });
    addEvidenceBtn.addEventListener('click', () => addEvidence());
    form.appendChild(addEvidenceBtn);

    // Answer options; the radio marks the single correct one.
    form.appendChild(el('h3', { text: 'Answer options' }));
    const optionsBox = el('div');
    form.appendChild(optionsBox);
    const addOption = (option = { text: '', correct: false }) => {
      const radio = el('input', { attrs: { type: 'radio', name: 'correct-option' } });
      radio.checked = Boolean(option.correct);
      const remove = el('button', { className: 'btn btn-small btn-danger', text: 'x', attrs: { type: 'button' } });
      const rowNode = el('div', { className: 'option-row', attrs: { 'data-option-row': true } }, [
        radio,
        el('input', { attrs: { placeholder: 'Option text', value: option.text, 'data-option-text': true } }),
        remove,
      ]);
      remove.addEventListener('click', () => rowNode.remove());
      optionsBox.appendChild(rowNode);
    };
    (value.options || []).forEach(addOption);
    const addOptionBtn = el('button', { className: 'btn btn-small', text: 'Add option', attrs: { type: 'button' } });
    addOptionBtn.addEventListener('click', () => addOption());
    form.appendChild(addOptionBtn);

    form.appendChild(fieldTextarea('Explanation shown after answering', 'explanation', value.explanation));

    const cancel = el('button', { className: 'btn', text: 'Cancel', attrs: { type: 'button' } });
    cancel.addEventListener('click', () => openAdminLab(lab.id));
    form.appendChild(el('div', { className: 'row-actions' }, [
      el('button', { className: 'btn btn-primary', text: 'Save scenario', attrs: { type: 'submit' } }),
      cancel,
    ]));

    form.addEventListener('submit', async (event) => {
      event.preventDefault();
      const data = Object.fromEntries(new FormData(form));

      const evidence = Array.from(evidenceBox.querySelectorAll('.editor-row')).map((rowNode) => ({
        label: rowNode.querySelector('[data-evidence-label]').value.trim(),
        value: rowNode.querySelector('[data-evidence-value]').value.trim(),
      })).filter((item) => item.label || item.value);

      const options = Array.from(optionsBox.querySelectorAll('[data-option-row]')).map((rowNode) => ({
        text: rowNode.querySelector('[data-option-text]').value.trim(),
        correct: rowNode.querySelector('input[type="radio"]').checked,
      })).filter((option) => option.text);

      if (options.filter((option) => option.correct).length !== 1) {
        toast('Mark exactly one option as correct.');
        return;
      }

      const body = {
        orderIndex: Number(data.orderIndex) || 1,
        type: data.type,
        title: data.title,
        scenarioText: data.scenarioText,
        evidence,
        explanation: data.explanation,
        points: Number(data.points) || 10,
        options,
      };

      try {
        if (scenario) {
          await api(`/api/admin/labs/${lab.id}/scenarios/${scenario.id}`, { method: 'PUT', body });
        } else {
          await api(`/api/admin/labs/${lab.id}/scenarios`, { method: 'POST', body });
        }
        toast('Scenario saved.');
        state.labs = await api('/api/labs');
        openAdminLab(lab.id);
      } catch (error) {
        handleError(error);
      }
    });

    detail.appendChild(form);
  }

  // ---------------------------------------------------------------- startup

  function bindNav() {
    $$('[data-view]').forEach((node) => node.addEventListener('click', () => {
      const view = node.dataset.view;
      if (view === 'home') openHome();
      else if (view === 'labs') openLabs();
      else if (view === 'escape') openEscape();
      else if (view === 'progress') openProgress();
      else if (view === 'admin') openAdmin();
    }));

    $('#new-lab-btn').addEventListener('click', showNewLabForm);
  }

  async function boot() {
    bindAuth();
    bindRunner();
    bindNav();

    try {
      const user = await api('/api/auth/me');
      setSession(user);
      await openLabs();
    } catch (_) {
      showView('auth');
    }
  }

  document.addEventListener('DOMContentLoaded', boot);
})();
