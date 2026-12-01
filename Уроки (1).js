// Виджет «Следующий урок» — 6 Б класс · v2 (красивое оформление)
// Scriptable (iPhone). Размеры: маленький, средний, экран блокировки.
// Цвет и иконка меняются в зависимости от предмета.

// ---------- Время уроков ----------
// Одинаковое для всех дней. Нулевой урок — только в понедельник.
const TIMES = {
  0: ["13:15", "13:55"],
  1: ["14:00", "14:40"],
  2: ["14:45", "15:25"],
  3: ["15:35", "16:15"],
  4: ["16:20", "17:00"],
  5: ["17:05", "17:45"],
  6: ["17:50", "18:30"],
};

// ---------- Расписание ----------
// [номер урока, предмет, кабинет]
// Ключ: 1 — понедельник ... 5 — пятница. Субботы и воскресенья нет.
const SCHEDULE = {
  1: [ // Понедельник
    [0, "Математика", "38"],
    [1, "Классный час", "30"],
    [2, "История Казахстана", "43"],
    [3, "Русский язык", "25"],
    [4, "Казахский язык и лит.", "40/44"],
  ],
  2: [ // Вторник
    [1, "Английский язык", "48/74"],
    [2, "Музыка", "78"],
    [3, "Русская литература", "25"],
    [4, "Естествознание", "69"],
    [5, "Физкультура", "спортзал"],
    [6, "Математика", "38"],
  ],
  3: [ // Среда
    [1, "Казахский язык и лит.", "40/44"],
    [2, "Английский язык", "48/74"],
    [3, "Математика", "38"],
    [4, "Русский язык", "25"],
    [5, "Всемирная история", "63"],
    [6, "Художественный труд", "62/63"],
  ],
  4: [ // Четверг
    [1, "Математика", "30"],
    [2, "Естествознание", "69"],
    [3, "Русская литература", "25"],
    [4, "Английский язык", "48/74"],
    [5, "Казахский язык и лит.", "40/44"],
    [6, "Информатика и ИИ", "37/77"],
  ],
  5: [ // Пятница
    [1, "Физкультура", "спортзал"],
    [2, "Математика", "38"],
    [3, "Казахский язык и лит.", "40/44"],
    [4, "История Казахстана", "43"],
    [5, "Русский язык", "25"],
    [6, "Художественный труд", "62/63"],
  ],
};

// ---------- Оформление предметов ----------
// e — эмодзи, c — градиент (2 цвета), s — короткое название
const THEMES = {
  "Математика":            { e: "➗", c: ["#F12711", "#B3123C"], s: "Математика" },
  "Классный час":          { e: "💬", c: ["#0575E6", "#021B79"], s: "Кл. час" },
  "История Казахстана":    { e: "🏛️", c: ["#B7791F", "#6B3E0A"], s: "Ист. Казахстана" },
  "Всемирная история":     { e: "🌍", c: ["#11998E", "#0B5D6B"], s: "Всем. история" },
  "Русский язык":          { e: "✍️", c: ["#2193B0", "#1B4F8F"], s: "Русский" },
  "Русская литература":    { e: "📖", c: ["#614385", "#516395"], s: "Литература" },
  "Казахский язык и лит.": { e: "🇰🇿", c: ["#00AFCA", "#00677F"], s: "Казахский" },
  "Английский язык":       { e: "🇬🇧", c: ["#1D2671", "#C33764"], s: "Английский" },
  "Естествознание":        { e: "🔬", c: ["#2E8B2E", "#0F5C3A"], s: "Естествозн." },
  "Информатика и ИИ":      { e: "💻", c: ["#141E30", "#35577D"], s: "Информатика" },
  "Музыка":                { e: "🎵", c: ["#DA22FF", "#6A11CB"], s: "Музыка" },
  "Художественный труд":   { e: "🎨", c: ["#FF7E5F", "#E0356B"], s: "Худ. труд" },
  "Физкультура":           { e: "⚽", c: ["#00B09B", "#2E8B2E"], s: "Физкультура" },
};
const DEFAULT_THEME = { e: "📚", c: ["#232526", "#414345"], s: null };
const GOLD = "#FFD479";

const theme = (name) => THEMES[name] || DEFAULT_THEME;
const shortName = (name) => theme(name).s || name;

const DAY_NAMES = ["воскресенье", "понедельник", "вторник", "среду", "четверг", "пятницу", "субботу"];

// ---------- Логика ----------
function atTime(baseDate, hhmm) {
  const [h, m] = hhmm.split(":").map(Number);
  const d = new Date(baseDate);
  d.setHours(h, m, 0, 0);
  return d;
}

function fmt(d) {
  return `${d.getHours()}:${String(d.getMinutes()).padStart(2, "0")}`;
}

function humanMins(from, to) {
  const m = Math.max(1, Math.ceil((to - from) / 60000));
  if (m < 60) return `${m} мин`;
  const h = Math.floor(m / 60);
  const r = m % 60;
  return r === 0 ? `${h} ч` : `${h} ч ${r} мин`;
}

function buildLessons(now) {
  const result = [];
  for (let offset = 0; offset < 8; offset++) {
    const day = new Date(now);
    day.setDate(day.getDate() + offset);
    const dow = day.getDay();
    const lessons = SCHEDULE[dow];
    if (!lessons) continue;
    for (const [num, name, room] of lessons) {
      const t = TIMES[num];
      result.push({
        num, name, room, dow, offset,
        start: atTime(day, t[0]),
        end: atTime(day, t[1]),
      });
    }
  }
  return result;
}

// «каб. 38», но для спортзала просто «спортзал»
const roomLabel = (room) => (/^\d/.test(room) ? `каб. ${room}` : room);

function dayLabel(lesson) {
  if (lesson.offset === 0) return "Сегодня";
  if (lesson.offset === 1) return "Завтра";
  return "В " + DAY_NAMES[lesson.dow];
}

// «через 25 мин» или «Завтра»
function whenLabel(lesson, now) {
  return lesson.offset === 0 ? `через ${humanMins(now, lesson.start)}` : dayLabel(lesson);
}

// ---------- Рисование ----------
// Полоска-точки дня: пройденные, текущий (с прогрессом), будущие
function dotsImage(lessons, now, nextLesson, h) {
  const gap = 5;
  const activeW = h * 3.5;
  let total = 0;
  lessons.forEach((l, i) => {
    const cur = l.start <= now && now < l.end;
    total += (cur ? activeW : h) + (i ? gap : 0);
  });
  const size = new Size(Math.max(total, 1), h);
  const dc = new DrawContext();
  dc.size = size;
  dc.opaque = false;
  dc.respectScreenScale = true;

  const pill = (x, width, color) => {
    dc.setFillColor(color);
    const path = new Path();
    path.addRoundedRect(new Rect(x, 0, width, h), h / 2, h / 2);
    dc.addPath(path);
    dc.fillPath();
  };

  let x = 0;
  for (const l of lessons) {
    const cur = l.start <= now && now < l.end;
    const done = l.end <= now;
    if (cur) {
      pill(x, activeW, new Color("#ffffff", 0.3));
      const frac = (now - l.start) / (l.end - l.start);
      pill(x, Math.max(h, activeW * frac), new Color(GOLD));
      x += activeW + gap;
    } else {
      const isNext = nextLesson && l.start.getTime() === nextLesson.start.getTime();
      const color = done ? new Color("#ffffff", 0.9)
                  : isNext ? new Color("#ffffff", 0.65)
                  : new Color("#ffffff", 0.28);
      pill(x, h, color);
      x += h + gap;
    }
  }
  return { img: dc.getImage(), size };
}

function addBadge(parent, emoji, size, fontSize) {
  const b = parent.addStack();
  b.size = new Size(size, size);
  b.cornerRadius = size * 0.3;
  b.backgroundColor = new Color("#ffffff", 0.2);
  b.centerAlignContent();
  b.addSpacer();
  const t = b.addText(emoji);
  t.font = Font.systemFont(fontSize);
  b.addSpacer();
  return b;
}

function addPill(parent, text, fontSize) {
  const p = parent.addStack();
  p.backgroundColor = new Color("#000000", 0.22);
  p.cornerRadius = 7;
  p.setPadding(2, 7, 2, 7);
  const t = p.addText(text);
  t.font = Font.semiboldSystemFont(fontSize);
  t.textColor = Color.white();
  t.lineLimit = 1;
  t.minimumScaleFactor = 0.6;
  return p;
}

function addLabel(parent, text, color, opacity) {
  const t = parent.addText(text);
  t.font = Font.heavySystemFont(9);
  t.textColor = new Color(color || "#ffffff", opacity == null ? 0.65 : opacity);
  t.lineLimit = 1;
  return t;
}

// ---------- Виджет ----------
const family = config.widgetFamily || "medium";
const now = new Date();
const all = buildLessons(now);
const current = all.find((l) => l.start <= now && now < l.end);
const next = all.find((l) => l.start > now);

const w = new ListWidget();

// когда обновиться
let refresh = new Date(now.getTime() + 5 * 60 * 1000);
if (current && current.end < refresh) refresh = current.end;
if (next && next.start < refresh) refresh = next.start;
w.refreshAfterDate = refresh;

if (family === "accessoryInline") {
  // ----- Экран блокировки: строка -----
  w.addText(next ? `${theme(next.name).e} ${shortName(next.name)} ${fmt(next.start)}` : "Уроков нет");

} else if (family === "accessoryCircular") {
  // ----- Экран блокировки: кружок -----
  w.addAccessoryWidgetBackground = true;
  const col = w.addStack();
  col.layoutVertically();
  col.centerAlignContent();
  if (next) {
    const e = col.addText(theme(next.name).e);
    e.font = Font.systemFont(18);
    const t = col.addText(next.offset === 0 ? humanMins(now, next.start).replace(" мин", "м") : fmt(next.start));
    t.font = Font.boldSystemFont(11);
  } else {
    col.addText("🎉");
  }

} else if (family === "accessoryRectangular") {
  // ----- Экран блокировки: прямоугольник -----
  w.addAccessoryWidgetBackground = true;
  if (next) {
    const t1 = w.addText(`${theme(next.name).e} ${next.name}`);
    t1.font = Font.boldSystemFont(13);
    t1.lineLimit = 1;
    const t2 = w.addText(`${fmt(next.start)}–${fmt(next.end)} · ${roomLabel(next.room)}`);
    t2.font = Font.systemFont(12);
    t2.lineLimit = 1;
    const t3 = w.addText(current ? `Сейчас: ${shortName(current.name)} до ${fmt(current.end)}` : whenLabel(next, now));
    t3.font = Font.systemFont(11);
    t3.textOpacity = 0.7;
    t3.lineLimit = 1;
  } else {
    w.addText("Уроков нет 🎉");
  }

} else {
  // ----- Главный экран -----
  const th = next ? theme(next.name) : DEFAULT_THEME;
  const grad = new LinearGradient();
  grad.colors = th.c.map((c) => new Color(c));
  grad.locations = [0, 1];
  grad.startPoint = new Point(0, 0);
  grad.endPoint = new Point(1, 1);
  w.backgroundGradient = grad;

  if (!next) {
    w.setPadding(16, 16, 16, 16);
    w.addSpacer();
    const t = w.addText("Уроков больше нет 🎉");
    t.font = Font.heavySystemFont(20);
    t.textColor = Color.white();
    const s = w.addText("Отдыхай!");
    s.font = Font.mediumSystemFont(13);
    s.textColor = new Color("#ffffff", 0.75);
    w.addSpacer();

  } else if (family === "small") {
    // ===== МАЛЕНЬКИЙ =====
    w.setPadding(12, 14, 12, 14);

    const top = w.addStack();
    top.centerAlignContent();
    addBadge(top, th.e, 34, 20);
    top.addSpacer();
    const when = top.addText(whenLabel(next, now));
    when.font = Font.semiboldSystemFont(11);
    when.textColor = new Color(GOLD);
    when.lineLimit = 1;
    when.minimumScaleFactor = 0.7;

    w.addSpacer(8);

    const title = w.addText(next.name);
    title.font = Font.heavySystemFont(16);
    title.textColor = Color.white();
    title.lineLimit = 2;
    title.minimumScaleFactor = 0.6;

    w.addSpacer(3);

    const time = w.addText(`${fmt(next.start)} – ${fmt(next.end)}`);
    time.font = Font.boldSystemFont(15);
    time.textColor = new Color("#ffffff", 0.95);

    w.addSpacer(4);
    addPill(w, roomLabel(next.room), 11);

    w.addSpacer();
    const dayOffset = current ? 0 : next.offset;
    const d = dotsImage(all.filter((l) => l.offset === dayOffset), now, next, 6);
    const im = w.addImage(d.img);
    im.imageSize = d.size;

  } else {
    // ===== СРЕДНИЙ / БОЛЬШОЙ =====
    w.setPadding(14, 16, 14, 14);

    const root = w.addStack();
    root.layoutHorizontally();

    // --- левая часть ---
    const left = root.addStack();
    left.layoutVertically();

    addLabel(left, "СЛЕДУЮЩИЙ УРОК", "#ffffff", 0.65);
    left.addSpacer(6);

    const row = left.addStack();
    row.centerAlignContent();
    addBadge(row, th.e, 46, 26);
    row.addSpacer(10);

    const col = row.addStack();
    col.layoutVertically();
    const title = col.addText(next.name);
    title.font = Font.heavySystemFont(17);
    title.textColor = Color.white();
    title.lineLimit = 2;
    title.minimumScaleFactor = 0.6;
    col.addSpacer(3);
    addPill(col, roomLabel(next.room), 11);

    left.addSpacer(8);

    const time = left.addText(`${fmt(next.start)} – ${fmt(next.end)}`);
    time.font = Font.heavySystemFont(24);
    time.textColor = Color.white();
    time.lineLimit = 1;
    time.minimumScaleFactor = 0.8;

    const when = left.addText(whenLabel(next, now));
    when.font = Font.semiboldSystemFont(12);
    when.textColor = new Color(GOLD);

    left.addSpacer();

    const dayOffset = current ? 0 : next.offset;
    const d = dotsImage(all.filter((l) => l.offset === dayOffset), now, next, 7);
    const im = left.addImage(d.img);
    im.imageSize = d.size;

    root.addSpacer(10);

    // --- правая панель ---
    const panel = root.addStack();
    panel.layoutVertically();
    panel.size = new Size(108, 0);
    panel.backgroundColor = new Color("#ffffff", 0.14);
    panel.cornerRadius = 16;
    panel.setPadding(10, 10, 10, 8);

    const addRow = (l, isCur) => {
      const r = panel.addStack();
      r.layoutVertically();
      const n = r.addText(`${theme(l.name).e} ${shortName(l.name)}`);
      n.font = Font.boldSystemFont(11);
      n.textColor = Color.white();
      n.lineLimit = 1;
      n.minimumScaleFactor = 0.7;
      const t = r.addText(isCur ? `до ${fmt(l.end)} · ${roomLabel(l.room)}` : `${fmt(l.start)} · ${roomLabel(l.room)}`);
      t.font = Font.mediumSystemFont(9.5);
      t.textColor = new Color(isCur ? GOLD : "#ffffff", isCur ? 1 : 0.7);
      t.lineLimit = 1;
      t.minimumScaleFactor = 0.7;
      panel.addSpacer(5);
    };

    if (current) {
      addLabel(panel, "● СЕЙЧАС", GOLD, 1);
      panel.addSpacer(3);
      addRow(current, true);
    }

    const later = all
      .filter((l) => l.start > next.start && l.offset === next.offset)
      .slice(0, current ? 1 : 3);

    if (later.length) {
      addLabel(panel, "ДАЛЬШЕ", "#ffffff", 0.65);
      panel.addSpacer(3);
      later.forEach((l) => addRow(l, false));
    } else if (!current) {
      addLabel(panel, "ПОТОМ", "#ffffff", 0.65);
      panel.addSpacer(3);
      const t = panel.addText("Это последний урок на сегодня");
      t.font = Font.mediumSystemFont(10);
      t.textColor = new Color("#ffffff", 0.8);
    }
    panel.addSpacer();
  }
}

if (config.runsInWidget) {
  Script.setWidget(w);
} else {
  await w.presentMedium(); // для превью: presentSmall() / presentMedium()
}
Script.complete();
