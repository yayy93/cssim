// What a learner sees right after answering, shared by the lessons and the escape game.
// Kept short on purpose: a personal verdict, what they picked, one line to remember, and the
// full explanation tucked behind "Why?" for anyone who wants it.
(function () {
  'use strict';

  const RIGHT = ['Nice catch, {name}.', 'Spot on, {name}.', 'Good eye, {name}.', 'Exactly right, {name}.'];
  const WRONG = ['Not quite, {name}.', 'Close, {name}, but not this one.', 'Not this time, {name}.'];

  let turn = 0;

  /** Splits on ". " and friends only, so web addresses like evil.example stay whole. */
  function sentences(text) {
    const out = [];
    const boundary = /[.!?]["')\]]?(\s+|$)/g;
    let start = 0;
    let match;
    while ((match = boundary.exec(text)) !== null) {
      const end = match.index + match[0].length;
      const sentence = text.slice(start, end).trim();
      if (sentence) out.push(sentence);
      start = end;
      if (end >= text.length) break;
    }
    const tail = text.slice(start).trim();
    if (tail) out.push(tail);
    return out;
  }

  /**
   * The one thing to take away from an explanation. Many explanations open by naming the
   * answer ("B." or "A password manager."), which teaches nothing on its own, so a short
   * opener is skipped in favour of the first sentence that actually explains.
   */
  function takeaway(text) {
    const parts = sentences((text || '').trim());
    if (!parts.length) return { first: '', rest: '' };
    let index = parts.findIndex((sentence) => sentence.split(/\s+/).length >= 6);
    if (index < 0) index = 0;
    const first = parts[index];
    // Everything else stays under "Why?", except a bare answer label like "B.".
    const rest = parts.filter((sentence, i) => i !== index && sentence.split(/\s+/).length >= 3).join(' ');
    return { first, rest };
  }

  function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text != null) node.textContent = text;
    return node;
  }

  /**
   * Fills host with the feedback for one answer.
   * options: { correct, name, points, picked, best, explanation, cost, streak }
   */
  function render(host, options) {
    const { correct, name, points, picked, best, explanation, cost, streak } = options;
    const lines = correct ? RIGHT : WRONG;
    turn += 1;
    const greeting = lines[turn % lines.length].replace('{name}', name || 'there');

    host.replaceChildren();

    const verdict = el('p', `fb-verdict ${correct ? 'ok' : 'bad'}`);
    verdict.append(el('span', 'fb-word', greeting));
    if (correct && points) verdict.append(el('span', 'fb-points', `+${points} points`));
    if (!correct && cost) verdict.append(el('span', 'fb-points', `-${cost}`));
    host.append(verdict);

    if (correct && streak >= 3) {
      host.append(el('p', 'fb-streak', `That's ${streak} right in a row.`));
    }

    if (!correct && picked) {
      const pick = el('p', 'fb-pick');
      pick.append('You picked ', el('strong', null, picked), '.');
      if (best) pick.append(' The safer answer is ', el('strong', null, best), '.');
      host.append(pick);
    }

    const { first, rest } = takeaway(explanation);
    if (first) {
      const remember = el('p', 'fb-remember');
      remember.append(el('strong', null, 'Remember: '), first);
      host.append(remember);
    }
    if (rest) {
      const why = el('details', 'fb-why');
      why.append(el('summary', null, 'Why?'), el('p', null, rest));
      host.append(why);
    }
  }

  window.Feedback = { render, takeaway };
})();
