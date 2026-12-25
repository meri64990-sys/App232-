// ============================================================
//  ПК МАСТЕР 3D — база реальных комплектующих (208 позиций!)
//  Характеристики близки к настоящим (сокеты, TDP, VRAM, DDR3/4/5)
//  score — относительный балл производительности для модели FPS
// ============================================================

const slug = (s, i) => s.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '').slice(0, 28) + '-' + i;

function mkCpu(list) {
  return list.map((a, i) => ({
    id: slug(a[0], i), name: a[0], socket: a[1], cores: a[2], threads: a[3],
    boost: a[4], tdp: a[5], score: a[6], year: a[7], note: a[8] || '',
  }));
}

function gpuNote(score) {
  if (score >= 90) return 'Флагман. Тянет всё в 4K';
  if (score >= 70) return 'Высокий класс. 1440p/4K';
  if (score >= 45) return 'Средний класс. 1080p в комфорте';
  if (score >= 20) return 'Бюджетный рабочий вариант';
  return 'Офисный уровень';
}
function mkGpu(list) {
  return list.map((a, i) => ({
    id: slug(a[0], i), name: a[0], vram: a[1], vramType: a[2], tdp: a[3],
    score: a[4], year: a[5], note: a[6] || gpuNote(a[4]),
  }));
}

function mkRam(list) {
  return list.map((a, i) => ({
    id: slug(a[0], i), name: a[0], type: a[1], gb: a[2], sticks: a[3],
    freq: a[4], mult: a[5], note: a[6] || '',
  }));
}

function mkSsd(list) {
  return list.map((a, i) => ({
    id: slug(a[0], i), name: a[0], type: a[1], gb: a[2], mult: a[3], note: a[4] || '',
  }));
}

function mkMobo(list) {
  return list.map((a, i) => ({
    id: slug(a[0], i), name: a[0], socket: a[1], ramType: a[2], note: a[3] || '',
  }));
}

function mkPsu(list) {
  return list.map((a, i) => ({
    id: slug(a[0], i), name: a[0], watts: a[1], cert: a[2], note: a[3] || '',
  }));
}

// ================= ПРОЦЕССОРЫ (54) =================
export const CPUS = mkCpu([
  // LGA1151
  ['Intel Pentium G4560', 'LGA1151', 2, 4, 3.5, 54, 7, 2017, 'Динозавр с барахолки'],
  ['Intel Core i3-8100', 'LGA1151', 4, 4, 3.6, 65, 18, 2017],
  ['Intel Core i5-8400', 'LGA1151', 6, 6, 4.0, 65, 28, 2017],
  ['Intel Core i7-7700K', 'LGA1151', 4, 8, 4.5, 91, 38, 2017, 'Легенда разгона Kaby Lake'],
  ['Intel Core i7-8700K', 'LGA1151', 6, 12, 4.7, 95, 40, 2017],
  ['Intel Core i3-9100F', 'LGA1151', 4, 4, 4.2, 65, 20, 2019],
  ['Intel Core i5-9400F', 'LGA1151', 6, 6, 4.1, 65, 30, 2019],
  ['Intel Core i7-9700K', 'LGA1151', 8, 8, 4.9, 95, 42, 2019],
  ['Intel Core i9-9900K', 'LGA1151', 8, 16, 5.0, 95, 48, 2018, 'Флагман Coffee Lake'],
  // LGA1200
  ['Intel Pentium Gold G6400', 'LGA1200', 2, 4, 4.0, 58, 10, 2020, 'Слабый, но живучий старт'],
  ['Intel Core i3-10100F', 'LGA1200', 4, 8, 4.3, 65, 24, 2020, 'Хиты: Valorant, Dota 2'],
  ['Intel Core i5-10400F', 'LGA1200', 6, 12, 4.3, 65, 38, 2020, 'Народный рабочий конь'],
  ['Intel Core i5-10600K', 'LGA1200', 6, 12, 4.8, 125, 46, 2020],
  ['Intel Core i7-10700K', 'LGA1200', 8, 16, 5.1, 125, 52, 2020],
  ['Intel Core i9-10900K', 'LGA1200', 10, 20, 5.3, 125, 58, 2020],
  ['Intel Core i5-11400F', 'LGA1200', 6, 12, 4.4, 65, 48, 2021, 'PCIe 4.0 дешевле всех'],
  ['Intel Core i9-11900K', 'LGA1200', 8, 16, 5.3, 125, 60, 2021],
  // LGA1700
  ['Intel Core i3-12100F', 'LGA1700', 4, 8, 4.3, 89, 44, 2022, 'Лучший бюджетный i3'],
  ['Intel Core i5-12400F', 'LGA1700', 6, 12, 4.4, 117, 58, 2022, 'Лучший выбор для GTA 5 / CS 2'],
  ['Intel Core i5-12600K', 'LGA1700', 10, 16, 4.9, 150, 70, 2021],
  ['Intel Core i5-13400F', 'LGA1700', 10, 16, 4.6, 148, 66, 2023, 'Е-ядра добавили мощи'],
  ['Intel Core i5-13600K', 'LGA1700', 14, 20, 5.1, 181, 78, 2022, 'Мощно для RP-проектов'],
  ['Intel Core i5-14600K', 'LGA1700', 14, 20, 5.3, 181, 82, 2023],
  ['Intel Core i7-12700K', 'LGA1700', 12, 20, 5.0, 190, 80, 2021, 'Alder Lake для стримов'],
  ['Intel Core i7-13700K', 'LGA1700', 16, 24, 5.4, 253, 86, 2022],
  ['Intel Core i7-14700K', 'LGA1700', 20, 28, 5.6, 253, 90, 2023, 'Стриминг без компромиссов'],
  ['Intel Core i9-13900K', 'LGA1700', 24, 32, 5.4, 253, 97, 2022, 'Горячая печка Raptor Lake'],
  ['Intel Core i9-14900K', 'LGA1700', 24, 32, 6.0, 253, 100, 2023, 'Флагман Intel. Горячий!'],
  ['Intel Core i9-14900KS', 'LGA1700', 24, 32, 6.2, 253, 100, 2024, 'Самый быстрый Intel. 6.2 ГГц!'],
  // AM4
  ['AMD Ryzen 3 3200G', 'AM4', 4, 4, 4.0, 65, 12, 2019, 'Встроенная графика Vega 8'],
  ['AMD Ryzen 5 3400G', 'AM4', 4, 8, 4.2, 65, 16, 2019, 'Vega 11 — игровой iGPU'],
  ['AMD Ryzen 5 3600', 'AM4', 6, 12, 4.2, 65, 40, 2019, 'Легенда бюджетных сборок'],
  ['AMD Ryzen 7 3700X', 'AM4', 8, 16, 4.4, 65, 46, 2019],
  ['AMD Ryzen 9 3900X', 'AM4', 12, 24, 4.6, 105, 52, 2019],
  ['AMD Ryzen 9 3950X', 'AM4', 16, 32, 4.7, 105, 56, 2019, '16 ядер для рендера'],
  ['AMD Ryzen 5 5600', 'AM4', 6, 12, 4.4, 65, 52, 2022],
  ['AMD Ryzen 5 5600X', 'AM4', 6, 12, 4.6, 65, 60, 2020, 'Отличный для CS 2'],
  ['AMD Ryzen 7 5700X', 'AM4', 8, 16, 4.6, 65, 64, 2022],
  ['AMD Ryzen 7 5700X3D', 'AM4', 8, 16, 4.1, 105, 80, 2024, '3D V-Cache — магия GTA 5 RP'],
  ['AMD Ryzen 7 5800X', 'AM4', 8, 16, 4.7, 105, 66, 2020],
  ['AMD Ryzen 7 5800X3D', 'AM4', 8, 16, 4.5, 105, 84, 2022, 'Первый V-Cache. KING AM4'],
  ['AMD Ryzen 9 5900X', 'AM4', 12, 24, 4.8, 105, 72, 2020],
  ['AMD Ryzen 9 5950X', 'AM4', 16, 32, 4.9, 105, 78, 2020],
  // AM5
  ['AMD Ryzen 5 7600', 'AM5', 6, 12, 5.1, 65, 68, 2023],
  ['AMD Ryzen 7 7700', 'AM5', 8, 16, 5.3, 65, 76, 2023],
  ['AMD Ryzen 7 7700X', 'AM5', 8, 16, 5.4, 105, 80, 2022, 'Zen 4 без кэша X3D'],
  ['AMD Ryzen 7 7800X3D', 'AM5', 8, 16, 5.0, 120, 97, 2023, 'Король игровых процессоров'],
  ['AMD Ryzen 9 7900X', 'AM5', 12, 24, 5.6, 170, 86, 2022],
  ['AMD Ryzen 9 7950X', 'AM5', 16, 32, 5.7, 170, 92, 2022],
  ['AMD Ryzen 9 7950X3D', 'AM5', 16, 32, 5.7, 170, 100, 2023, 'Абсолютный флагман AMD'],
  ['AMD Ryzen 5 9600X', 'AM5', 6, 12, 5.4, 65, 74, 2024, 'Zen 5 уже здесь'],
  ['AMD Ryzen 7 9700X', 'AM5', 8, 16, 5.5, 65, 82, 2024],
  ['AMD Ryzen 9 9950X', 'AM5', 16, 32, 5.7, 170, 96, 2024, 'Zen 5. 16 ядер монстр'],
]);

// ================= ВИДЕОКАРТЫ (79) =================
export const GPUS = mkGpu([
  // NVIDIA — классика
  ['NVIDIA GeForce GT 710', 2, 'DDR3', 19, 4, 2014, 'Видеокарта «для офиса»'],
  ['NVIDIA GeForce GT 730', 2, 'DDR3', 25, 5, 2014],
  ['NVIDIA GeForce GT 1030', 2, 'GDDR5', 30, 8, 2017, 'Чуть лучше офисной'],
  ['NVIDIA GeForce GTX 750 Ti', 2, 'GDDR5', 60, 10, 2014, 'Первая без доп. питания'],
  ['NVIDIA GeForce GTX 950', 2, 'GDDR5', 90, 12, 2015],
  ['NVIDIA GeForce GTX 960', 4, 'GDDR5', 120, 15, 2015],
  ['NVIDIA GeForce GTX 970', 4, 'GDDR5', 145, 20, 2014, '3.5 ГБ VRAM — позорный скандал'],
  ['NVIDIA GeForce GTX 980', 4, 'GDDR5', 165, 24, 2014],
  ['NVIDIA GeForce GTX 980 Ti', 6, 'GDDR5', 250, 28, 2015, 'Титан Pascal'],
  ['NVIDIA GeForce GTX 1050', 2, 'GDDR5', 75, 13, 2016],
  ['NVIDIA GeForce GTX 1050 Ti', 4, 'GDDR5', 75, 16, 2016, 'Классика 2016 года'],
  ['NVIDIA GeForce GTX 1060 3GB', 3, 'GDDR5', 120, 21, 2016],
  ['NVIDIA GeForce GTX 1060 6GB', 6, 'GDDR5', 120, 24, 2016, 'Народная карта PUBG-эпохи'],
  ['NVIDIA GeForce GTX 1070', 8, 'GDDR5', 150, 30, 2016],
  ['NVIDIA GeForce GTX 1070 Ti', 8, 'GDDR5', 180, 33, 2017],
  ['NVIDIA GeForce GTX 1080', 8, 'GDDR5X', 180, 35, 2016],
  ['NVIDIA GeForce GTX 1080 Ti', 11, 'GDDR5X', 250, 38, 2017, 'Легенда Pascal. Жрёт 250 Вт'],
  ['NVIDIA GeForce GTX 1650', 4, 'GDDR5', 75, 18, 2019],
  ['NVIDIA GeForce GTX 1650 Super', 4, 'GDDR6', 100, 26, 2019],
  ['NVIDIA GeForce GTX 1660', 6, 'GDDR5', 120, 27, 2019],
  ['NVIDIA GeForce GTX 1660 Ti', 6, 'GDDR6', 120, 29, 2019],
  ['NVIDIA GeForce GTX 1660 SUPER', 6, 'GDDR6', 125, 30, 2019, '60 FPS в GTA 5 на высоких'],
  // NVIDIA — RTX 20
  ['NVIDIA GeForce RTX 2060', 6, 'GDDR6', 160, 42, 2019, 'Первый бюджетный RTX'],
  ['NVIDIA GeForce RTX 2060 Super', 8, 'GDDR6', 175, 46, 2019],
  ['NVIDIA GeForce RTX 2070', 8, 'GDDR6', 175, 48, 2018],
  ['NVIDIA GeForce RTX 2070 Super', 8, 'GDDR6', 215, 52, 2019],
  ['NVIDIA GeForce RTX 2080', 8, 'GDDR6', 215, 56, 2018],
  ['NVIDIA GeForce RTX 2080 Ti', 11, 'GDDR6', 250, 62, 2018, 'Тьюринг-топ за космос'],
  // NVIDIA — RTX 30
  ['NVIDIA GeForce RTX 3050', 8, 'GDDR6', 130, 34, 2022],
  ['NVIDIA GeForce RTX 3060', 12, 'GDDR6', 170, 55, 2021, '12 ГБ VRAM — запас впрок'],
  ['NVIDIA GeForce RTX 3060 Ti', 8, 'GDDR6', 200, 64, 2020, 'Хит майнинг-эпохи'],
  ['NVIDIA GeForce RTX 3070', 8, 'GDDR6', 220, 70, 2020],
  ['NVIDIA GeForce RTX 3070 Ti', 8, 'GDDR6X', 290, 73, 2021],
  ['NVIDIA GeForce RTX 3080', 10, 'GDDR6X', 320, 80, 2020, 'Героиня дефицита 2020'],
  ['NVIDIA GeForce RTX 3080 Ti', 12, 'GDDR6X', 350, 84, 2021],
  ['NVIDIA GeForce RTX 3090', 24, 'GDDR6X', 350, 86, 2020, '24 ГБ — рендер и нейронки'],
  ['NVIDIA GeForce RTX 3090 Ti', 24, 'GDDR6X', 450, 88, 2022],
  // NVIDIA — RTX 40/50
  ['NVIDIA GeForce RTX 4060', 8, 'GDDR6', 115, 66, 2023, 'DLSS 3, холодная и тихая'],
  ['NVIDIA GeForce RTX 4060 Ti', 8, 'GDDR6', 160, 72, 2023],
  ['NVIDIA GeForce RTX 4070', 12, 'GDDR6X', 200, 80, 2023],
  ['NVIDIA GeForce RTX 4070 SUPER', 12, 'GDDR6X', 220, 87, 2024, 'Золотая середина 2024'],
  ['NVIDIA GeForce RTX 4070 Ti', 12, 'GDDR6X', 285, 89, 2023],
  ['NVIDIA GeForce RTX 4080', 16, 'GDDR6X', 320, 93, 2022],
  ['NVIDIA GeForce RTX 4080 SUPER', 16, 'GDDR6X', 320, 95, 2024, '4K без слёз'],
  ['NVIDIA GeForce RTX 5070', 12, 'GDDR7', 250, 84, 2025, 'DLSS 4 нового поколения'],
  ['NVIDIA GeForce RTX 5070 Ti', 16, 'GDDR7', 300, 91, 2025],
  ['NVIDIA GeForce RTX 5080', 16, 'GDDR7', 360, 96, 2025],
  ['NVIDIA GeForce RTX 5090', 32, 'GDDR7', 575, 100, 2025, 'Монстр. Требует 1200 Вт!'],
  // AMD
  ['AMD Radeon RX 550', 4, 'GDDR5', 50, 6, 2017],
  ['AMD Radeon RX 560', 4, 'GDDR5', 80, 9, 2017],
  ['AMD Radeon RX 570', 8, 'GDDR5', 150, 18, 2017, 'Майнинг-ветеран'],
  ['AMD Radeon RX 580', 8, 'GDDR5', 185, 24, 2017, 'Вечный боец вторички'],
  ['AMD Radeon RX 590', 8, 'GDDR5', 175, 26, 2018],
  ['AMD Radeon RX 5500 XT', 8, 'GDDR6', 130, 22, 2019],
  ['AMD Radeon RX 5600 XT', 6, 'GDDR6', 150, 34, 2020],
  ['AMD Radeon RX 5700', 8, 'GDDR6', 180, 38, 2019],
  ['AMD Radeon RX 5700 XT', 8, 'GDDR6', 225, 44, 2019, 'Navi против 2070'],
  ['AMD Radeon RX 6400', 4, 'GDDR6', 53, 20, 2022, 'Без доп. питания'],
  ['AMD Radeon RX 6500 XT', 4, 'GDDR6', 107, 26, 2022],
  ['AMD Radeon RX 6600', 8, 'GDDR6', 132, 45, 2021, 'Энергоэффективный средняк'],
  ['AMD Radeon RX 6650 XT', 8, 'GDDR6', 180, 52, 2022],
  ['AMD Radeon RX 6700 XT', 12, 'GDDR6', 230, 68, 2021, '1440p без компромиссов'],
  ['AMD Radeon RX 6750 XT', 12, 'GDDR6', 250, 70, 2022],
  ['AMD Radeon RX 6800', 16, 'GDDR6', 250, 76, 2020],
  ['AMD Radeon RX 6800 XT', 16, 'GDDR6', 300, 82, 2020],
  ['AMD Radeon RX 6900 XT', 16, 'GDDR6', 300, 86, 2020],
  ['AMD Radeon RX 6950 XT', 16, 'GDDR6', 335, 88, 2022, 'Топ RDNA2'],
  ['AMD Radeon RX 7600', 8, 'GDDR6', 165, 70, 2023, 'Свежий середняк AMD'],
  ['AMD Radeon RX 7700 XT', 12, 'GDDR6', 245, 80, 2023],
  ['AMD Radeon RX 7800 XT', 16, 'GDDR6', 263, 84, 2023],
  ['AMD Radeon RX 7900 GRE', 16, 'GDDR6', 260, 86, 2024],
  ['AMD Radeon RX 7900 XT', 20, 'GDDR6', 315, 90, 2022, 'Почти флагман'],
  ['AMD Radeon RX 7900 XTX', 24, 'GDDR6', 355, 94, 2022, 'Ответ AMD флагманам'],
  ['AMD Radeon RX 9070 XT', 16, 'GDDR6', 304, 93, 2025, 'RDNA4. FSR 4'],
  // Intel Arc
  ['Intel Arc A380', 6, 'GDDR6', 75, 14, 2022, 'Первая попытка Intel'],
  ['Intel Arc A580', 8, 'GDDR6', 175, 38, 2023],
  ['Intel Arc A750', 8, 'GDDR6', 225, 56, 2022],
  ['Intel Arc A770', 16, 'GDDR6', 225, 60, 2022, '16 ГБ за смешные деньги'],
  ['Intel Arc B580', 12, 'GDDR6', 190, 64, 2024, 'Народный хит 2025'],
]);

// ================= ОЗУ (20) =================
export const RAMS = mkRam([
  ['Hynix 4 ГБ DDR3-1333', 'DDR3', 4, 1, 1333, 0.80, 'Древний осколок прошлого'],
  ['Kingston 8 ГБ DDR3-1600', 'DDR3', 8, 2, 1600, 0.85, 'Древняя. Только под старые сборки'],
  ['Crucial 8 ГБ DDR3-1866', 'DDR3', 8, 2, 1866, 0.86],
  ['Kingston 8 ГБ DDR4-2400', 'DDR4', 8, 2, 2400, 0.90, 'Мало для современных игр'],
  ['Crucial 8 ГБ DDR4-2666', 'DDR4', 8, 2, 2666, 0.92],
  ['Kingston 16 ГБ DDR4-2666', 'DDR4', 16, 2, 2666, 0.98],
  ['Corsair 16 ГБ DDR4-3000', 'DDR4', 16, 2, 3000, 1.02],
  ['Corsair 16 ГБ DDR4-3200', 'DDR4', 16, 2, 3200, 1.10, 'Золотой стандарт'],
  ['G.Skill 16 ГБ DDR4-3600', 'DDR4', 16, 2, 3600, 1.12, 'CL16 — мечта Ryzen 5000'],
  ['Crucial 32 ГБ DDR4-3200', 'DDR4', 32, 4, 3200, 1.12],
  ['G.Skill 32 ГБ DDR4-3600', 'DDR4', 32, 4, 3600, 1.14],
  ['Corsair 64 ГБ DDR4-3200', 'DDR4', 64, 4, 3200, 1.15, 'Серверный объём на DDR4'],
  ['G.Skill 16 ГБ DDR5-5200', 'DDR5', 16, 2, 5200, 1.12],
  ['G.Skill 16 ГБ DDR5-5600', 'DDR5', 16, 2, 5600, 1.15, 'Быстрая DDR5'],
  ['Kingston 24 ГБ DDR5-6000', 'DDR5', 24, 2, 6000, 1.18, '2×12 ГБ — свежий стандарт'],
  ['Corsair 32 ГБ DDR5-5600', 'DDR5', 32, 2, 5600, 1.16],
  ['Kingston 32 ГБ DDR5-6000', 'DDR5', 32, 2, 6000, 1.20, 'Идеал для игр 2025+'],
  ['G.Skill 32 ГБ DDR5-6400', 'DDR5', 32, 2, 6400, 1.22, 'CL32 — топ тайминги'],
  ['Corsair 48 ГБ DDR5-6400', 'DDR5', 48, 2, 6400, 1.23, '2×24 ГБ. Много и быстро'],
  ['Corsair 64 ГБ DDR5-7200', 'DDR5', 64, 4, 7200, 1.26, 'Для стримов, рендера и серверов RP'],
]);

// ================= НАКОПИТЕЛИ (16) =================
export const STORAGES = mkSsd([
  ['Seagate HDD 500 ГБ', 'hdd', 500, 0.82, 'Пенсионер рынка'],
  ['Seagate Barracuda HDD 1 ТБ', 'hdd', 1024, 0.85, 'Долгие загрузки, статтеры в GTA 5'],
  ['WD Blue HDD 2 ТБ', 'hdd', 2048, 0.86],
  ['WD Blue HDD 4 ТБ', 'hdd', 4096, 0.87, 'Много места, медленно'],
  ['Seagate IronWolf HDD 8 ТБ', 'hdd', 8192, 0.88, 'NAS-объём'],
  ['Kingston SATA SSD 240 ГБ', 'sata', 240, 0.98, 'Система + пара игр'],
  ['Crucial SATA SSD 480 ГБ', 'sata', 480, 1.00, 'Windows грузится за 15 сек'],
  ['Samsung SATA SSD 1 ТБ', 'sata', 1024, 1.02],
  ['Crucial SATA SSD 2 ТБ', 'sata', 2048, 1.03],
  ['Samsung NVMe 500 ГБ (Gen3)', 'nvme', 500, 1.08],
  ['Samsung NVMe 1 ТБ (Gen3)', 'nvme', 1024, 1.12, 'Быстрые загрузки карт RP'],
  ['Kingston NVMe 2 ТБ (Gen3)', 'nvme', 2048, 1.13],
  ['Samsung 980 Pro 1 ТБ (Gen4)', 'nvme', 1024, 1.22, '7000 МБ/с — DirectStorage'],
  ['WD Black 2 ТБ (Gen4)', 'nvme', 2048, 1.25, 'Молниеносно'],
  ['Corsair MP600 4 ТБ (Gen4)', 'nvme', 4096, 1.26],
  ['Crucial T700 2 ТБ (Gen5)', 'nvme', 2048, 1.30, '14000 МБ/с. Космос'],
]);

// ================= МАТЕРИНСКИЕ ПЛАТЫ (27) =================
export const MOBOs = mkMobo([
  // LGA1151
  ['ASRock H110M (LGA1151)', 'LGA1151', 'DDR4', 'Динозавр 6-го поколения'],
  ['Gigabyte B250M (LGA1151)', 'LGA1151', 'DDR4'],
  ['MSI Z370 (LGA1151)', 'LGA1151', 'DDR4', 'Разгон 8-го поколения'],
  ['ASUS Z390 (LGA1151)', 'LGA1151', 'DDR4', 'Флагман 9900K'],
  // LGA1200
  ['ASRock H410M (LGA1200)', 'LGA1200', 'DDR4', 'Бюджетная для i3/i5'],
  ['MSI B460 (LGA1200)', 'LGA1200', 'DDR4', 'Надёжная база 10-го поколения'],
  ['Gigabyte H510M (LGA1200)', 'LGA1200', 'DDR4'],
  ['MSI B560 (LGA1200)', 'LGA1200', 'DDR4', 'Разгон памяти на 10-м поколении'],
  ['ASUS Z490 (LGA1200)', 'LGA1200', 'DDR4', 'Топ платформы 1200'],
  ['MSI Z590 (LGA1200)', 'LGA1200', 'DDR4', 'Флагман 11-го поколения'],
  // LGA1700
  ['Gigabyte H610M (LGA1700)', 'LGA1700', 'DDR4', 'Вход в платформу Intel 12+'],
  ['MSI B660 DDR4 (LGA1700)', 'LGA1700', 'DDR4', 'Дешёвая связка с 12400F'],
  ['ASUS Z690 DDR4 (LGA1700)', 'LGA1700', 'DDR4', 'Разгон + дешёвая память'],
  ['MSI B760 DDR4 (LGA1700)', 'LGA1700', 'DDR4', 'Современная бюджетная'],
  ['MSI B760 (LGA1700)', 'LGA1700', 'DDR5', 'Оптимум для i5/i7'],
  ['MSI Z690 (LGA1700)', 'LGA1700', 'DDR5', 'Разгон 12-го поколения'],
  ['ASUS Z790 (LGA1700)', 'LGA1700', 'DDR5', 'Разгон i9. Максимум'],
  // AM4
  ['ASRock A320M (AM4)', 'AM4', 'DDR4', 'Самая дешёвая AM4'],
  ['MSI B450 (AM4)', 'AM4', 'DDR4', 'Народный выбор под Ryzen'],
  ['ASUS X470 (AM4)', 'AM4', 'DDR4'],
  ['Gigabyte B550 (AM4)', 'AM4', 'DDR4', 'PCIe 4.0 для RX/Radeon'],
  ['ASUS X570 (AM4)', 'AM4', 'DDR4', 'Флагман AM4 с PCIe 4.0'],
  // AM5
  ['Gigabyte A620M (AM5)', 'AM5', 'DDR5', 'Дешёвый вход в AM5'],
  ['MSI B650 (AM5)', 'AM5', 'DDR5', 'Современная платформа AMD'],
  ['ASRock B650E (AM5)', 'AM5', 'DDR5', 'PCIe 5.0 даже на средняке'],
  ['ASUS X670 (AM5)', 'AM5', 'DDR5'],
  ['ASUS X670E (AM5)', 'AM5', 'DDR5', 'Топ под 7950X3D'],
]);

// ================= БЛОКИ ПИТАНИЯ (12) =================
export const PSUS = mkPsu([
  ['Блок питания 400W', 400, '—', 'Только для офисных сборок'],
  ['Блок питания 450W Bronze', 450, '80+ Bronze', 'GTX 1050 Ti потянет'],
  ['Блок питания 500W Bronze', 500, '80+ Bronze'],
  ['Блок питания 550W Bronze', 550, '80+ Bronze', 'Для средних сборок'],
  ['Блок питания 600W Bronze', 600, '80+ Bronze'],
  ['Блок питания 650W Gold', 650, '80+ Gold', 'Хватит на RTX 3060'],
  ['Блок питания 750W Gold', 750, '80+ Gold', 'Универсальный вариант'],
  ['Блок питания 850W Gold', 850, '80+ Gold', 'Под RTX 4070S / 4080S'],
  ['Блок питания 1000W Gold', 1000, '80+ Gold', 'Под флагманы NVIDIA'],
  ['Блок питания 1200W Platinum', 1200, '80+ Platinum', 'RTX 5090 + i9 без стресса'],
  ['Блок питания 1500W Platinum', 1500, '80+ Platinum'],
  ['Блок питания 1600W Titanium', 1600, '80+ Titanium', 'Запас на всё и майнинг'],
]);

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
  if (vramFail) gEff = g * 0.6;
  const sum = (1 - game.cpuW) * gEff + game.cpuW * c;
  let fps = game.k * (sum + game.b) * preset.f * ramX * ssdX;
  fps = Math.min(fps, gpu.score * 5.5, cpu.score * 6);
  fps = Math.max(2, Math.min(Math.round(fps), 1000));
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
    cpuBrand: Math.random() < 0.35 ? pick(['Intel', 'AMD']) : null,
    gpuBrand: Math.random() < 0.35 ? pick(['NVIDIA', 'AMD']) : null,
    psuMin: null,
  };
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
