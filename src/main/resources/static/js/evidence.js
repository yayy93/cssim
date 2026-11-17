/**
 * Renders a scenario's evidence rows, including a picture, video, or audio clip
 * when the row points at a file under /media/.
 */
function renderEvidence(container, items) {
  container.replaceChildren();
  const list = items || [];
  container.hidden = list.length === 0;

  list.forEach((item) => {
    const src = safeMediaSrc(item.mediaSrc);
    const kind = (item.mediaKind || '').toLowerCase();
    if (src && (kind === 'image' || kind === 'video' || kind === 'audio')) {
      container.appendChild(mediaRow(item, kind, src));
      return;
    }

    const row = document.createElement('div');
    row.className = 'evidence-row';
    const label = document.createElement('div');
    label.className = 'evidence-label';
    label.textContent = item.label || '';
    const value = document.createElement('div');
    value.className = 'evidence-value';
    value.textContent = item.value || '';
    row.append(label, value);
    container.appendChild(row);
  });
}

function mediaRow(item, kind, src) {
  const row = document.createElement('figure');
  row.className = 'evidence-row evidence-media';

  const label = document.createElement('figcaption');
  label.className = 'evidence-label';
  label.textContent = item.label || '';
  row.appendChild(label);

  if (kind === 'image') {
    const img = document.createElement('img');
    img.src = src;
    img.alt = item.value || item.label || 'Lesson picture';
    img.width = 640;
    img.height = 480;
    row.appendChild(img);
  } else if (kind === 'video') {
    const video = document.createElement('video');
    video.controls = true;
    video.preload = 'metadata';
    video.width = 640;
    video.height = 360;
    video.setAttribute('playsinline', '');
    const source = document.createElement('source');
    source.src = src;
    source.type = 'video/mp4';
    video.appendChild(source);
    row.appendChild(video);
  } else {
    const audio = document.createElement('audio');
    audio.controls = true;
    audio.preload = 'metadata';
    audio.src = src;
    row.appendChild(audio);
  }

  if (item.value) {
    const caption = document.createElement('p');
    caption.className = 'evidence-value';
    caption.textContent = item.value;
    row.appendChild(caption);
  }
  return row;
}

function safeMediaSrc(src) {
  if (typeof src !== 'string') return '';
  if (!src.startsWith('/media/') || src.includes('..') || src.includes('\\') || src.includes('://')) return '';
  return src;
}
