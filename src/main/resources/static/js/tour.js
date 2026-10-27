// Welcome page run-through of the escape game: three still pictures that fade from one to the
// next. It only swaps a class every few seconds; the fade and slow zoom are plain CSS, so it
// stays light on phones and older laptops. It waits while off screen, while the tab is hidden,
// while the pointer or keyboard focus is on it, and for anyone who prefers reduced motion.
(function () {
  var tour = document.querySelector('[data-tour]');
  if (!tour) return;

  var slides = Array.prototype.slice.call(tour.querySelectorAll('.tour-slide'));
  var steps = Array.prototype.slice.call(tour.querySelectorAll('.tour-step'));
  var pause = tour.querySelector('.tour-pause');
  var reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
  var DELAY = 4500;

  var current = 0;
  var timer = null;
  var stopped = reduceMotion.matches;

  function show(index) {
    current = (index + slides.length) % slides.length;
    slides.forEach(function (slide, n) {
      slide.classList.toggle('is-active', n === current);
      slide.setAttribute('aria-hidden', n === current ? 'false' : 'true');
    });
    steps.forEach(function (step, n) {
      if (n === current) step.setAttribute('aria-current', 'step');
      else step.removeAttribute('aria-current');
    });
  }

  // On screen right now? False while signed in too, because the welcome view is hidden.
  function onScreen() {
    if (!tour.offsetParent) return false;
    var box = tour.getBoundingClientRect();
    return box.bottom > 0 && box.top < window.innerHeight;
  }

  // Someone looking closely (pointer over it, or keyboard focus in it) keeps the slide where it is.
  function tick() {
    if (onScreen() && !tour.matches(':hover') && !tour.querySelector(':focus-visible')) show(current + 1);
    schedule();
  }

  function schedule() {
    clearTimeout(timer);
    if (!stopped && document.visibilityState === 'visible') timer = setTimeout(tick, DELAY);
  }

  function renderPause() {
    pause.textContent = stopped ? 'Play' : 'Pause';
    pause.setAttribute('aria-pressed', String(stopped));
  }

  steps.forEach(function (step, n) {
    step.addEventListener('click', function () { show(n); schedule(); });
  });

  pause.addEventListener('click', function () {
    stopped = !stopped;
    renderPause();
    schedule();
  });

  document.addEventListener('visibilitychange', schedule);

  show(0);
  renderPause();
  schedule();
})();
