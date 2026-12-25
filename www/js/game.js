// ============================================================
//  ПК МАСТЕР 3D — симулятор сборки ПК с реалистичной графикой
//  Three.js r160, реальные GLB-модели, живой монитор FPS
// ============================================================
import * as THREE from '../vendor/three.module.js';
import { OrbitControls } from '../vendor/OrbitControls.js';
import { GLTFLoader } from '../vendor/GLTFLoader.js';
import { CATALOG, GAMES, PRESETS, calcFps, verdictOf, bottleneckOf, checkBuild } from './data.js';

// ---------------- состояние ----------------
const state = {
  build: { cpu: null, gpu: null, ram: null, ssd: null, mobo: null, psu: null },
  preset: PRESETS[2],          // Высокие по умолчанию
  uiGame: 'gtav',              // игра, показанная на 3D-мониторе
  results: {},                 // gameId -> расчёт FPS
  deviceFps: 0,                // реальный FPS рендера этого устройства
  bench: null,                 // результат 3D-стресс-теста устройства
  sound: true,
  glassOpen: true,
  testUntil: 0,
  bsodUntil: 0,
  lastErrors: [],
};

let scene, camera, renderer, controls, clock;
let pcInterior, glassPanel, monitorTex, monitorCtx;
const fans = [];              // крутящиеся вентиляторы
let ramStrips = [];           // RGB-полоски памяти
let dust, stressMesh = null;
let mixers = [];
const animFly = [];           // анимации установки деталей
let benchFrames = 0, benchStart = 0, hudFrames = 0, hudTime = performance.now();
let lastMonitorDraw = 0;

const $ = (s) => document.querySelector(s);

// ---------------- звук (WebAudio, всё синтезировано) ----------------
let actx = null, humGain = null;
function audioInit() {
  if (actx) return;
  try {
    actx = new (window.AudioContext || window.webkitAudioContext)();
    humGain = actx.createGain(); humGain.gain.value = 0;
    const o1 = actx.createOscillator(); o1.type = 'sine'; o1.frequency.value = 52;
    const o2 = actx.createOscillator(); o2.type = 'sawtooth'; o2.frequency.value = 104;
    const g2 = actx.createGain(); g2.gain.value = 0.25;
    o1.connect(humGain); o2.connect(g2); g2.connect(humGain);
    humGain.connect(actx.destination);
    o1.start(); o2.start();
  } catch (e) { /* без звука */ }
}
function beep(freq, dur, type, vol) {
  if (!actx || !state.sound) return;
  const o = actx.createOscillator(), g = actx.createGain();
  o.type = type || 'square'; o.frequency.value = freq;
  g.gain.setValueAtTime(vol || 0.12, actx.currentTime);
  g.gain.exponentialRampToValueAtTime(0.001, actx.currentTime + dur);
  o.connect(g); g.connect(actx.destination);
  o.start(); o.stop(actx.currentTime + dur);
}
const sfx = {
  click: () => { beep(520, 0.06); setTimeout(() => beep(880, 0.08), 40); },
  error: () => { beep(150, 0.3, 'sawtooth', 0.14); },
  success: () => { beep(660, 0.12); setTimeout(() => beep(990, 0.14), 90); setTimeout(() => beep(1320, 0.2), 190); },
  whoosh: () => { beep(220, 0.15, 'triangle', 0.06); },
};

// ---------------- утилиты ----------------
function labelTex(w, h, draw) {
  const c = document.createElement('canvas');
  c.width = w; c.height = h;
  draw(c.getContext('2d'), w, h);
  const t = new THREE.CanvasTexture(c);
  t.colorSpace = THREE.SRGBColorSpace;
  t.anisotropy = 4;
  return t;
}
function box(w, h, d, mat) {
  const m = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), mat);
  m.castShadow = true; m.receiveShadow = true;
  return m;
}
function disposeGroup(g) {
  g.traverse((o) => {
    if (o.geometry) o.geometry.dispose();
    if (o.material) {
      const mats = Array.isArray(o.material) ? o.material : [o.material];
      mats.forEach((m) => { if (m.map) m.map.dispose(); m.dispose(); });
    }
  });
}

// ---------------- материалы ----------------
const M = {
  dark:      () => new THREE.MeshStandardMaterial({ color: 0x0a0d13, metalness: 0.85, roughness: 0.35 }),
  steel:     () => new THREE.MeshStandardMaterial({ color: 0x14181f, metalness: 0.9,  roughness: 0.28 }),
  glass:     () => new THREE.MeshPhysicalMaterial({ color: 0x9db8d8, metalness: 0, roughness: 0.04, transparent: true, opacity: 0.14, side: THREE.DoubleSide }),
  pcb:       () => new THREE.MeshStandardMaterial({ color: 0x0e1520, metalness: 0.4, roughness: 0.55 }),
  alu:       () => new THREE.MeshStandardMaterial({ color: 0x9aa4b0, metalness: 0.95, roughness: 0.3 }),
  copper:    () => new THREE.MeshStandardMaterial({ color: 0xb87333, metalness: 0.9, roughness: 0.35 }),
  black:     () => new THREE.MeshStandardMaterial({ color: 0x101216, metalness: 0.2, roughness: 0.8 }),
  wood:      () => new THREE.MeshStandardMaterial({ color: 0x241a12, roughness: 0.75, metalness: 0.05 }),
  neonCyan:  () => new THREE.MeshStandardMaterial({ color: 0x00e5ff, emissive: 0x00e5ff, emissiveIntensity: 2.2 }),
  neonPink:  () => new THREE.MeshStandardMaterial({ color: 0xff2d95, emissive: 0xff2d95, emissiveIntensity: 2.0 }),
};

// ---------------- сцена ----------------
function initScene() {
  renderer = new THREE.WebGLRenderer({ antialias: true, powerPreference: 'high-performance' });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
  renderer.setSize(window.innerWidth, window.innerHeight);
  renderer.shadowMap.enabled = true;
  renderer.shadowMap.type = THREE.PCFSoftShadowMap;
  renderer.toneMapping = THREE.ACESFilmicToneMapping;
  renderer.toneMappingExposure = 1.05;
  $('#scene').appendChild(renderer.domElement);

  scene = new THREE.Scene();
  scene.background = new THREE.Color(0x070a12);
  scene.fog = new THREE.Fog(0x070a12, 24, 70);

  camera = new THREE.PerspectiveCamera(48, window.innerWidth / window.innerHeight, 0.1, 120);
  camera.position.set(7.5, 5.0, 9.5);

  controls = new OrbitControls(camera, renderer.domElement);
  controls.enableDamping = true;
  controls.dampingFactor = 0.06;
  controls.target.set(-1.5, 3, 0.5);
  controls.minDistance = 2.5;
  controls.maxDistance = 26;
  controls.maxPolarAngle = 1.53;

  // свет — тёплый ключевой + неоновые контровые
  scene.add(new THREE.HemisphereLight(0x6f7fa8, 0x0a0a12, 0.55));
  const key = new THREE.SpotLight(0xfff0dc, 900, 30, 0.72, 0.45, 1.6);
  key.position.set(1.5, 9, 3);
  key.castShadow = true;
  key.shadow.mapSize.set(1024, 1024);
  key.shadow.bias = -0.0005;
  scene.add(key, key.target);

  const cyan = new THREE.PointLight(0x00e5ff, 55, 22, 1.8); cyan.position.set(-7.5, 4.5, -4); scene.add(cyan);
  const pink = new THREE.PointLight(0xff2d95, 45, 22, 1.8); pink.position.set(7.5, 5.5, -3.5); scene.add(pink);
  const warm = new THREE.PointLight(0xffc077, 20, 14, 2); warm.position.set(2.5, 4.6, 3.4); scene.add(warm);

  buildRoom();
  buildDesk();
  buildCase();
  buildMonitor();
  buildDust();

  clock = new THREE.Clock();
  window.addEventListener('resize', onResize);
}

function onResize() {
  camera.aspect = window.innerWidth / window.innerHeight;
  camera.updateProjectionMatrix();
  renderer.setSize(window.innerWidth, window.innerHeight);
}

function buildRoom() {
  const floor = new THREE.Mesh(
    new THREE.PlaneGeometry(70, 70),
    new THREE.MeshStandardMaterial({ color: 0x0e1118, metalness: 0.5, roughness: 0.42 })
  );
  floor.rotation.x = -Math.PI / 2;
  floor.receiveShadow = true;
  scene.add(floor);

  const grid = new THREE.GridHelper(70, 70, 0x1b2a3d, 0x101621);
  grid.position.y = 0.02;
  scene.add(grid);

  // задняя стена с неоновой вывеской
  const wall = new THREE.Mesh(
    new THREE.PlaneGeometry(40, 14),
    new THREE.MeshStandardMaterial({ color: 0x0c0f16, roughness: 0.9 })
  );
  wall.position.set(0, 7, -6.6);
  wall.receiveShadow = true;
  scene.add(wall);

  const sign = new THREE.Mesh(
    new THREE.PlaneGeometry(8.4, 1.9),
    new THREE.MeshBasicMaterial({
      map: labelTex(1024, 232, (g, w, h) => {
        g.fillStyle = '#05070d'; g.fillRect(0, 0, w, h);
        g.strokeStyle = '#00e5ff'; g.lineWidth = 6; g.strokeRect(14, 14, w - 28, h - 28);
        g.fillStyle = '#00e5ff'; g.font = 'bold 118px Arial';
        g.textAlign = 'center'; g.textBaseline = 'middle';
        g.shadowColor = '#00e5ff'; g.shadowBlur = 34;
        g.fillText('⚡ ПК МАСТЕР 3D ⚡', w / 2, h / 2 + 6);
      }),
    })
  );
  sign.position.set(0.2, 7.6, -6.5);
  scene.add(sign);

  // боковые стены-намёки
  for (const sx of [-13, 13]) {
    const s = new THREE.Mesh(new THREE.PlaneGeometry(26, 14), new THREE.MeshStandardMaterial({ color: 0x0a0d13, roughness: 0.95 }));
    s.position.set(sx, 7, 3); s.rotation.y = sx > 0 ? -Math.PI / 2 : Math.PI / 2;
    scene.add(s);
  }
  // неоновые линии на полу
  for (const z of [-5.8, 6.2]) {
    const strip = new THREE.Mesh(new THREE.BoxGeometry(26, 0.03, 0.09), M.neonCyan());
    strip.position.set(0, 0.03, z);
    scene.add(strip);
  }
  // полка на стене (для декора: феррари, бумбокс)
  const shelf = box(7.2, 0.14, 1.5, M.wood());
  shelf.position.set(0.7, 5.5, -4.9);
  scene.add(shelf);
  for (const bx of [-2.4, 0.7, 3.6]) {
    const br = box(0.12, 0.55, 1.2, M.dark());
    br.position.set(bx, 5.15, -4.9);
    scene.add(br);
  }
}

function buildDesk() {
  const desk = new THREE.Group();
  const top = box(11.5, 0.28, 5.0, M.wood());
  top.position.y = 2.82;
  desk.add(top);
  for (const [lx, lz] of [[-5.3, 2.1], [5.3, 2.1], [-5.3, -2.1], [5.3, -2.1]]) {
    const leg = box(0.22, 2.68, 0.22, M.dark());
    leg.position.set(lx, 1.34, lz);
    desk.add(leg);
  }
  // коврик
  const pad = new THREE.Mesh(
    new THREE.PlaneGeometry(5.6, 2.6),
    new THREE.MeshStandardMaterial({ color: 0x0b1220, roughness: 0.9 })
  );
  pad.rotation.x = -Math.PI / 2;
  pad.position.set(1.4, 2.965, 0.9);
  desk.add(pad);
  scene.add(desk);
}

// ---------- вентилятор ----------
function makeFan(radius, facing) {
  // facing: 'x' | '-x' | 'z' | '-z' | 'y' — направление оси вращения
  const fan = new THREE.Group();
  const rim = new THREE.Mesh(new THREE.TorusGeometry(radius, radius * 0.09, 8, 28), M.black());
  fan.add(rim);
  const hub = new THREE.Mesh(new THREE.CylinderGeometry(radius * 0.28, radius * 0.28, radius * 0.22, 12), M.dark());
  hub.rotation.x = Math.PI / 2;
  fan.add(hub);
  const blades = new THREE.Group();
  const bladeMat = new THREE.MeshStandardMaterial({ color: 0x1c2129, metalness: 0.4, roughness: 0.5, transparent: true, opacity: 0.92 });
  for (let i = 0; i < 7; i++) {
    const b = new THREE.Mesh(new THREE.BoxGeometry(radius * 0.62, radius * 0.2, 0.02), bladeMat);
    b.position.x = radius * 0.52;
    const pivot = new THREE.Group();
    pivot.add(b);
    pivot.rotation.z = (i / 7) * Math.PI * 2;
    b.rotation.x = 0.5;
    blades.add(pivot);
  }
  fan.add(blades);
  // ориентация диска
  if (facing === 'x') fan.rotation.y = Math.PI / 2;
  else if (facing === '-x') fan.rotation.y = -Math.PI / 2;
  else if (facing === '-z') fan.rotation.y = Math.PI;
  else if (facing === 'y') fan.rotation.x = Math.PI / 2;
  else if (facing === '-y') fan.rotation.x = -Math.PI / 2;
  const ringGlow = new THREE.Mesh(new THREE.TorusGeometry(radius * 0.88, radius * 0.03, 6, 28), M.neonCyan());
  fan.add(ringGlow);
  fans.push({ group: blades, speed: 5 + Math.random() * 2, glow: ringGlow.material });
  return fan;
}

// ---------- корпус ПК (статичная рама + стекло) ----------
const CASE_POS = { x: -7.6, z: 0.6 };
const CASE_W = 2.6, CASE_H = 4.6, CASE_D = 3.4;

function buildCase() {
  const g = new THREE.Group();
  g.position.set(CASE_POS.x, 0, CASE_POS.z);

  const t = 0.07;
  const panelMat = M.dark();
  // верх/низ/зад/перед/лево
  const bottom = box(CASE_W, t, CASE_D, panelMat); bottom.position.y = t / 2; g.add(bottom);
  const top = box(CASE_W, t, CASE_D, panelMat); top.position.y = CASE_H - t / 2; g.add(top);
  const back = box(CASE_W, CASE_H, t, panelMat); back.position.set(0, CASE_H / 2, -CASE_D / 2); g.add(back);
  const left = box(t, CASE_H, CASE_D, panelMat); left.position.set(-CASE_W / 2, CASE_H / 2, 0); g.add(left);

  // передняя панель с логотипом и вертикальной RGB-полосой
  const front = box(CASE_W, CASE_H, t, M.steel());
  front.position.set(0, CASE_H / 2, CASE_D / 2);
  g.add(front);
  const logo = new THREE.Mesh(
    new THREE.PlaneGeometry(1.6, 0.5),
    new THREE.MeshBasicMaterial({
      map: labelTex(512, 160, (gg, w, h) => {
        gg.clearRect(0, 0, w, h);
        gg.fillStyle = '#ff2d95'; gg.font = 'bold 52px Arial';
        gg.textAlign = 'center'; gg.textBaseline = 'middle';
        gg.shadowColor = '#ff2d95'; gg.shadowBlur = 18;
        gg.fillText('ПК МАСТЕР', w / 2, h / 2);
      }),
      transparent: true,
    })
  );
  logo.position.set(0, CASE_H - 0.75, CASE_D / 2 + 0.04);
  g.add(logo);
  const vstrip = new THREE.Mesh(new THREE.BoxGeometry(0.05, CASE_H * 0.92, 0.05), M.neonPink());
  vstrip.position.set(-CASE_W / 2 + 0.1, CASE_H / 2, CASE_D / 2 + 0.05);
  g.add(vstrip);

  // угловые столбы
  for (const sx of [-1, 1]) for (const sz of [-1, 1]) {
    const p = box(0.13, CASE_H, 0.13, M.steel());
    p.position.set(sx * (CASE_W / 2 - 0.05), CASE_H / 2, sz * (CASE_D / 2 - 0.05));
    g.add(p);
  }

  // стекло (съёмное)
  glassPanel = new THREE.Group();
  const glass = new THREE.Mesh(new THREE.PlaneGeometry(CASE_D - 0.12, CASE_H - 0.2), M.glass());
  glass.rotation.y = Math.PI / 2;
  glass.position.set(CASE_W / 2 - 0.02, CASE_H / 2, 0);
  glassPanel.add(glass);
  const glassFrameTop = box(0.06, 0.06, CASE_D, M.steel()); glassFrameTop.position.set(CASE_W / 2 - 0.02, CASE_H - 0.14, 0); glassPanel.add(glassFrameTop);
  const glassFrameBot = box(0.06, 0.06, CASE_D, M.steel()); glassFrameBot.position.set(CASE_W / 2 - 0.02, 0.14, 0); glassPanel.add(glassFrameBot);
  g.add(glassPanel);

  scene.add(g);
  pcInterior = new THREE.Group();
  pcInterior.position.set(CASE_POS.x, 0, CASE_POS.z);
  scene.add(pcInterior);
  rebuildPC(null);
}

// ---------- интерьер корпуса: пересборка под текущую сборку ----------
function rebuildPC(newSlot) {
  fans.length = 0;  // все вентиляторы живут внутри interior и пересоздаются
  disposeGroup(pcInterior);
  pcInterior.clear();
  ramStrips = [];

  const B = state.build;
  const PG = {};                      // группы деталей по слотам (для анимации)
  const grpOf = (slot) => { const g = new THREE.Group(); PG[slot] = g; pcInterior.add(g); return g; };
  const x0 = -CASE_W / 2;             // левая стенка (x локальный)
  const moboX = x0 + 0.42;            // плоскость мат. платы (лицом к стеклу)

  // корпусные вентиляторы: перед x3 + задний x1
  const caseGrp = grpOf('case');
  for (const fy of [1.15, 2.3, 3.45]) {
    const f = makeFan(0.52, 'z');
    f.position.set(0, fy, CASE_D / 2 + 0.03);
    caseGrp.add(f);
  }
  const rear = makeFan(0.48, '-z');
  rear.position.set(0, 3.7, -CASE_D / 2 - 0.03);
  caseGrp.add(rear);

  // ---- материнская плата ----
  if (B.mobo) {
    const grp = grpOf('mobo');
    const mobo = box(0.1, 2.95, 2.75, M.pcb());
    mobo.position.set(moboX, 2.85, -0.05);
    grp.add(mobo);
    const name = new THREE.Mesh(
      new THREE.PlaneGeometry(1.7, 0.34),
      new THREE.MeshBasicMaterial({
        map: labelTex(512, 96, (g, w, h) => {
          g.clearRect(0, 0, w, h);
          g.fillStyle = '#7fd7ff'; g.font = 'bold 44px Arial';
          g.textAlign = 'center'; g.textBaseline = 'middle';
          g.fillText(B.mobo.name.replace(/\s*\(.*\)/, ''), w / 2, h / 2);
        }),
        transparent: true,
      })
    );
    name.rotation.y = Math.PI / 2;
    name.position.set(moboX + 0.06, 1.75, 0.7);
    grp.add(name);
    // чипсет
    const chipset = box(0.06, 0.42, 0.42, M.black()); chipset.position.set(moboX + 0.07, 2.0, -0.55); grp.add(chipset);
  }

  // ---- процессор + кулер ----
  if (B.cpu) {
    const grp = grpOf('cpu');
    const ihs = box(0.34, 0.05, 0.34, M.alu());
    ihs.position.set(moboX + 0.08, 3.32, -0.5);
    grp.add(ihs);
    // башенный кулер: радиатор + медные трубки + вентилятор
    const towerBig = B.cpu.score > 70;
    const finMat = new THREE.MeshStandardMaterial({
      map: labelTex(64, 64, (g, w, h) => {
        g.fillStyle = '#9aa4b0'; g.fillRect(0, 0, w, h);
        g.fillStyle = '#6f7883';
        for (let y = 0; y < h; y += 8) g.fillRect(0, y, w, 4);
      }),
      metalness: 0.9, roughness: 0.35,
    });
    const tower = box(towerBig ? 0.85 : 0.65, towerBig ? 1.3 : 1.05, 0.52, finMat);
    tower.position.set(moboX + 0.5, 3.35, -0.5);
    grp.add(tower);
    for (let i = 0; i < 4; i++) {
      const pipe = new THREE.Mesh(new THREE.CylinderGeometry(0.035, 0.035, 1.15, 8), M.copper());
      pipe.position.set(moboX + 0.55, 3.3, -0.68 + i * 0.12);
      grp.add(pipe);
    }
    const coolerFan = makeFan(towerBig ? 0.4 : 0.32, 'x');
    coolerFan.position.set(moboX + 1.0, 3.35, -0.5);
    grp.add(coolerFan);
    const cpuLabel = new THREE.Mesh(
      new THREE.PlaneGeometry(0.9, 0.24),
      new THREE.MeshBasicMaterial({
        map: labelTex(384, 96, (g, w, h) => {
          g.clearRect(0, 0, w, h);
          g.fillStyle = '#ffd76e'; g.font = 'bold 30px Arial';
          g.textAlign = 'center'; g.textBaseline = 'middle';
          g.fillText(B.cpu.name.split(' ').slice(-2).join(' '), w / 2, h / 2);
        }),
        transparent: true,
      })
    );
    cpuLabel.rotation.y = Math.PI / 2;
    cpuLabel.position.set(moboX + 0.94, 3.78, -0.5);
    grp.add(cpuLabel);
  }

  // ---- оперативная память ----
  if (B.ram) {
    const grp = grpOf('ram');
    const nSlots = 4;
    for (let i = 0; i < Math.min(B.ram.sticks, nSlots); i++) {
      const stick = box(0.055, 1.4, 0.1, B.ram.type === 'DDR5' ? M.steel() : M.black());
      stick.position.set(moboX + 0.1, 3.3, 0.15 + i * 0.22);
      grp.add(stick);
      const strip = new THREE.Mesh(
        new THREE.BoxGeometry(0.06, 0.08, 0.1),
        new THREE.MeshStandardMaterial({ color: 0x00e5ff, emissive: 0x00e5ff, emissiveIntensity: 2 })
      );
      strip.position.set(moboX + 0.1, 4.02, 0.15 + i * 0.22);
      grp.add(strip);
      ramStrips.push(strip.material);
    }
  }

  // ---- видеокарта ----
  if (B.gpu) {
    const grp = grpOf('gpu');
    const gLen = B.gpu.score > 90 ? 2.8 : B.gpu.score > 70 ? 2.4 : B.gpu.score > 40 ? 1.9 : B.gpu.score > 20 ? 1.5 : 1.2;
    const gH = B.gpu.score > 90 ? 0.62 : 0.5;
    const gY = 2.25;
    const body = box(1.15, gH, gLen, M.steel());
    body.position.set(moboX + 0.72, gY, 0.25);
    grp.add(body);
    const backplate = box(1.0, 0.04, gLen - 0.15, M.dark());
    backplate.position.set(moboX + 0.72, gY + gH / 2 + 0.02, 0.25);
    grp.add(backplate);
    // вентиляторы видеокарты смотрят вниз
    const nFans = gLen > 2.3 ? 3 : gLen > 1.4 ? 2 : 1;
    for (let i = 0; i < nFans; i++) {
      const f = makeFan(0.2, '-y');
      f.position.set(moboX + 0.72, gY - gH / 2 - 0.03, 0.25 - gLen / 2 + gLen * (i + 0.5) / nFans);
      grp.add(f);
    }
    // подсветка логотипа + шильдик
    const glow = new THREE.Mesh(new THREE.BoxGeometry(0.03, 0.1, gLen * 0.4), B.gpu.score > 90 ? M.neonPink() : M.neonCyan());
    glow.position.set(moboX + 1.3, gY, 0.25);
    grp.add(glow);
    const gLabel = new THREE.Mesh(
      new THREE.PlaneGeometry(gLen * 0.8, 0.3),
      new THREE.MeshBasicMaterial({
        map: labelTex(512, 96, (g, w, h) => {
          g.clearRect(0, 0, w, h);
          g.fillStyle = B.gpu.score > 90 ? '#c9b3ff' : '#9fe873';
          g.font = 'bold 40px Arial'; g.textAlign = 'center'; g.textBaseline = 'middle';
          g.fillText(B.gpu.name.replace('NVIDIA GeForce ', '').replace('AMD Radeon ', ''), w / 2, h / 2);
        }),
        transparent: true,
      })
    );
    gLabel.rotation.y = Math.PI / 2;
    gLabel.position.set(moboX + 1.31, gY + 0.12, 0.25);
    grp.add(gLabel);
  }

  // ---- блок питания ----
  if (B.psu) {
    const grp = grpOf('psu');
    const psu = box(2.1, 0.62, 1.9, M.black());
    psu.position.set(0, 0.42, 0.55);
    grp.add(psu);
    const pLabel = new THREE.Mesh(
      new THREE.PlaneGeometry(1.5, 0.34),
      new THREE.MeshBasicMaterial({
        map: labelTex(512, 96, (g, w, h) => {
          g.clearRect(0, 0, w, h);
          g.fillStyle = '#ffe066'; g.font = 'bold 40px Arial';
          g.textAlign = 'center'; g.textBaseline = 'middle';
          g.fillText(`${B.psu.watts}W ${B.psu.cert}`, w / 2, h / 2);
        }),
        transparent: true,
      })
    );
    pLabel.rotation.y = Math.PI / 2;
    pLabel.position.set(1.06, 0.42, 0.55);
    grp.add(pLabel);
    const pf = makeFan(0.24, 'y');
    pf.position.set(-0.3, 0.76, 0.55);
    grp.add(pf);
  }

  // ---- накопитель ----
  if (B.ssd) {
    const grp = grpOf('ssd');
    if (B.ssd.type === 'nvme') {
      const m2 = box(0.04, 0.8, 0.24, M.pcb());
      m2.position.set(moboX + 0.09, 2.15, 0.5);
      grp.add(m2);
      const hs = box(0.05, 0.7, 0.26, M.alu());
      hs.position.set(moboX + 0.12, 2.15, 0.5);
      grp.add(hs);
    } else if (B.ssd.type === 'sata') {
      const d = box(0.5, 0.28, 0.7, M.black());
      d.position.set(0.3, 1.25, -0.95);
      grp.add(d);
    } else {
      const cage = box(1.0, 1.0, 1.15, M.steel());
      cage.position.set(0.35, 1.25, -0.9);
      grp.add(cage);
      const d = box(0.85, 0.3, 0.95, M.black());
      d.position.set(0.35, 1.25, -0.9);
      grp.add(d);
    }
  }

  pcInterior.userData.partGroups = PG;
  applyGlass();
  if (newSlot) flyIn(newSlot);
}

function applyGlass() {
  if (!glassPanel) return;
  glassPanel.visible = state.glassOpen;
}

// анимация установки детали — деталь «опускается» внутрь корпуса
function flyIn(slot) {
  const PG = pcInterior.userData && pcInterior.userData.partGroups;
  const grp = PG && PG[slot];
  if (!grp) return;
  animFly.push({ grp, t: 0 });
  sfx.whoosh();
}

// ---------- монитор на столе ----------
const MON = { x: 1.5, z: 0.0, y: 2.96 };
function buildMonitor() {
  const g = new THREE.Group();
  const stand = new THREE.Mesh(new THREE.CylinderGeometry(0.08, 0.3, 0.75, 10), M.dark());
  stand.position.y = 0.38;
  g.add(stand);
  const bezel = box(3.5, 2.15, 0.12, M.dark());
  bezel.position.y = 1.72;
  g.add(bezel);
  monitorCtx = document.createElement('canvas');
  monitorCtx.width = 640; monitorCtx.height = 400;
  monitorTex = new THREE.CanvasTexture(monitorCtx);
  monitorTex.colorSpace = THREE.SRGBColorSpace;
  const screen = new THREE.Mesh(
    new THREE.PlaneGeometry(3.28, 2.0),
    new THREE.MeshBasicMaterial({ map: monitorTex })
  );
  screen.position.set(0, 1.72, 0.065);
  g.add(screen);
  const led = new THREE.Mesh(new THREE.BoxGeometry(0.3, 0.02, 0.02), M.neonCyan());
  led.position.set(0, 0.62, 0.07);
  g.add(led);
  g.position.set(MON.x, MON.y, MON.z);
  g.rotation.y = -0.25;
  scene.add(g);

  // клавиатура и мышь
  const kb = box(2.3, 0.09, 0.85, M.black());
  kb.position.set(1.7, 3.02, 1.75);
  kb.rotation.y = -0.22;
  scene.add(kb);
  const kbTex = labelTex(512, 160, (gg, w, h) => {
    gg.fillStyle = '#12151c'; gg.fillRect(0, 0, w, h);
    gg.fillStyle = '#1d2230';
    for (let r = 0; r < 4; r++) for (let c = 0; c < 13; c++) gg.fillRect(10 + c * 38, 10 + r * 36, 32, 28);
  });
  const kbTop = new THREE.Mesh(new THREE.PlaneGeometry(2.2, 0.72), new THREE.MeshBasicMaterial({ map: kbTex }));
  kbTop.rotation.x = -Math.PI / 2; kbTop.rotation.z = -0.22;
  kbTop.position.set(1.7, 3.07, 1.75);
  scene.add(kbTop);
  const mouse = new THREE.Mesh(new THREE.SphereGeometry(0.22, 12, 10), M.black());
  mouse.scale.set(1, 0.55, 1.5);
  mouse.position.set(3.35, 3.06, 1.8);
  scene.add(mouse);

  drawMonitor();
}

function drawMonitor() {
  if (!monitorCtx) return;
  const g = monitorCtx.getContext('2d');
  const W = 640, H = 400;
  const now = performance.now();
  g.fillStyle = '#0a0e18'; g.fillRect(0, 0, W, H);

  if (now < state.bsodUntil) {
    // СИНИЙ ЭКРАН — сборка несовместима
    g.fillStyle = '#0a5bd3'; g.fillRect(0, 0, W, H);
    g.fillStyle = '#fff'; g.font = 'bold 100px Arial'; g.fillText(':(', 60, 150);
    g.font = '26px Arial';
    g.fillText('На вашем ПК возникла проблема...', 60, 210);
    g.fillText('SYSTEM_FAIL — проверь совместимость', 60, 250);
    g.font = '20px Arial'; g.fillStyle = '#cfe3ff';
    g.fillText(state.lastErrors[0] ? state.lastErrors[0].slice(0, 56) : 'несовместимые компоненты', 60, 300);
    g.fillText('Код остановки: INCOMPATIBLE_HARDWARE', 60, 330);
    monitorTex.needsUpdate = true;
    return;
  }

  // шапка
  g.fillStyle = '#101828'; g.fillRect(0, 0, W, 54);
  g.fillStyle = '#00e5ff'; g.font = 'bold 24px Arial'; g.textAlign = 'left';
  g.fillText('СИСТЕМНЫЙ МОНИТОР — ПК МАСТЕР 3D', 18, 35);
  g.fillStyle = '#3b4a66'; g.fillRect(0, 54, W, 2);

  const game = GAMES.find((x) => x.id === state.uiGame) || GAMES[0];
  const res = state.results[game.id];
  const fps = res ? res.fps : 0;

  // большой FPS
  g.textAlign = 'left';
  g.fillStyle = '#8ea3c8'; g.font = '20px Arial';
  g.fillText(`${game.icon} ${game.name} · ${state.preset.name}`, 20, 100);
  g.fillStyle = fps >= 60 ? '#5dff8f' : fps >= 25 ? '#ffd76e' : '#ff5d5d';
  g.font = 'bold 150px Arial';
  g.fillText(String(fps), 20, 240);
  g.fillStyle = '#8ea3c8'; g.font = 'bold 34px Arial';
  g.fillText('FPS', 30 + String(fps).length * 84, 238);
  if (res) {
    g.fillStyle = '#66799c'; g.font = '19px Arial';
    g.fillText(`1% low: ${res.low1} FPS · VRAM: ${res.needVram} ГБ ${res.vramFail ? '(НЕ ХВАТАЕТ!)' : 'OK'}`, 20, 278);
    const bn = bottleneckOf(res.bottleneck);
    g.fillStyle = res.bottleneck === 'cpu' ? '#ffb35d' : res.bottleneck === 'gpu' ? '#ff7ab8' : '#5dff8f';
    g.fillText(bn.text, 20, 306);
  } else {
    g.fillStyle = '#66799c'; g.font = '22px Arial';
    g.fillText('Собери ПК в каталоге слева →', 20, 240);
  }

  // загрузка CPU/GPU
  const cpuL = res ? res.cpuLoad : 0, gpuL = res ? res.gpuLoad : 0;
  const bar = (label, val, y, color) => {
    g.fillStyle = '#8ea3c8'; g.font = 'bold 18px Arial'; g.fillText(label, 370, y - 6);
    g.fillStyle = '#182238'; g.fillRect(370, y, 240, 16);
    g.fillStyle = color; g.fillRect(370, y, 240 * (val / 100), 16);
    g.fillStyle = '#c9d6ee'; g.font = '15px Arial'; g.fillText(val + '%', 372, y + 13);
  };
  bar('CPU', cpuL, 96, '#ffb35d');
  bar('GPU', gpuL, 130, '#ff7ab8');

  // реальные FPS устройства
  g.fillStyle = '#182238'; g.fillRect(360, 160, 260, 90);
  g.fillStyle = '#8ea3c8'; g.font = '17px Arial';
  g.fillText('Демо-сцена этого устройства:', 372, 186);
  g.fillStyle = '#00e5ff'; g.font = 'bold 40px Arial';
  const dev = state.bench ? `${state.bench} FPS` : `${state.deviceFps} FPS`;
  g.fillText(dev, 372, 232);

  // мини-таблица игр
  g.fillStyle = '#0d1322'; g.fillRect(0, 330, W, 70);
  GAMES.slice(0, 4).forEach((gm, i) => {
    const r = state.results[gm.id];
    const x = 30 + i * 150;
    g.fillStyle = '#66799c'; g.font = '15px Arial'; g.textAlign = 'left';
    g.fillText(`${gm.icon} ${gm.name}`, x, 352);
    g.fillStyle = !r ? '#3b4a66' : r.fps >= 60 ? '#5dff8f' : r.fps >= 25 ? '#ffd76e' : '#ff5d5d';
    g.font = 'bold 24px Arial';
    g.fillText(r ? r.fps + '' : '—', x, 384);
    if (gm.id === state.uiGame) { g.fillStyle = '#00e5ff'; g.fillRect(x - 10, 338, 3, 52); }
  });

  if (now < state.testUntil) {
    g.fillStyle = 'rgba(0,229,255,0.12)'; g.fillRect(0, 0, W, H);
    g.fillStyle = '#00e5ff'; g.font = 'bold 42px Arial'; g.textAlign = 'center';
    g.fillText('⏳ ИДЁТ СТРЕСС-ТЕСТ...', W / 2, H / 2);
    g.textAlign = 'left';
  }
  monitorTex.needsUpdate = true;
}

// ---------- пылинки / атмосфера ----------
function buildDust() {
  const N = 320;
  const pos = new Float32Array(N * 3);
  for (let i = 0; i < N; i++) {
    pos[i * 3] = (Math.random() - 0.5) * 24;
    pos[i * 3 + 1] = Math.random() * 9;
    pos[i * 3 + 2] = (Math.random() - 0.5) * 20;
  }
  const geo = new THREE.BufferGeometry();
  geo.setAttribute('position', new THREE.BufferAttribute(pos, 3));
  const mat = new THREE.PointsMaterial({
    color: 0x9fc8ff, size: 0.055, transparent: true, opacity: 0.5,
    blending: THREE.AdditiveBlending, depthWrite: false,
  });
  dust = new THREE.Points(geo, mat);
  scene.add(dust);
}

// ---------- стресс-тест устройства (реальный замер FPS) ----------
function stressOn() {
  if (stressMesh) return;
  const N = 240;
  const geo = new THREE.BoxGeometry(0.16, 0.16, 0.16);
  const mat = new THREE.MeshStandardMaterial({ color: 0x00e5ff, emissive: 0x087c8c, metalness: 0.6, roughness: 0.3 });
  stressMesh = new THREE.InstancedMesh(geo, mat, N);
  stressMesh.userData.seed = [];
  for (let i = 0; i < N; i++) {
    stressMesh.userData.seed.push({
      r: 5 + Math.random() * 5, a: Math.random() * Math.PI * 2,
      y: 1 + Math.random() * 7, sp: 0.3 + Math.random() * 0.8, ph: Math.random() * Math.PI * 2,
    });
  }
  scene.add(stressMesh);
}
function stressOff() {
  if (!stressMesh) return;
  scene.remove(stressMesh);
  stressMesh.geometry.dispose(); stressMesh.material.dispose();
  stressMesh = null;
}

// ---------- загрузка GLB-моделей ----------
const loader = new GLTFLoader();
const ASSETS = [
  { key: 'ferrari', url: 'assets/models/ferrari.glb',    size: 2.5, axis: 'z', pos: [2.6, 0, -4.9], rotY: Math.PI / 2, base: 5.55, shelf: true },
  { key: 'boombox', url: 'assets/models/BoomBox.glb',    size: 1.5, axis: 'x', pos: [-1.3, 0, -4.9], rotY: 0.5, base: 5.55, shelf: true },
  { key: 'duck',    url: 'assets/models/duck.glb',       size: 0.5, axis: 'y', pos: [4.8, 2.96, 1.3], rotY: -0.7, base: 2.96 },
  { key: 'mug',     url: 'assets/models/coffeeMug.glb',  size: 0.45, axis: 'y', pos: [0.1, 2.96, 1.9], rotY: 0.4, base: 2.96 },
  { key: 'soldier', url: 'assets/models/Soldier.glb',    size: 5.7, axis: 'y', pos: [4.0, 0, 2.9], rotY: -1.95, base: 0, char: true },
  { key: 'xbot',    url: 'assets/models/Xbot.glb',       size: 5.7, axis: 'y', pos: [-4.6, 0, 3.8], rotY: 2.35, base: 0, char: true },
];
let assetsLoaded = 0;

function loadAssets() {
  return Promise.all(ASSETS.map((a) => new Promise((resolve) => {
    loader.load(a.url, (gltf) => {
      const obj = gltf.scene;
      const b = new THREE.Box3().setFromObject(obj);
      const s = b.getSize(new THREE.Vector3());
      const scale = a.size / Math.max(s[a.axis], 0.001);
      obj.scale.setScalar(scale);
      obj.traverse((o) => { if (o.isMesh) { o.castShadow = true; o.receiveShadow = true; } });
      const b2 = new THREE.Box3().setFromObject(obj);
      const c = b2.getCenter(new THREE.Vector3());
      obj.position.set(a.pos[0] - c.x, a.base - b2.min.y, a.pos[2] - c.z);
      obj.rotation.y = a.rotY || 0;
      scene.add(obj);
      if (gltf.animations && gltf.animations.length) {
        const clip = gltf.animations.find((x) => /idle/i.test(x.name)) || gltf.animations[0];
        const mixer = new THREE.AnimationMixer(obj);
        mixer.clipAction(clip).play();
        mixers.push(mixer);
      }
      assetsLoaded++;
      setProgress(assetsLoaded / ASSETS.length);
      resolve();
    }, undefined, () => { assetsLoaded++; setProgress(assetsLoaded / ASSETS.length); resolve(); });
  })));
}
function setProgress(p) {
  $('#loadBar').style.width = Math.round(p * 100) + '%';
  $('#loadText').textContent = `Загрузка 3D-моделей... ${Math.round(p * 100)}%`;
}

// ---------------- игровой цикл ----------------
function animate() {
  requestAnimationFrame(animate);
  const dt = Math.min(clock.getDelta(), 0.05);
  const t = clock.elapsedTime;
  const now = performance.now();

  // FPS счётчик
  hudFrames++;
  if (now - hudTime >= 1000) {
    state.deviceFps = Math.round((hudFrames * 1000) / (now - hudTime));
    hudFrames = 0; hudTime = now;
    $('#fpsChip').textContent = `🖥 ${state.deviceFps} FPS`;
  }
  if (benchStart) benchFrames++;

  // вентиляторы: скорость зависит от нагрузки GPU в выбранной игре
  const res = state.results[state.uiGame];
  const load = res ? res.gpuLoad : 30;
  const speedMul = (now < state.testUntil ? 3 : 1) * (0.4 + load / 100 * 1.6);
  for (const f of fans) {
    f.group.rotation.z += dt * f.speed * speedMul;
    f.glow.emissiveIntensity = 1.2 + (load / 100) * 1.8 + Math.sin(t * 6) * 0.2;
  }
  // RGB памяти
  if (ramStrips.length) {
    const hue = (t * 0.12) % 1;
    const col = new THREE.Color().setHSL(hue, 1, 0.55);
    for (const m of ramStrips) { m.emissive.copy(col); m.color.copy(col); }
  }
  // пылинки
  if (dust) {
    const p = dust.geometry.attributes.position;
    for (let i = 0; i < p.count; i++) {
      let y = p.getY(i) + dt * 0.18;
      if (y > 9) y = 0.1;
      p.setY(i, y);
      p.setX(i, p.getX(i) + Math.sin(t * 0.6 + i) * dt * 0.06);
    }
    p.needsUpdate = true;
  }
  // стресс-тест: облако кубов
  if (stressMesh) {
    const dm = new THREE.Object3D();
    stressMesh.userData.seed.forEach((s, i) => {
      const a = s.a + t * s.sp * (now < state.testUntil ? 3 : 1);
      dm.position.set(Math.cos(a) * s.r, s.y + Math.sin(t * 1.3 + s.ph) * 0.5, Math.sin(a) * s.r + 1);
      dm.rotation.set(t + i, t * 1.3, i);
      dm.updateMatrix();
      stressMesh.setMatrixAt(i, dm.matrix);
    });
    stressMesh.instanceMatrix.needsUpdate = true;
  }
  // анимация установки деталей — деталь опускается сверху
  for (let i = animFly.length - 1; i >= 0; i--) {
    const a = animFly[i];
    a.t += dt * 1.5;
    const e = 1 - Math.pow(1 - Math.min(a.t, 1), 3);
    a.grp.position.y = (1 - e) * 2.8;
    a.grp.rotation.y = (1 - e) * 0.35;
    if (a.t >= 1) {
      a.grp.position.y = 0; a.grp.rotation.y = 0;
      animFly.splice(i, 1);
      sfx.click();
    }
  }

  mixers.forEach((m) => m.update(dt));
  tickCam();
  controls.update();
  renderer.render(scene, camera);

  // перерисовка монитора 2 раза в секунду
  if (now - lastMonitorDraw > 500) { lastMonitorDraw = now; drawMonitor(); }
  // гул вентиляторов
  if (humGain && actx) {
    const target = state.sound && state.build.gpu ? 0.015 + (load / 100) * 0.05 : 0;
    humGain.gain.setTargetAtTime(target, actx.currentTime, 0.4);
  }
  // завершение стресс-теста
  if (state.testUntil && now >= state.testUntil && benchStart) {
    const secs = (now - benchStart) / 1000;
    state.bench = Math.max(1, Math.round(benchFrames / secs));
    benchStart = 0; state.testUntil = 0;
    stressOff();
    sfx.success();
    toast(`🔥 Стресс-тест 3D-сцены: ${state.bench} FPS на этом устройстве`, 'ok');
    renderTests();
  }
}

// ---------------- UI: каталог ----------------
let curCat = CATALOG[0].id;
function renderCatalog() {
  const tabs = $('#catTabs');
  tabs.innerHTML = CATALOG.map((c) =>
    `<button class="cat-tab ${c.id === curCat ? 'active' : ''}" data-cat="${c.id}">${c.icon} ${c.title}</button>`
  ).join('');
  tabs.querySelectorAll('.cat-tab').forEach((b) =>
    b.addEventListener('click', () => { curCat = b.dataset.cat; sfx.click(); renderCatalog(); })
  );
  const cat = CATALOG.find((c) => c.id === curCat);
  const tier = (s) => s >= 85 ? ['ФЛАГМАН', 't4'] : s >= 55 ? ['МОЩНЫЙ', 't3'] : s >= 25 ? ['СРЕДНИЙ', 't2'] : ['БЮДЖЕТНЫЙ', 't1'];
  $('#catList').innerHTML = cat.list.map((p) => {
    const installed = state.build[cat.slot] && state.build[cat.slot].id === p.id;
    const extra = cat.id === 'gpu' ? ` · ${p.year}` : cat.id === 'cpu' ? ` · ${p.year}` : '';
    const badge = (cat.id === 'cpu' || cat.id === 'gpu') ? tier(p.score) : null;
    return `
    <div class="part-card ${installed ? 'installed' : ''}">
      <div class="part-head"><span class="part-name">${p.name}</span>
        ${badge ? `<span class="tier ${badge[1]}">${badge[0]}</span>` : ''}
        ${installed ? '<span class="tick">✓</span>' : ''}
      </div>
      <div class="part-specs">${cat.key(p)}${extra}</div>
      <div class="part-note">${p.note || ''}</div>
      <button class="btn-install" data-id="${p.id}">${installed ? 'Установлено' : '💰 Установить (бесплатно)'}</button>
    </div>`;
  }).join('');
  $('#catList').querySelectorAll('.btn-install').forEach((b) =>
    b.addEventListener('click', () => installPart(cat.slot, cat.list.find((p) => p.id === b.dataset.id)))
  );
}

function installPart(slot, part) {
  // физическая несовместимость — деталь «не влезает»
  if (slot === 'cpu' && state.build.mobo && part.socket !== state.build.mobo.socket) {
    sfx.error();
    toast(`❌ ${part.name} не встанет в плату ${state.build.mobo.name} (сокет ${state.build.mobo.socket} ≠ ${part.socket})`, 'bad');
    return;
  }
  if (slot === 'mobo' && state.build.cpu && part.socket !== state.build.cpu.socket) {
    sfx.error();
    toast(`❌ Плата под ${part.socket} не подходит к ${state.build.cpu.name} (${state.build.cpu.socket})`, 'bad');
    return;
  }
  if (slot === 'ram' && state.build.mobo && part.type !== state.build.mobo.ramType) {
    sfx.error();
    toast(`❌ ${part.type} не влезет в плату с разъёмами ${state.build.mobo.ramType}`, 'bad');
    return;
  }
  if (slot === 'mobo' && state.build.ram && part.ramType !== state.build.ram.type) {
    sfx.error();
    toast(`❌ Память ${state.build.ram.type} несовместима с этой платой (${part.ramType})`, 'bad');
    return;
  }
  state.build[slot] = part;
  sfx.success();
  toast(`✅ Установлено: ${part.name}`, 'ok');
  recalc();
  rebuildPC(slot);
  renderCatalog();
  renderBuild();
  renderTests();
}

function removePart(slot) {
  state.build[slot] = null;
  sfx.click();
  recalc();
  rebuildPC(null);
  renderCatalog();
  renderBuild();
  renderTests();
}

// ---------------- UI: сборка и совместимость ----------------
function recalc() {
  state.results = {};
  const B = state.build;
  for (const game of GAMES) {
    state.results[game.id] = (B.cpu && B.gpu) ? calcFps(game, state.preset, B.cpu, B.gpu, B.ram, B.ssd) : null;
  }
}

function renderBuild() {
  const B = state.build;
  const rows = CATALOG.map((c) => {
    const p = B[c.slot];
    return `
    <div class="slot-row">
      <span class="slot-ic">${c.icon}</span>
      <div class="slot-info">
        <div class="slot-cat">${c.title}</div>
        <div class="slot-part ${p ? '' : 'empty'}">${p ? p.name : '— пусто —'}</div>
      </div>
      ${p ? `<button class="slot-x" data-slot="${c.slot}">✕</button>` : ''}
    </div>`;
  }).join('');
  $('#slotList').innerHTML = rows;
  $('#slotList').querySelectorAll('.slot-x').forEach((b) =>
    b.addEventListener('click', () => removePart(b.dataset.slot))
  );

  const chk = checkBuild(B);
  state.lastErrors = chk.errors;
  const anyPart = Object.values(B).some(Boolean);
  let html = '';
  if (!anyPart) html = '<div class="compat ok">💡 Открой каталог и установи процессор, видеокарту, память, плату и блок питания</div>';
  if (chk.errors.length) html += chk.errors.map((e) => `<div class="compat bad">${e}</div>`).join('');
  if (chk.warnings.length) html += chk.warnings.map((e) => `<div class="compat warn">${e}</div>`).join('');
  if (anyPart && !chk.errors.length && !chk.warnings.length) html = '<div class="compat ok">✅ Сборка полностью совместима. Запускай тесты!</div>';
  if (chk.powerNeed) html += `<div class="compat info">⚡ Потребление системы: ~${chk.powerNeed} Вт · 💰 Стоимость: не имеет значения (∞)</div>`;
  $('#compatList').innerHTML = html;
}

// ---------------- UI: тесты FPS ----------------
function renderTests() {
  const chips = PRESETS.map((p) =>
    `<button class="chip ${p.id === state.preset.id ? 'active' : ''}" data-p="${p.id}">${p.name}</button>`
  ).join('');
  $('#presetChips').innerHTML = chips;
  $('#presetChips').querySelectorAll('.chip').forEach((b) =>
    b.addEventListener('click', () => {
      state.preset = PRESETS.find((p) => p.id === b.dataset.p);
      sfx.click(); recalc(); renderTests(); drawMonitor();
    })
  );

  const rows = GAMES.map((game) => {
    const r = state.results[game.id];
    const v = r ? verdictOf(r.fps) : null;
    const bn = r ? bottleneckOf(r.bottleneck) : null;
    const sel = game.id === state.uiGame ? 'sel' : '';
    return `
    <div class="game-row ${sel}" data-g="${game.id}">
      <div class="g-name">${game.icon} ${game.name}</div>
      <div class="g-fps ${v ? v.cls : 'na'}">${r ? r.fps : '—'}<small>FPS</small></div>
      <div class="g-info">
        <div class="g-verdict ${v ? v.cls : ''}">${v ? v.text : 'нет данных'}</div>
        <div class="g-sub">${r ? `1% low: ${r.low1} · ${bn.text}` : game.note}</div>
        ${r && r.vramFail ? `<div class="g-warn">⚠️ VRAM: нужно ${r.needVram} ГБ — текстуры душатся</div>` : ''}
      </div>
    </div>`;
  }).join('');
  $('#gameRows').innerHTML = rows;
  $('#gameRows').querySelectorAll('.game-row').forEach((el) =>
    el.addEventListener('click', () => {
      state.uiGame = el.dataset.g;
      sfx.click(); renderTests(); drawMonitor();
      // камера на монитор
      flyCam([3.6, 4.6, 3.4], [1.5, 4.6, 0.1]);
    })
  );
  $('#benchBtn').textContent = '🔥 ПРОГНАТЬ ТЕСТ В 3D';
  $('#benchInfo').textContent = state.bench
    ? `Последний замер демо-сцены: ${state.bench} FPS (реальная производительность устройства)`
    : 'Стресс-тест покажет реальный FPS этого телефона/ПК в 3D-сцене';
}

// ---------------- тест устройства ----------------
function runBench() {
  const chk = checkBuild(state.build);
  const now = performance.now();
  if (!state.build.cpu || !state.build.gpu) {
    sfx.error();
    toast('❌ Сначала установи процессор и видеокарту!', 'bad');
    return;
  }
  if (chk.errors.length) {
    sfx.error();
    state.lastErrors = chk.errors;
    state.bsodUntil = now + 3500;
    toast('💀 Синий экран! Система не запустится — исправь совместимость', 'bad');
    drawMonitor();
    return;
  }
  sfx.success();
  state.testUntil = now + 3000;
  benchStart = now; benchFrames = 0;
  stressOn();
  const game = GAMES.find((g) => g.id === state.uiGame);
  toast(`⏳ Тестируем ${game ? game.name : 'систему'}: 3 секунды нагрузки...`, 'ok');
  drawMonitor();
  renderTests();
}

// ---------------- камера ----------------
let camAnim = null;
function flyCam(pos, tgt) {
  camAnim = {
    p0: camera.position.clone(), p1: new THREE.Vector3(...pos),
    t0: controls.target.clone(), t1: new THREE.Vector3(...tgt),
    t: 0,
  };
}
const VIEWS = [
  { n: '🛋 Общий',   p: [7.5, 5.0, 9.5],   t: [-1.5, 3, 0.5] },
  { n: '🖥 Стол',    p: [4.6, 4.6, 5.6],   t: [1.5, 4.2, 0.3] },
  { n: '📦 Корпус',  p: [-3.6, 4.6, 5.0],  t: [-6.3, 3.4, 0.6] },
  { n: '🎮 Видео',   p: [-3.8, 3.4, 3.6],  t: [-6.4, 2.6, 0.85] },
  { n: '🧠 Проц',    p: [-4.0, 4.8, 2.6],  t: [-6.6, 3.6, 0.0] },
  { n: '🌍 Комната', p: [13, 7.5, 14],     t: [0, 3, 0] },
];
let viewIdx = 0;
function tickCam() {
  if (!camAnim) return;
  camAnim.t += 0.028;
  const e = 1 - Math.pow(1 - Math.min(camAnim.t, 1), 3);
  camera.position.lerpVectors(camAnim.p0, camAnim.p1, e);
  controls.target.lerpVectors(camAnim.t0, camAnim.t1, e);
  if (camAnim.t >= 1) camAnim = null;
}

// ---------------- тосты ----------------
let toastTimer = null;
function toast(msg, type) {
  const el = $('#toast');
  el.textContent = msg;
  el.className = 'show ' + (type || '');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.className = ''; }, 3200);
}

// ---------------- запуск ----------------
function bindUI() {
  $('#startBtn').addEventListener('click', () => {
    audioInit();
    if (actx && actx.state === 'suspended') actx.resume();
    $('#startOverlay').classList.add('hide');
    sfx.success();
  });
  $('#soundBtn').addEventListener('click', () => {
    state.sound = !state.sound;
    $('#soundBtn').textContent = state.sound ? '🔊' : '🔇';
  });
  $('#viewBtn').addEventListener('click', () => {
    viewIdx = (viewIdx + 1) % VIEWS.length;
    const v = VIEWS[viewIdx];
    flyCam(v.p, v.t);
    toast(`Камера: ${v.n}`, 'info');
  });
  $('#glassBtn').addEventListener('click', () => {
    state.glassOpen = !state.glassOpen;
    applyGlass();
    sfx.click();
    toast(state.glassOpen ? '🪟 Стекло установлено' : '🪟 Стекло снято', 'info');
  });
  $('#benchBtn').addEventListener('click', runBench);
  $('#catToggle').addEventListener('click', () => {
    $('#catalog').classList.toggle('open');
    $('#panel').classList.remove('open');
  });
  $('#panelToggle').addEventListener('click', () => {
    $('#panel').classList.toggle('open');
    $('#catalog').classList.remove('open');
  });
  // вкладки правой панели
  document.querySelectorAll('.ptab').forEach((b) =>
    b.addEventListener('click', () => {
      document.querySelectorAll('.ptab').forEach((x) => x.classList.remove('active'));
      b.classList.add('active');
      $('#tabBuild').style.display = b.dataset.t === 'build' ? 'block' : 'none';
      $('#tabTests').style.display = b.dataset.t === 'tests' ? 'block' : 'none';
      sfx.click();
    })
  );
}

async function boot() {
  try {
    initScene();
  } catch (e) {
    $('#loadText').textContent = 'Устройство не поддерживает WebGL 😢';
    console.error(e);
    return;
  }
  bindUI();
  renderCatalog();
  renderBuild();
  renderTests();
  animate();
  await loadAssets();
  $('#loadText').textContent = 'Готово!';
  $('#startOverlay').classList.remove('hidden');
  $('#startOverlay').style.display = 'flex';
  $('#loading').style.display = 'none';
}

boot();
