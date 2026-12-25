/** Small helpers for building the page. */

export const $ = selector => document.querySelector(selector);

/**
 * Makes an element: el('button.primary', { onclick: save }, 'Save').
 * Text always goes in as text, never as HTML, so nobody can sneak a script into a name.
 */
export function el(tagAndClasses, props = {}, ...children) {
  const [tag, ...classes] = tagAndClasses.split('.');
  const node = document.createElement(tag);
  if (classes.length) node.className = classes.join(' ');
  for (const [key, value] of Object.entries(props)) {
    if (key === 'style') for (const [name, v] of Object.entries(value)) node.style.setProperty(name, v);
    else if (key === 'data') Object.assign(node.dataset, value);
    else if (key in node) node[key] = value;
    else node.setAttribute(key, value);
  }
  node.append(...children.flat().filter(child => child !== null && child !== undefined && child !== false));
  return node;
}

export const calm = matchMedia('(prefers-reduced-motion: reduce)');

/** Runs update(), then slides every [data-key] element from its old place to its new one. */
export function slide(container, update) {
  const before = new Map();
  for (const node of container.querySelectorAll('[data-key]')) before.set(node.dataset.key, node.getBoundingClientRect().top);
  update();
  if (calm.matches) return;
  let fresh = 0;
  for (const node of container.querySelectorAll('[data-key]')) {
    const old = before.get(node.dataset.key);
    if (old === undefined) {
      node.animate([{ opacity: 0, transform: 'translateY(14px)' }, { opacity: 1, transform: 'none' }],
        { duration: 420, delay: Math.min(fresh++, 10) * 35, easing: 'cubic-bezier(.2,.8,.2,1)', fill: 'backwards' });
    } else {
      const move = old - node.getBoundingClientRect().top;
      if (Math.abs(move) > 1) {
        node.animate([{ transform: `translateY(${move}px)` }, { transform: 'none' }],
          { duration: 480, easing: 'cubic-bezier(.2,.8,.2,1)' });
      }
    }
  }
}

/** Counts a number up from 0. */
export function countUp(node, target, format = n => Math.round(n)) {
  if (calm.matches || !target) { node.textContent = format(target); return; }
  const start = performance.now();
  (function step(now) {
    const t = Math.min(1, Math.max(0, (now - start) / 800));
    node.textContent = format(target * (1 - (1 - t) ** 3));
    if (t < 1) requestAnimationFrame(step);
  })(start);
}
