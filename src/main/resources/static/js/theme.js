// Light/dark theme for every page. Load it in <head> without defer, so a saved choice
// is applied before first paint and the page never flashes the wrong colours.
(function () {
  var root = document.documentElement;
  var KEY = 'cssim-theme';

  try {
    var saved = localStorage.getItem(KEY);
    if (saved === 'light' || saved === 'dark') root.dataset.theme = saved;
  } catch (e) { /* storage blocked: follow the system setting */ }

  var media = window.matchMedia('(prefers-color-scheme: dark)');

  function isDark() {
    return root.dataset.theme ? root.dataset.theme === 'dark' : media.matches;
  }

  function render() {
    // The button names the mode it switches *to*, which is clearer than an unlabeled icon.
    var label = document.getElementById('theme-label');
    if (label) label.textContent = isDark() ? 'Light mode' : 'Dark mode';
  }

  document.addEventListener('DOMContentLoaded', function () {
    var toggle = document.getElementById('theme-toggle');
    if (!toggle) return;
    toggle.addEventListener('click', function () {
      var next = isDark() ? 'light' : 'dark';
      root.dataset.theme = next;
      try { localStorage.setItem(KEY, next); } catch (e) { /* not saved, still applied */ }
      render();
    });
    media.addEventListener('change', render);
    render();
  });
})();
