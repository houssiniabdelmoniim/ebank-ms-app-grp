import { SilkPainter } from './silk-painter.js';

const PALETTE = ['#BFE4FF', '#2436FF', '#7D6BFF', '#FF8FD0', '#FFBE7A'];
const CARD_BLUE = '#1420D8';
const WIDE_SHAPE = [0.78, 0.56, 0.24, 0.6];
const TALL_SHAPE = [0.5, 0.3, 0.34, -0.16];
const MAX_DOTS = 14;

const ribbon = document.getElementById('ribbon');
const silk = document.getElementById('silk');
const tilt = document.querySelector('.tilt');
const card = document.querySelector('.card');
const username = document.getElementById('username');
const password = document.getElementById('password');
const owner = document.getElementById('owner');
const dots = document.getElementById('dots');

const calm = matchMedia('(prefers-reduced-motion: reduce)');
const painter = new SilkPainter();
const pointer = [0, 0];
const target = [0, 0];
let time = 4;
let speed = 1;
let busy = false;
// Après une erreur, la page revient sans rejouer son entrée
let open = calm.matches || document.querySelector('[aria-invalid="true"]') ? 1 : 0.15;
let before = performance.now();

function fit(canvas, scale) {
  const width = Math.round(canvas.clientWidth * scale);
  const height = Math.round(canvas.clientHeight * scale);
  if (canvas.width !== width || canvas.height !== height) Object.assign(canvas, { width, height });
  return width / height;
}

function draw(now) {
  const seconds = Math.min(0.05, (now - before) / 1000);
  before = now;
  const ease = (rate) => 1 - Math.exp(-seconds * rate);
  speed += ((busy ? 3.4 : 1) - speed) * ease(3);
  open += (1 - open) * ease(1.7);
  pointer.forEach((value, i) => (pointer[i] += (target[i] - value) * ease(5)));
  if (!calm.matches) time += seconds * speed;

  const [x, y] = pointer;
  const scene = { time, flow: 0, palette: PALETTE };
  const ratio = fit(ribbon, Math.min(1.5, devicePixelRatio));
  const [left, ...shape] = innerWidth > 1020 ? WIDE_SHAPE : TALL_SHAPE;
  painter.paint(ribbon, { ...scene, open, layers: [2, 1, 0], shape: [ratio * left, ...shape], wide: 0.92, pull: [x, -y] });

  if (silk.clientWidth) {
    fit(silk, 2);
    const pull = [x * 0.4, -y * 0.4];
    painter.paint(silk, { ...scene, open: 1, ground: CARD_BLUE, layers: [1, 0], shape: [0.34, 0.44, 0.3, 0.3], wide: 0.62, pull });
    const lift = calm.matches ? 0 : Math.sin(time * 0.9) * 7;
    tilt.style.transform = `translateY(${lift}px) rotateX(${6 - y * 10}deg) rotateY(${-15 + x * 16}deg) rotateZ(5deg)`;
  }
  if (!calm.matches) requestAnimationFrame(draw);
}

function showOwner() {
  owner.textContent = username.value.trim() || 'Votre compte';
}

function showDots() {
  dots.textContent = '•'.repeat(Math.min(MAX_DOTS, password.value.length));
}

requestAnimationFrame(draw);
addEventListener('resize', () => calm.matches && requestAnimationFrame(draw));
calm.addEventListener('change', () => requestAnimationFrame(draw));
addEventListener('pointermove', (event) => {
  if (event.pointerType === 'touch' || calm.matches) return;
  target[0] = (event.clientX / innerWidth) * 2 - 1;
  target[1] = (event.clientY / innerHeight) * 2 - 1;
});
addEventListener('submit', () => (busy = true));
addEventListener('pageshow', () => (busy = false));

if (username) {
  username.addEventListener('input', showOwner);
  showOwner();
}
if (password) {
  password.addEventListener('input', showDots);
  password.addEventListener('focus', () => card.classList.add('flipped'));
  password.addEventListener('blur', () => card.classList.remove('flipped'));
}
