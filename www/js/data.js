// ============================================================
//  ПК МАСТЕР 3D — база реальных комплектующих (76 позиций)
//  Характеристики близки к настоящим (сокеты, TDP, VRAM, DDR3/4/5)
//  score — относительный балл производительности для модели FPS
// ============================================================

export const CPUS = [
  { id: 'g4560',     name: 'Intel Pentium G4560',        socket: 'LGA1151', cores: 2,  threads: 4,  boost: 3.5, tdp: 54,  score: 7,   year: 2017, note: 'Динозавр с барахолки' },
  { id: 'g6400',     name: 'Intel Pentium Gold G6400',   socket: 'LGA1200', cores: 2,  threads: 4,  boost: 4.0, tdp: 58,  score: 10,  year: 2020, note: 'Слабый, но живучий старт' },
  { id: 'i3-10100f', name: 'Intel Core i3-10100F',       socket: 'LGA1200', cores: 4,  threads: 8,  boost: 4.3, tdp: 65,  score: 24,  year: 2020, note: 'Хиты: Valorant, Dota 2' },
  { id: 'i5-10400f', name: 'Intel Core i5-10400F',       socket: 'LGA1200', cores: 6,  threads: 12, boost: 4.3, tdp: 65,  score: 38,  year: 2020, note: 'Народный рабочий конь' },
  { id: 'i3-12100f', name: 'Intel Core i3-12100F',       socket: 'LGA1700', cores: 4,  threads: 8,  boost: 4.3, tdp: 89,  score: 44,  year: 2022, note: 'Лучший бюджетный i3' },
  { id: 'i5-12400f', name: 'Intel Core i5-12400F',       socket: 'LGA1700', cores: 6,  threads: 12, boost: 4.4, tdp: 117, score: 58,  year: 2022, note: 'Лучший выбор для GTA 5 / CS 2' },
  { id: 'i5-13400f', name: 'Intel Core i5-13400F',       socket: 'LGA1700', cores: 10, threads: 16, boost: 4.6, tdp: 148, score: 66,  year: 2023, note: 'Е-ядра добавили мощи' },
  { id: 'i5-13600k', name: 'Intel Core i5-13600K',       socket: 'LGA1700', cores: 14, threads: 20, boost: 5.1, tdp: 181, score: 78,  year: 2022, note: 'Мощно для RP-проектов' },
  { id: 'i7-12700k', name: 'Intel Core i7-12700K',       socket: 'LGA1700', cores: 12, threads: 20, boost: 5.0, tdp: 190, score: 80,  year: 2021, note: 'Alder Lake для стримов' },
  { id: 'i7-14700k', name: 'Intel Core i7-14700K',       socket: 'LGA1700', cores: 20, threads: 28, boost: 5.6, tdp: 253, score: 90,  year: 2023, note: 'Стриминг + игры без компромиссов' },
  { id: 'i9-14900k', name: 'Intel Core i9-14900K',       socket: 'LGA1700', cores: 24, threads: 32, boost: 6.0, tdp: 253, score: 100, year: 2023, note: 'Флагман Intel. Горячий!' },
  { id: 'r3-3200g',  name: 'AMD Ryzen 3 3200G',          socket: 'AM4',     cores: 4,  threads: 4,  boost: 4.0, tdp: 65,  score: 12,  year: 2019, note: 'Встроенная графика Vega 8' },
  { id: 'r5-3600',   name: 'AMD Ryzen 5 3600',           socket: 'AM4',     cores: 6,  threads: 12, boost: 4.2, tdp: 65,  score: 40,  year: 2019, note: 'Легенда бюджетных сборок' },
  { id: 'r5-5600x',  name: 'AMD Ryzen 5 5600X',          socket: 'AM4',     cores: 6,  threads: 12, boost: 4.6, tdp: 65,  score: 60,  year: 2020, note: 'Отличный для CS 2' },
  { id: 'r7-5700x3d',name: 'AMD Ryzen 7 5700X3D',        socket: 'AM4',     cores: 8,  threads: 16, boost: 4.1, tdp: 105, score: 80,  year: 2024, note: '3D V-Cache — магия для GTA 5 RP' },
  { id: 'r7-7700x',  name: 'AMD Ryzen 7 7700X',          socket: 'AM5',     cores: 8,  threads: 16, boost: 5.4, tdp: 105, score: 84,  year: 2022, note: 'Zen 4 без кэша X3D' },
  { id: 'r7-7800x3d',name: 'AMD Ryzen 7 7800X3D',        socket: 'AM5',     cores: 8,  threads: 16, boost: 5.0, tdp: 120, score: 97,  year: 2023, note: 'Король игровых процессоров' },
  { id: 'r9-7950x3d',name: 'AMD Ryzen 9 7950X3D',        socket: 'AM5',     cores: 16, threads: 32, boost: 5.7, tdp: 170, score: 100, year: 2023, note: 'Абсолютный флагман AMD' },
];

export const GPUS = [
  { id: 'gt710',    name: 'NVIDIA GeForce GT 710',         vram: 2,  vramType: 'DDR3',   tdp: 19,  score: 4,   year: 2014, note: 'Видеокарта «для офиса»' },
  { id: 'gt1030',   name: 'NVIDIA GeForce GT 1030',        vram: 2,  vramType: 'GDDR5',  tdp: 30,  score: 8,   year: 2017, note: 'Чуть лучше офисной' },
  { id: 'gtx1050ti',name: 'NVIDIA GeForce GTX 1050 Ti',    vram: 4,  vramType: 'GDDR5',  tdp: 75,  score: 16,  year: 2016, note: 'Классика 2016 года' },
  { id: 'rx580',    name: 'AMD Radeon RX 580',             vram: 8,  vramType: 'GDDR5',  tdp: 185, score: 24,  year: 2017, note: 'Вечный боец вторички' },
  { id: 'gtx1660s', name: 'NVIDIA GeForce GTX 1660 SUPER', vram: 6,  vramType: 'GDDR6',  tdp: 125, score: 30,  year: 2019, note: '60 FPS в GTA 5 на высоких' },
  { id: 'gtx1080ti',name: 'NVIDIA GeForce GTX 1080 Ti',    vram: 11, vramType: 'GDDR5X', tdp: 250, score: 38,  year: 2017, note: 'Легенда Pascal. Жрет 250 Вт' },
  { id: 'rtx2060',  name: 'NVIDIA GeForce RTX 2060',       vram: 6,  vramType: 'GDDR6',  tdp: 160, score: 42,  year: 2019, note: 'Первый бюджетный RTX' },
  { id: 'rx6600',   name: 'AMD Radeon RX 6600',            vram: 8,  vramType: 'GDDR6',  tdp: 132, score: 45,  year: 2021, note: 'Энергоэффективный средняк' },
  { id: 'rtx3060',  name: 'NVIDIA GeForce RTX 3060',       vram: 12, vramType: 'GDDR6',  tdp: 170, score: 55,  year: 2021, note: '12 ГБ VRAM — запас впрок' },
  { id: 'arca770',  name: 'Intel Arc A770',                vram: 16, vramType: 'GDDR6',  tdp: 225, score: 52,  year: 2022, note: 'Первая серьёзная Intel' },
  { id: 'rtx4060',  name: 'NVIDIA GeForce RTX 4060',       vram: 8,  vramType: 'GDDR6',  tdp: 115, score: 66,  year: 2023, note: 'DLSS 3, холодная и тихая' },
  { id: 'rx6700xt', name: 'AMD Radeon RX 6700 XT',         vram: 12, vramType: 'GDDR6',  tdp: 230, score: 68,  year: 2021, note: '1440p без компромиссов' },
  { id: 'rx7600',   name: 'AMD Radeon RX 7600',            vram: 8,  vramType: 'GDDR6',  tdp: 165, score: 70,  year: 2023, note: 'Свежий середняк AMD' },
  { id: 'rtx4070s', name: 'NVIDIA GeForce RTX 4070 SUPER', vram: 12, vramType: 'GDDR6X', tdp: 220, score: 87,  year: 2024, note: 'Золотая середина 2024' },
  { id: 'rx7900xt', name: 'AMD Radeon RX 7900 XT',         vram: 20, vramType: 'GDDR6',  tdp: 315, score: 90,  year: 2022, note: 'Почти флагман' },
  { id: 'rx7900xtx',name: 'AMD Radeon RX 7900 XTX',        vram: 24, vramType: 'GDDR6',  tdp: 355, score: 94,  year: 2022, note: 'Ответ AMD флагманам' },
  { id: 'rtx4080s', name: 'NVIDIA GeForce RTX 4080 SUPER', vram: 16, vramType: 'GDDR6X', tdp: 320, score: 95,  year: 2024, note: '4K без слёз' },
  { id: 'rtx5090',  name: 'NVIDIA GeForce RTX 5090',       vram: 32, vramType: 'GDDR7',  tdp: 575, score: 100, year: 2025, note: 'Монстр. Требует 1200 Вт!' },
];

export const RAMS = [
  { id: 'ram8-ddr3',  name: 'Kingston 8 ГБ DDR3-1600',    type: 'DDR3', gb: 8,  sticks: 2, freq: 1600, mult: 0.85, note: 'Древняя. Только под старые сборки' },
  { id: 'ram8-2400',  name: 'Kingston 8 ГБ DDR4-2400',    type: 'DDR4', gb: 8,  sticks: 2, freq: 2400, mult: 0.92, note: 'Мало для современных игр' },
  { id: 'ram16-3200', name: 'Corsair 16 ГБ DDR4-3200',    type: 'DDR4', gb: 16, sticks: 2, freq: 3200, mult: 1.10, note: 'Золотой стандарт' },
  { id: 'ram32-3600', name: 'Crucial 32 ГБ DDR4-3600',    type: 'DDR4', gb: 32, sticks: 4, freq: 3600, mult: 1.12, note: 'Много и быстро (DDR4)' },
  { id: 'ram16-5600', name: 'G.Skill 16 ГБ DDR5-5600',    type: 'DDR5', gb: 16, sticks: 2, freq: 5600, mult: 1.15, note: 'Быстрая DDR5' },
  { id: 'ram24-6000', name: 'Kingston 24 ГБ DDR5-6000',   type: 'DDR5', gb: 24, sticks: 2, freq: 6000, mult: 1.18, note: '2×12 ГБ — свежий стандарт' },
  { id: 'ram32-6000', name: 'Kingston 32 ГБ DDR5-6000',   type: 'DDR5', gb: 32, sticks: 2, freq: 6000, mult: 1.20, note: 'Идеал для игр 2025+' },
  { id: 'ram64-6400', name: 'Corsair 64 ГБ DDR5-6400',    type: 'DDR5', gb: 64, sticks: 4, freq: 6400, mult: 1.25, note: 'Для стримов, рендера и серверов RP' },
];

export const STORAGES = [
  { id: 'hdd1tb',   name: 'Seagate Barracuda 1 ТБ (HDD)',    type: 'hdd',  gb: 1024, mult: 0.85, note: 'Долгие загрузки, статтеры в GTA 5' },
  { id: 'hdd4tb',   name: 'WD Blue 4 ТБ (HDD)',              type: 'hdd',  gb: 4096, mult: 0.87, note: 'Много места, медленно' },
  { id: 'ssd480',   name: 'Crucial SATA SSD 480 ГБ',         type: 'sata', gb: 480,  mult: 1.00, note: 'Windows грузится за 15 сек' },
  { id: 'ssd1tb',   name: 'Samsung SATA SSD 1 ТБ',           type: 'sata', gb: 1024, mult: 1.02, note: 'Тот же SATA, но объёмнее' },
  { id: 'nvme1tb',  name: 'Samsung NVMe 1 ТБ (Gen3)',        type: 'nvme', gb: 1024, mult: 1.12, note: 'Быстрые загрузки карт RP' },
  { id: 'nvme2tb',  name: 'WD Black NVMe 2 ТБ (Gen4)',       type: 'nvme', gb: 2048, mult: 1.25, note: 'Молниеносно. 7000 МБ/с' },
  { id: 'nvme5-2tb',name: 'Crucial NVMe 2 ТБ (Gen5)',        type: 'nvme', gb: 2048, mult: 1.30, note: '14000 МБ/с. Космос' },
];

export const MOBOs = [
  { id: 'h310m',  name: 'ASRock H310M (LGA1200)',   socket: 'LGA1200', ramType: 'DDR4', note: 'Бюджетная для i3/i5' },
  { id: 'b460',   name: 'MSI B460 (LGA1200)',       socket: 'LGA1200', ramType: 'DDR4', note: 'Надёжная база 10-го поколения' },
  { id: 'z490',   name: 'ASUS Z490 (LGA1200)',      socket: 'LGA1200', ramType: 'DDR4', note: 'Топ платформы 1200' },
  { id: 'h610m',  name: 'Gigabyte H610M (LGA1700)', socket: 'LGA1700', ramType: 'DDR4', note: 'Вход в платформу Intel 12+' },
  { id: 'b760',   name: 'MSI B760 (LGA1700)',       socket: 'LGA1700', ramType: 'DDR5', note: 'Оптимум для i5/i7' },
  { id: 'z690',   name: 'MSI Z690 (LGA1700)',       socket: 'LGA1700', ramType: 'DDR5', note: 'Разгон 12-го поколения' },
  { id: 'z790',   name: 'ASUS Z790 (LGA1700)',      socket: 'LGA1700', ramType: 'DDR5', note: 'Разгон i9. Максимум' },
  { id: 'a320m',  name: 'ASRock A320M (AM4)',       socket: 'AM4',     ramType: 'DDR4', note: 'Самая дешёвая AM4' },
  { id: 'b450',   name: 'MSI B450 (AM4)',           socket: 'AM4',     ramType: 'DDR4', note: 'Народный выбор под Ryzen' },
  { id: 'b550',   name: 'Gigabyte B550 (AM4)',      socket: 'AM4',     ramType: 'DDR4', note: 'PCIe 4.0 для RX/Radeon' },
  { id: 'x570',   name: 'ASUS X570 (AM4)',          socket: 'AM4',     ramType: 'DDR4', note: 'Флагман AM4 с PCIe 4.0' },
  { id: 'a620m',  name: 'Gigabyte A620M (AM5)',     socket: 'AM5',     ramType: 'DDR5', note: 'Дешёвый вход в AM5' },
  { id: 'b650',   name: 'MSI B650 (AM5)',           socket: 'AM5',     ramType: 'DDR5', note: 'Современная платформа AMD' },
  { id: 'x670e',  name: 'ASUS X670E (AM5)',         socket: 'AM5',     ramType: 'DDR5', note: 'Топ под 7950X3D' },
];

export const PSUS = [
  { id: 'psu400',  name: 'Блок питания 400W',           watts: 400,  cert: '—',            note: 'Только для офисных сборок' },
  { id: 'psu450',  name: 'Блок питания 450W Bronze',    watts: 450,  cert: '80+ Bronze',   note: 'GTX 1050 Ti потянет' },
  { id: 'psu550',  name: 'Блок питания 550W Bronze',    watts: 550,  cert: '80+ Bronze',   note: 'Для средних сборок' },
  { id: 'psu650',  name: 'Блок питания 650W Gold',      watts: 650,  cert: '80+ Gold',     note: 'Хватит на RTX 3060' },
  { id: 'psu750',  name: 'Блок питания 750W Gold',      watts: 750,  cert: '80+ Gold',     note: 'Универсальный вариант' },
  { id: 'psu850',  name: 'Блок питания 850W Gold',      watts: 850,  cert: '80+ Gold',     note: 'Под RTX 4070S / 4080S' },
  { id: 'psu1000', name: 'Блок питания 1000W Gold',     watts: 1000, cert: '80+ Gold',     note: 'Под флагманы NVIDIA' },
  { id: 'psu1200', name: 'Блок питания 1200W Platinum', watts: 1200, cert: '80+ Platinum', note: 'RTX 5090 + i9 без стресса' },
  { id: 'psu1600', name: 'Блок питания 1600W Titanium', watts: 1600, cert: '80+ Titanium', note: 'Запас на всё и майнинг' },
];

// ---------- Игры для тестов FPS ----------
export const GAMES = [
  { id: 'gtav',    name: 'GTA 5',        icon: '🚗', k: 1.7,  b: 10, cpuW: 0.42, vram: { low: 2, medium: 3, high: 4.5, veryhigh: 7 },  note: 'Онлайн-режим, текстуры Very High' },
  { id: 'gtavi',   name: 'GTA VI (демо)',icon: '🌴', k: 0.65, b: 0,  cpuW: 0.45, vram: { low: 2, medium: 4, high: 8,   veryhigh: 16 }, note: 'Ранняя сборка — оптимизация не финальная!' },
  { id: 'cs2',     name: 'CS 2',         icon: '💥', k: 2.6,  b: 6,  cpuW: 0.62, vram: { low: 2, medium: 2, high: 3,   veryhigh: 4 },  note: 'Соревновательный — важен 1% low' },
  { id: 'gtrp',    name: 'GreenTech RP', icon: '🏭', k: 1.2,  b: 8,  cpuW: 0.50, vram: { low: 2, medium: 4, high: 6,   veryhigh: 8 },  note: 'GMod-реп с сотней аддонов' },
  { id: 'rmrp',    name: 'RMRP',         icon: '🏙️', k: 1.1,  b: 8,  cpuW: 0.52, vram: { low: 3, medium: 4, high: 6,   veryhigh: 10 }, note: 'Тяжёлые кастомные текстуры Ray-MD' },
];

export const PRESETS = [
  { id: 'low',      name: 'Низкие',   f: 0.50, g: 0.45, c: 0.72 },
  { id: 'medium',   name: 'Средние',  f: 0.80, g: 0.72, c: 0.85 },
  { id: 'high',     name: 'Высокие',  f: 1.00, g: 1.00, c: 1.00 },
  { id: 'veryhigh', name: 'Максимум', f: 1.15, g: 1.06, c: 1.08 },
];

// ---------- Модель расчёта FPS ----------
export function calcFps(game, preset, cpu, gpu, ram, ssd) {
  const ramX = ram ? ram.mult : 0.9;
  const ssdX = ssd ? ssd.mult : 0.9;
  const g = gpu.score * preset.g;
  const c = cpu.score * preset.c;
  const needVram = game.vram[preset.id];
  let gEff = g;
  const vramFail = gpu.vram < needVram;
  if (vramFail) gEff = g * 0.6; // не хватает видеопамяти — текстуры душатся
  const sum = (1 - game.cpuW) * gEff + game.cpuW * c;
  // FPS пропорционален мощности сборки: вес GPU/CPU + база движка + пресет графики
  let fps = game.k * (sum + game.b) * preset.f * ramX * ssdX;
  // физический потолок железа: слабая карта/проц не могут дать бесконечный FPS
  fps = Math.min(fps, gpu.score * 5.5, cpu.score * 6);
  fps = Math.max(2, Math.min(Math.round(fps), 1000));
  // 1% low — просадки
  const stutter = Math.max(0.32, Math.min(0.35 + cpu.score * 0.005 + gpu.score * 0.002 + (ssd && ssd.type === 'nvme' ? 0.05 : 0), 0.9));
  const low1 = Math.max(1, Math.round(fps * stutter));
  const cpuShare = (game.cpuW * c) / Math.max(sum, 0.01);
  let bottleneck = 'bal';
  if (cpuShare > 0.55) bottleneck = 'cpu';
  else if (cpuShare < 0.40) bottleneck = 'gpu';
  const cpuLoad = Math.round(Math.min(99, Math.max(22, cpuShare * 100 + fps * 0.06)));
  const gpuLoad = Math.round(Math.min(99, Math.max(25, (1 - cpuShare) * 100 - fps * 0.03)));
  return { fps, low1, bottleneck, vramFail, needVram, cpuLoad, gpuLoad };
}

export function verdictOf(fps) {
  if (fps >= 144) return { text: 'КИБЕРСПОРТ', cls: 'ok' };
  if (fps >= 60)  return { text: 'ОТЛИЧНО',    cls: 'ok' };
  if (fps >= 40)  return { text: 'ИГРАБЕЛЬНО', cls: 'mid' };
  if (fps >= 25)  return { text: 'НИЗКИЙ FPS', cls: 'mid' };
  return { text: 'СЛАЙДШОУ', cls: 'bad' };
}

export function bottleneckOf(b) {
  if (b === 'cpu') return { text: '🍎 Проц тормозит', cls: 'cpu' };
  if (b === 'gpu') return { text: '🎮 Видюха тормозит', cls: 'gpu' };
  return { text: '⚖️ Баланс', cls: 'bal' };
}

// Проверка совместимости сборки
export function checkBuild(build) {
  const errors = [], warnings = [];
  const { cpu, gpu, ram, ssd, mobo, psu } = build;
  if (cpu && mobo && cpu.socket !== mobo.socket)
    errors.push(`❌ Процессор не встанет: сокет ${cpu.socket} ≠ ${mobo.socket} у платы`);
  if (ram && mobo && ram.type !== mobo.ramType)
    errors.push(`❌ Память ${ram.type} несовместима с платой (${mobo.ramType})`);
  if (cpu && gpu && psu) {
    const need = Math.round((cpu.tdp + gpu.tdp + 80) * 1.18);
    if (psu.watts < need)
      errors.push(`❌ Блок питания слабый: нужно ~${need} Вт, у тебя ${psu.watts} Вт`);
    else if (psu.watts < need * 1.3)
      warnings.push(`⚡ Запас БП впритык: рекомендуется ~${need} Вт+`);
  }
  if (ram && ram.gb < 8 && gpu && gpu.score > 20)
    warnings.push('⚠️ Мало ОЗУ: современным играм нужно 8–16 ГБ');
  if (ssd && ssd.type === 'hdd' && gpu && gpu.score > 40)
    warnings.push('🐌 HDD будет тормозить загрузки — бери SSD');
  if (cpu && cpu.score < 25 && gpu && gpu.score > 60)
    warnings.push('🍎 Слабый процессор задушит мощную видеокарту');
  if (gpu && gpu.vram < 6 && gpu.score > 50)
    warnings.push('🎮 Мало VRAM для текстур на Максимум');
  return { errors, warnings, powerNeed: cpu && gpu ? Math.round(cpu.tdp + gpu.tdp + 80) : null };
}

// ================= ЗАКАЗЫ КЛИЕНТОВ =================
const ORD_POOL_RAM = [8, 16, 16, 24, 32];
const ORD_FPS_BASE = [30, 60, 100, 144];
const CPU_BRANDS = ['Intel', 'AMD'];
const GPU_BRANDS = ['NVIDIA', 'AMD'];

function pick(arr) { return arr[Math.floor(Math.random() * arr.length)]; }

export function makeOrder(reputation) {
  const tier = Math.min(3, Math.floor(reputation / 2) + (Math.random() < 0.25 ? 1 : 0));
  const game = pick(GAMES);
  const preset = PRESETS[Math.min(3, tier + (Math.random() < 0.2 ? 1 : 0))];
  const minFps = Math.min(240, ORD_FPS_BASE[tier] + Math.floor(Math.random() * 16));
  const ramGb = pick(ORD_POOL_RAM.slice(tier));
  const order = {
    id: Date.now() + '' + Math.floor(Math.random() * 999),
    tier,
    game,
    preset,
    minFps,
    ramGb,
    cpuBrand: Math.random() < 0.35 ? pick(CPU_BRANDS) : null,
    gpuBrand: Math.random() < 0.35 ? pick(GPU_BRANDS) : null,
    psuMin: null,
    done: false,
  };
  // требование по БП появляется со 2-го уровня
  if (tier >= 1) order.psuMin = pick([550, 650, 750, 850]);
  return order;
}

export function orderDesc(o) {
  const parts = [];
  parts.push(`${o.game.icon} <b>${o.game.name}</b> — ${o.preset.name} графика`);
  parts.push(`🎯 <b>${o.minFps} FPS</b> минимум (1% low не ниже ${Math.round(o.minFps * 0.4)})`);
  parts.push(`🧬 ОЗУ не меньше <b>${o.ramGb} ГБ</b>`);
  if (o.cpuBrand) parts.push(`🍎 Процессор только <b>${o.cpuBrand}</b>`);
  if (o.gpuBrand) parts.push(`🎮 Видеокарта только <b>${o.gpuBrand}</b>`);
  if (o.psuMin) parts.push(`⚡ БП от <b>${o.psuMin} Вт</b>`);
  return parts.map((p) => `<div class="ord-line">${p}</div>`).join('');
}

export function checkOrder(order, build, results) {
  const fails = [];
  const { cpu, gpu, ram, psu } = build;
  const chk = checkBuild(build);
  if (chk.errors.length) fails.push('💥 Сборка не запустится: ' + chk.errors[0].replace('❌ ', ''));
  if (!cpu) fails.push('🧠 Не установлен процессор');
  if (!gpu) fails.push('🎮 Не установлена видеокарта');
  if (!ram) fails.push('🧬 Не установлена оперативная память');
  if (!psu) fails.push('⚡ Не установлен блок питания');
  if (cpu && order.cpuBrand && !(cpu.name.includes(order.cpuBrand)))
    fails.push(`🍎 Заказчик хочет процессор ${order.cpuBrand}, а стоит ${cpu.name}`);
  if (gpu && order.gpuBrand) {
    const isNv = gpu.name.includes('NVIDIA');
    const ok = order.gpuBrand === 'NVIDIA' ? isNv : !isNv;
    if (!ok) fails.push(`🎮 Заказчик хочет видеокарту ${order.gpuBrand}, а стоит ${gpu.name}`);
  }
  if (ram && ram.gb < order.ramGb)
    fails.push(`🧬 ОЗУ не хватает: ${ram.gb} ГБ, а нужно ${order.ramGb} ГБ`);
  if (psu && order.psuMin && psu.watts < order.psuMin)
    fails.push(`⚡ БП слабее нужного: ${psu.watts} Вт < ${order.psuMin} Вт`);
  const r = results[order.game.id];
  if (!r && cpu && gpu) fails.push('Выбери игру и проверь FPS');
  if (r && r.fps < order.minFps)
    fails.push(`📉 FPS ${r.fps} < ${order.minFps} — апгрейд железо! (${order.preset.name} в ${order.game.name})`);
  if (r && r.low1 < Math.round(order.minFps * 0.4))
    fails.push(`📉 1% low: ${r.low1} — просадки. Нужен мощнее CPU или SSD`);
  return { ok: fails.length === 0, fails };
}

export const CATALOG = [
  { id: 'cpu',  icon: '🧠', title: 'Процессоры',   list: CPUS,     slot: 'cpu',  key: (p) => `${p.cores} ядер / ${p.threads} потоков · ${p.boost} ГГц · ${p.socket} · TDP ${p.tdp} Вт` },
  { id: 'gpu',  icon: '🎮', title: 'Видеокарты',   list: GPUS,     slot: 'gpu',  key: (p) => `${p.vram} ГБ ${p.vramType} · ${p.tdp} Вт` },
  { id: 'ram',  icon: '🧬', title: 'Оперативка',   list: RAMS,     slot: 'ram',  key: (p) => `${p.type} · ${p.gb} ГБ (${p.sticks}×${p.gb / p.sticks}) · ${p.freq} МГц` },
  { id: 'ssd',  icon: '💾', title: 'Накопители',   list: STORAGES, slot: 'ssd',  key: (p) => `${p.gb >= 1024 ? (p.gb / 1024) + ' ТБ' : p.gb + ' ГБ'}` },
  { id: 'mobo', icon: '🔌', title: 'Мат. платы',   list: MOBOs,    slot: 'mobo', key: (p) => `Сокет ${p.socket} · ${p.ramType}` },
  { id: 'psu',  icon: '⚡', title: 'Блоки питания',list: PSUS,     slot: 'psu',  key: (p) => `${p.watts} Вт · ${p.cert}` },
];
