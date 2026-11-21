// Shared layout for the browser preview and editable Figma import.
export const width = 360;
export const height = 800;

export const palette = {
  paper: '#FAF3E9', raised: '#FFF9F1', field: '#F4EBDD', soft: '#EEECDF',
  pine: '#233E2B', ink: '#202E24', muted: '#655B51', rust: '#9B4224',
  border: '#D5C3AE', rule: '#E5D7C8', greenWash: '#E6EBDF',
  redWash: '#F8E8E0', white: '#FFFFFF', veil: '#241C16',
};

export const typography = {
  brand: ['Lora', 'Bold', 30, 36],
  hero: ['Lora', 'Bold', 37, 40],
  title: ['Lora', 'Bold', 29, 36],
  section: ['Lora', 'Bold', 22, 29],
  card: ['Lora', 'Bold', 17, 23],
  mini: ['Lora', 'Bold', 15, 20],
  body: ['Roboto', 'Regular', 15, 22],
  meta: ['Roboto', 'Regular', 13, 19],
  label: ['Roboto', 'Medium', 13, 18],
  btn: ['Roboto', 'Medium', 14, 20],
  nav: ['Roboto', 'Medium', 11, 15],
  number: ['Roboto', 'Bold', 15, 22],
};

const paths = {
  back: '<path d="m12 19-7-7 7-7m-7 7h14"/>',
  forward: '<path d="M9 18l6-6-6-6"/>',
  down: '<path d="m6 9 6 6 6-6"/>',
  add: '<path d="M12 5v14M5 12h14"/>',
  close: '<path d="m6 6 12 12M18 6 6 18"/>',
  menu: '<path d="M4 6h16M4 12h16M4 18h16"/>',
  search: '<circle cx="11" cy="11" r="6.5"/><path d="m16 16 4 4"/>',
  filter: '<path d="M4 5h16l-6.5 7.5V20l-3-1.5v-6z"/>',
  heart: '<path d="M19.5 12.8 12 20l-7.5-7.2C.8 9.2 6.3 3 10.2 6.3L12 8l1.8-1.7c3.9-3.3 9.4 2.9 5.7 6.5Z"/>',
  user: '<circle cx="12" cy="8" r="3"/><path d="M5 20v-2a5 5 0 0 1 5-5h4a5 5 0 0 1 5 5v2z"/>',
  group: '<circle cx="12" cy="8" r="2.6"/><path d="M7 19v-1a4 4 0 0 1 4-4h2a4 4 0 0 1 4 4v1Zm-2-5a3 3 0 0 0-3 3v1m17-4a3 3 0 0 1 3 3v1M5.5 6a2.4 2.4 0 1 0 0 5m13-5a2.4 2.4 0 1 1 0 5"/>',
  clock: '<circle cx="12" cy="12" r="8"/><path d="M12 7v5l3 2"/>',
  plate: '<path d="M4 3v5a2 2 0 0 0 2 2h2a2 2 0 0 0 2-2V3M7 3v18m13 0V3c-3 1-4 4-4 7v3h4"/>',
  star: '<path d="m12 3 2.8 5.7 6.2.9-4.5 4.4 1 6.2-5.5-3-5.5 3 1-6.2L3 9.6l6.2-.9z"/>',
  mail: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="m4 6 8 7 8-7"/>',
  lock: '<rect x="5" y="10" width="14" height="11" rx="2"/><path d="M8 10V7a4 4 0 1 1 8 0v3"/>',
  photo: '<rect x="3" y="4" width="18" height="16" rx="2"/><circle cx="9" cy="9" r="1.5"/><path d="m4 17 5-4 3 2 4-5 4 4"/>',
  check: '<path d="m5 12 4 4L19 6"/>',
  eye: '<path d="M2 12s4-6 10-6 10 6 10 6-4 6-10 6-10-6-10-6Z"/><circle cx="12" cy="12" r="2.5"/>',
  wifi: '<path d="M3 9a14 14 0 0 1 18 0m-15 3a9 9 0 0 1 12 0m-9 3a4 4 0 0 1 6 0"/><circle cx="12" cy="18" r=".6"/>',
  list: '<path d="M9 6h11M9 12h11M9 18h11M4 6h.1M4 12h.1M4 18h.1"/>',
  power: '<path d="M12 3v9m5-6a8 8 0 1 1-10 0"/>',
  alert: '<circle cx="12" cy="12" r="9"/><path d="M12 7v6m0 4h.1"/>',
  trash: '<path d="M4 7h16m-14 0 1 14h10l1-14M9 7V4h6v3m-5 4v6m4-6v6"/>',
  history: '<path d="M3 10a9 9 0 1 1 2 8m-2-8V4m0 6h6m3-3v6l4 2"/>',
  up: '<path d="M12 19V5m-5 5 5-5 5 5"/>',
  moveDown: '<path d="M12 5v14m-5-5 5 5 5-5"/>',
  like: '<path d="M7 10v10H4V10h3Zm0 9h9a2 2 0 0 0 2-2l2-6a1.5 1.5 0 0 0-1.5-2H14l.6-3a2 2 0 0 0-3.7-1L7 10"/>',
  dislike: '<path d="M7 14V4H4v10h3Zm0-9h9a2 2 0 0 1 2 2l2 6a1.5 1.5 0 0 1-1.5 2H14l.6 3a2 2 0 0 1-3.7 1L7 14"/>',
};

export function vector(name, color, filled = false) {
  return '<svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="' +
    (filled ? color : 'none') + '" stroke="' + color +
    '" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">' + paths[name] + '</svg>';
}

const B = (name, x, y, w, h, o = {}) => ({ type: 'shape', name, x, y, w, h, ...o });
const T = (value, x, y, w, style = 'body', o = {}) =>
  ({ type: 'text', name: value.replaceAll('\n', ' '), value, x, y, w, style, ...o });
const I = (icon, x, y, w = 22, color = 'pine', o = {}) =>
  ({ type: 'icon', name: icon, icon, x, y, w, h: w, color, ...o });
const P = (asset, name, x, y, w, h, radius = 0) =>
  ({ type: 'photo', name, asset, x, y, w, h, radius });
const G = (name, x, y, w, h, children, o = {}) =>
  ({ type: 'frame', name, x, y, w, h, children, ...o });
const line = (x, y, w = 324) => B('Разделитель', x, y, w, 1, { color: 'rule' });
const tap = (name, x, y, w, h, icon, to, color = 'pine') =>
  G(name, x, y, w, h, [I(icon, (w - 22) / 2, (h - 22) / 2, 22, color)], { to });
const section = (name, y) => T(name, 18, y, 324, 'section');
const copy = (value, y, options = {}) => T(value, 18, y, 324, 'body', options);

function button(label, x, y, w, { tone = 'primary', to, icon, h = 48 } = {}) {
  const primary = tone === 'primary';
  const danger = tone === 'danger';
  const color = primary ? 'paper' : danger ? 'rust' : 'pine';
  const compact = w < 110;
  const textX = icon ? compact ? 34 : 42 : 8;
  const children = [T(label, textX, (h - 20) / 2, w - textX - (compact ? 6 : 9), 'btn', { align: 'center', color })];
  if (icon) children.push(I(icon, compact ? 11 : 13, (h - 18) / 2, 18, color));
  return G(label, x, y, w, h, children, {
    radius: 16, color: primary ? 'pine' : danger ? 'redWash' : 'paper',
    border: primary || danger ? null : 'border', role: 'button/' + tone, to,
  });
}

function chip(label, x, y, w, selected = false, to) {
  return G(label, x, y, w, 35, [T(label, 3, 8, w - 6, 'label', { align: 'center', color: selected ? 'paper' : 'ink' })],
    { color: selected ? 'pine' : 'paper', radius: 18, border: selected ? null : 'border', to });
}

function field(label, value, x, y, w, { h = 56, placeholder = false, icon, error } = {}) {
  return G(label, x, y, w, h, [
    T(label, 13, 7, w - 26, 'meta', { color: error ? 'rust' : 'muted' }),
    T(value, 13, 27, w - (icon ? 48 : 26), 'body', { color: placeholder ? 'muted' : 'ink' }),
    ...(icon ? [I(icon, w - 33, 22, 18, 'muted')] : []),
  ], { color: 'raised', border: error ? 'rust' : 'border', radius: 11, role: 'field' });
}

function notice(title, detail, y, { color = 'greenWash', icon = 'check', h = 77 } = {}) {
  return G(title, 18, y, 324, h, [
    I(icon, 13, 13, 22, color === 'redWash' ? 'rust' : 'pine'),
    T(title, 45, 11, 263, 'label'),
    T(detail, 45, 31, 263, 'meta', { color: 'muted' }),
  ], { color, radius: 13 });
}

function nav(active) {
  const items = [['catalog', 'Каталог', 'menu'], ['favorites', 'Избранное', 'heart'],
    ['groups', 'Группы', 'group'], ['profile', 'Профиль', 'user']];
  return G('Нижняя навигация', 0, 733, 360, 67, [
    line(0, 0, 360),
    ...items.map(([id, title, icon], index) => {
      const current = active === id;
      const color = current ? 'rust' : 'ink';
      return G(title, index * 90, 1, 90, 65, [
        I(icon, 34, 9, 22, color), T(title, 2, 35, 86, 'nav', { align: 'center', color }),
        ...(current ? [B('Текущий раздел', 24, 53, 42, 3, { radius: 2, color })] : []),
      ], { to: id });
    }),
  ], { color: 'paper' });
}

function heading(title, { back, action, subtitle, brand = false, compact = false } = {}) {
  const y = back ? 49 : 25;
  return [
    ...(back ? [tap('Назад', 6, 1, 48, 44, 'back', back)] : []),
    T(title, 18, y, action && !back ? 220 : 324, brand ? 'brand' : compact ? 'section' : 'title'),
    ...(subtitle ? [T(subtitle, 18, y + 42, 324, 'meta', { color: 'muted' })] : []),
    ...(action ? [action] : []),
  ];
}

function art(id, title, group, nodes, options = {}) {
  return { id, title, group, nodes, ...options };
}

function scroll(name, y, nodes, visible = 800 - y) {
  return G(name, 0, y, 360, visible, nodes, { scroll: true, clip: true });
}

function heroCard(y, to = 'recipe') {
  return G('Чечевичный суп', 16, y, 328, 284, [
    P('lentil-soup-catalog', 'Фото чечевичного супа', 0, 0, 328, 214),
    T('Чечевичный суп', 13, 223, 300, 'section'),
    T('25 мин · Супы', 13, 253, 230, 'meta', { color: 'muted' }),
    I('star', 270, 256, 15, 'rust', { filled: true }),
    T('4,0', 290, 253, 33, 'meta', { color: 'muted' }),
  ], { clip: true, radius: 14, border: 'rule', color: 'paper', to });
}

function miniCard(name, asset, meta, x, y, w = 156) {
  return G(name, x, y, w, 177, [
    P(asset, 'Фото блюда', 0, 0, w, 112),
    T(name, 10, 121, w - 18, 'mini'),
    T(meta, 10, 147, w - 19, 'meta', { color: 'muted' }),
  ], { clip: true, radius: 13, border: 'rule' });
}

function dishRow(name, asset, meta, y, to) {
  return G(name, 18, y, 324, 91, [
    P(asset, 'Фото блюда', 0, 4, 82, 73, 9),
    T(name, 96, 14, 196, 'card'),
    T(meta, 96, 43, 197, 'meta', { color: 'muted' }),
    ...(to ? [I('forward', 300, 31, 18)] : []),
    line(0, 90),
  ], { to });
}

const categories = [
  ['Все', 55], ['Завтраки', 84], ['Супы', 56], ['Салаты', 71],
  ['Основные блюда', 127], ['Десерты', 78], ['Напитки', 75],
];

function categoryStrip(selected = 'Все') {
  let offset = 0;
  return G('Категории рецептов', 16, 167, 328, 44, categories.map(([category, w]) => {
    const destinations = { 'Все': 'catalog', 'Супы': 'catalog-soups', 'Салаты': 'catalog-quick' };
    const item = chip(category, offset, 0, w, category === selected, destinations[category]);
    offset += w + 8;
    return item;
  }), { horizontal: true, clip: true });
}

function catalogControls({ query = '', time = false, category = 'Все' } = {}) {
  return [
    ...heading('Мои рецепты', { brand: true, action: button('Рецепт', 247, 20, 97, { icon: 'add', to: 'new-recipe' }) }),
    G('Поиск по названию', 16, 100, 272, 48, [
      I('search', 13, 14, 20, 'muted'), T(query || 'Поиск по названию', 44, 14, 193, 'body', { color: query ? 'ink' : 'muted' }),
      ...(query ? [tap('Очистить поиск', 227, 0, 44, 48, 'close', 'catalog')] : []),
    ], { color: 'field', radius: 11, border: 'border' }),
    G('Фильтр по времени', 296, 100, 48, 48, [I('filter', 13, 12, 22, time ? 'paper' : 'pine')],
      { color: time ? 'pine' : 'soft', border: time ? null : 'border', radius: 11, to: 'filters' }),
    categoryStrip(category),
  ];
}

const ingredients = [['Чечевица', '200 г'], ['Морковь', '1 шт.'], ['Вода', '1 л']];
const steps = [
  'Промойте чечевицу. Морковь очистите и нарежьте небольшими кубиками.',
  'Положите чечевицу и морковь в кастрюлю, залейте водой.',
  'Доведите до кипения и варите на небольшом огне 20 минут. Приправьте по вкусу.',
];

function facts(y, time = '25 мин', portions = '4 порции', rating = '4,0') {
  return [
    I('clock', 18, y, 19), T(time, 42, y, 62, 'meta'),
    B('Разделитель', 107, y, 1, 19, { color: 'border' }),
    I('plate', 120, y, 19), T(portions, 146, y, 64, 'meta'),
    ...(rating ? [B('Разделитель', 214, y, 1, 19, { color: 'border' }),
      I('star', 227, y + 1, 17, 'rust', { filled: true }), T(rating, 250, y, 56, 'meta')] : []),
  ];
}

function ingredientList(y) {
  return [section('Ингредиенты', y), ...ingredients.flatMap(([item, amount], i) => {
    const row = y + 35 + i * 36;
    return [T(item, 18, row, 217), T(amount, 237, row, 105, 'body', { align: 'right' }), line(18, row + 29)];
  })];
}

function cookingSteps(y) {
  const offsets = [0, 55, 110];
  return [section('Приготовление', y), ...steps.flatMap((step, index) => [
    T((index + 1) + '.', 18, y + 36 + offsets[index], 21, 'number', { color: 'rust' }),
    T(step, 49, y + 36 + offsets[index], 292),
  ])];
}

function recipeForm(id, title, { editing = false, attempt = false, invalid = false } = {}) {
  const populated = editing || attempt;
  const initial = attempt ? 75 : 0;
  const val = (defaultValue, placeholder) => populated ? defaultValue : placeholder;
  const body = [
    ...(attempt ? [notice('На основе попытки №2', 'Рецепт скопирован в новую версию.', 0, { icon: 'history', h: 62 })] : []),
    ...(invalid ? [notice('Проверьте форму', 'Заполните название и укажите время.', 0, { icon: 'alert', color: 'redWash', h: 61 })] : []),
    field('Название', val('Чечевичный суп', invalid ? 'Обязательное поле' : 'Например, чечевичный суп'), 18, initial + (invalid ? 73 : 0), 324, { placeholder: !populated, error: invalid }),
    field('Описание · необязательно', val('Лёгкий суп для всей семьи.', 'Коротко о блюде'), 18, initial + 68 + (invalid ? 73 : 0), 324, { h: 68, placeholder: !populated }),
    field('Категория', val('Супы', 'Выберите категорию'), 18, initial + 148 + (invalid ? 73 : 0), 324, { icon: 'down', placeholder: !populated }),
    field('Время, мин', val('25', '15'), 18, initial + 216 + (invalid ? 73 : 0), 156, { placeholder: !populated, error: invalid }),
    field('Порции', val('4', '2'), 186, initial + 216 + (invalid ? 73 : 0), 156, { placeholder: !populated }),
  ];
  const ingredientsTop = initial + 292 + (invalid ? 73 : 0);
  body.push(section('Ингредиенты', ingredientsTop));
  const formIngredients = populated ? [['Чечевица', '200', 'г'], ['Морковь', '1', 'шт.'], ['Вода', '1', 'л']] : [['Название ингредиента', '0', 'г']];
  formIngredients.forEach(([name, amount, unit], i) => {
    const top = ingredientsTop + 37 + i * 133;
    body.push(field('Ингредиент ' + (i + 1), name, 18, top, 324, { placeholder: !populated }),
      field('Количество', amount, 18, top + 65, 132, { placeholder: !populated }),
      field('Единица', unit, 160, top + 65, 123, { icon: 'down' }),
      tap('Удалить ингредиент', 291, top + 69, 48, 48, 'trash', null, populated ? 'rust' : 'muted'));
  });
  const afterIngredients = ingredientsTop + 37 + formIngredients.length * 133;
  body.push(button('Добавить ингредиент', 18, afterIngredients, 324, { tone: 'outline', icon: 'add' }));
  const stepsTop = afterIngredients + 69;
  body.push(section('Приготовление', stepsTop));
  const formSteps = populated ? steps : ['Опишите действие'];
  formSteps.forEach((step, i) => {
    const top = stepsTop + 38 + i * 132;
    body.push(field('Шаг ' + (i + 1), step, 18, top, 324, { h: 78, placeholder: !populated }),
      tap('Выше', 195, top + 78, 48, 43, 'up'), tap('Ниже', 243, top + 78, 48, 43, 'moveDown'),
      tap('Удалить шаг', 291, top + 78, 48, 43, 'trash', null, 'rust'));
  });
  const photosTop = stepsTop + 38 + formSteps.length * 132 + 72;
  body.push(button('Добавить шаг', 18, photosTop - 68, 324, { tone: 'outline', icon: 'add' }),
    section('Фото блюда', photosTop),
    ...(populated ? [P('lentil-soup-detail', 'Фото рецепта', 18, photosTop + 37, 324, 136, 12)] : []),
    button(populated ? 'Заменить фото' : 'Добавить фото', 18, photosTop + (populated ? 185 : 37), 324, { tone: 'outline', icon: 'photo' }),
    T('JPEG или PNG · до 5 МиБ · необязательно', 18, photosTop + (populated ? 242 : 94), 324, 'meta', { color: 'muted' }));
  let save = photosTop + (populated ? 272 : 128);
  if (attempt) {
    body.push(field('Результат приготовления', 'Что получилось в этот раз?', 18, save, 324, { h: 92, placeholder: true }));
    save += 110;
  }
  body.push(button(attempt ? 'Сохранить новую версию' : editing ? 'Сохранить изменения' : 'Опубликовать',
    18, save, 324, { to: invalid ? 'new-recipe' : attempt ? 'attempt' : editing ? 'my-recipes' : 'validation' }),
    B('Нижний отступ', 18, save + 63, 1, 1));
  return art(id, title, invalid ? 'Состояния' : attempt ? 'Группы и история' : 'Рецепты', [
    ...heading(invalid ? 'Новый рецепт' : editing ? 'Редактирование' : title,
      { back: invalid ? 'new-recipe' : editing ? 'my-recipes' : attempt ? 'attempt' : 'discard-form' }),
    scroll('Поля формы', 105, body),
  ], invalid ? { state: true } : {});
}

export const screens = [
  art('catalog', 'Каталог', 'Рецепты', [
    ...catalogControls(),
    scroll('Каталог рецептов', 211, [heroCard(10),
      miniCard('Овощной салат', 'vegetable-salad', '15 мин', 16, 308),
      miniCard('Сырники', 'syrniki', '25 мин', 188, 308)], 522), nav('catalog'),
  ]),
  art('recipe', 'Чечевичный суп', 'Рецепты', [
    tap('Назад в каталог', 10, 7, 48, 48, 'back', 'catalog'),
    tap('Сохранить в избранное', 302, 7, 48, 48, 'heart', 'favorites'),
    scroll('Страница рецепта', 62, [
      P('lentil-soup-detail', 'Фото чечевичного супа', 0, 0, 360, 210),
      T('Чечевичный\nсуп', 18, 225, 324, 'hero'), T('Автор: Анна', 18, 317, 324, 'meta', { color: 'muted' }),
      ...facts(348), copy('Лёгкий суп для всей семьи.', 383),
      ...ingredientList(423), ...cookingSteps(584),
      button('Оценки и отзывы', 18, 810, 324, { to: 'reviews' }),
      button('Редактировать рецепт', 18, 869, 324, { tone: 'outline', to: 'edit-recipe' }),
      B('Нижний отступ', 18, 930, 1, 1),
    ]),
  ]),
  art('favorites', 'Избранное', 'Рецепты', [
    ...heading('Избранное'),
    T('2 сохранённых рецепта', 18, 70, 324, 'meta', { color: 'muted' }),
    heroCard(108),
    dishRow('Сырники', 'syrniki', '25 мин · Завтраки', 410, null),
    nav('favorites'),
  ]),
  recipeForm('new-recipe', 'Новый рецепт'),
  recipeForm('edit-recipe', 'Редактировать рецепт', { editing: true }),
  art('my-recipes', 'Мои публикации', 'Рецепты', [
    ...heading('Мои публикации', { back: 'profile' }),
    dishRow('Чечевичный суп', 'lentil-soup-catalog', '25 мин · Супы · 1 оценка', 109, 'recipe'),
    button('Редактировать', 18, 215, 155, { tone: 'outline', to: 'edit-recipe' }),
    button('Новый рецепт', 184, 215, 158, { icon: 'add', to: 'new-recipe' }),
    nav('profile'),
  ]),
];

screens.push(art('reviews', 'Оценки и отзывы', 'Рецепты', [
  ...heading('Оценки и отзывы', { back: 'recipe' }),
  scroll('Рейтинг и отзывы', 104, [
    G('Общая оценка', 18, 0, 324, 85, [
      T('4,0', 15, 12, 72, 'hero', { color: 'pine' }),
      I('star', 89, 22, 18, 'rust', { filled: true }),
      T('Чечевичный суп', 124, 16, 187, 'card'),
      T('1 оценка', 124, 44, 187, 'meta', { color: 'muted' }),
    ], { color: 'soft', radius: 14 }),
    section('Ваша оценка', 108),
    ...Array.from({ length: 5 }, (_, i) => I('star', 18 + i * 43, 146, 26, 'rust', { filled: i < 4 })),
    field('Ваш отзыв', 'Поделитесь впечатлением', 18, 190, 324, { h: 86, placeholder: true }),
    button('Сохранить отзыв', 18, 288, 324),
    section('Отзывы', 363),
    G('Отзыв Михаила', 18, 403, 324, 148, [
      T('Михаил', 14, 12, 280, 'card'),
      T('Получился лёгким и сытным. Добавил немного паприки в конце.', 14, 46, 296),
      I('like', 14, 111, 20), T('2', 42, 112, 25, 'meta'),
      I('dislike', 85, 111, 20, 'muted'), T('0', 115, 112, 25, 'meta', { color: 'muted' }),
    ], { color: 'raised', border: 'rule', radius: 14 }),
  ]),
]));

function groupRow(name, subtitle, label, y, to, expired = false) {
  return G(name, 18, y, 324, 106, [
    B('Подложка значка', 12, 13, 42, 42, { color: expired ? 'field' : 'greenWash', radius: 11 }),
    I(expired ? 'lock' : 'group', 22, 23, 22, expired ? 'rust' : 'pine'),
    T(name, 66, 12, 223, 'card'), T(subtitle, 66, 41, 224, 'meta', { color: 'muted' }),
    T(label, 66, 70, 242, 'label', { color: expired ? 'rust' : 'pine' }),
    I('forward', 292, 29, 17),
  ], { color: 'raised', border: 'rule', radius: 14, to });
}

function listRow(title, subtitle, y, icon, to, { avatar, danger = false } = {}) {
  const offset = icon || avatar ? 59 : 0;
  const color = danger ? 'rust' : 'pine';
  const mark = avatar ? [
    B('Аватар', 0, 10, 42, 42, { color: 'greenWash', radius: 21 }),
    T(avatar, 0, 19, 42, 'card', { align: 'center', color }),
  ] : icon ? [
    B('Подложка значка', 0, 10, 40, 40, { color: danger ? 'redWash' : 'soft', radius: 11 }),
    I(icon, 10, 20, 20, color),
  ] : [];
  return G(title, 18, y, 324, 64, [
    ...mark,
    T(title, offset, subtitle ? 8 : 20, 301 - offset, 'btn', { color: danger ? 'rust' : 'ink' }),
    ...(subtitle ? [T(subtitle, offset, 31, 301 - offset, 'meta', { color: 'muted' })] : []),
    ...(to ? [I('forward', 303, 23, 18, color)] : []), line(0, 63),
  ], { to });
}

function versionRow(number, meta, result, y, to, parent) {
  const h = parent ? 137 : 114;
  return G('Попытка №' + number, 18, y, 324, h, [
    B('Маркер версии', 0, 6, 39, 36, { color: number === 2 ? 'pine' : 'soft', radius: 11 }),
    T('0' + number, 0, 13, 39, 'number', { color: number === 2 ? 'paper' : 'pine', align: 'center' }),
    T('Попытка №' + number, 53, 3, 220, 'card'),
    T(meta, 53, 31, 251, 'meta', { color: 'muted' }),
    T(result, 53, 59, 240, 'body'),
    ...(parent ? [T('На основе попытки №' + parent, 53, 106, 241, 'label', { color: 'rust' })] : []),
    I('forward', 302, 25, 18), line(53, h - 1, 271),
  ], { to });
}

function group(id, title, readonly = false) {
  return art(id, title, readonly ? 'Состояния' : 'Группы и история', [
    ...heading(title, { back: 'groups', compact: readonly, subtitle: readonly ? 'Приватная группа · создатель: Михаил' : 'Приватная группа · создатель: Анна' }),
    ...(readonly ? [notice('Только просмотр', 'Подписка создателя закончилась. История остаётся доступной.', 125, { icon: 'lock', h: 82 })] : []),
    button('Участники и приглашения', 18, readonly ? 220 : 126, 324, { tone: 'outline', icon: 'group', to: 'members' }),
    section('Разработки блюд', readonly ? 294 : 205),
    listRow('Чечевичный суп', '2 попытки приготовления', readonly ? 333 : 245, 'history', 'dish'),
    listRow('Сырники', '1 попытка приготовления', readonly ? 400 : 312, 'plate', null),
    ...(readonly ? [button('Выйти из группы', 18, 488, 324, { tone: 'danger', to: 'leave-group' })] :
      [button('Новая разработка блюда', 18, 398, 324, { icon: 'add', to: 'new-dish-dialog' })]),
    nav('groups'),
  ], readonly ? { state: true } : {});
}

screens.push(
  art('groups', 'Мои группы', 'Группы и история', [
    ...heading('Мои группы'),
    button('Создать группу', 18, 83, 324, { icon: 'add', to: 'new-group-dialog' }),
    listRow('Входящие приглашения', '1 приглашение', 146, 'mail', 'invitations'),
    groupRow('Семейная кухня', '3 участника · 2 блюда', 'Подписка активна', 235, 'group'),
    groupRow('Кухня выходного дня', '2 участника · 2 блюда', 'Только просмотр', 354, 'group-readonly', true),
    nav('groups'),
  ]),
  group('group', 'Семейная кухня'),
  art('dish', 'История блюда', 'Группы и история', [
    ...heading('История блюда', { back: 'group' }),
    G('Чечевичный суп', 18, 107, 324, 148, [
      P('lentil-soup-catalog', 'Фото блюда', 0, 0, 120, 148),
      T('Чечевичный\nсуп', 136, 19, 175, 'section'),
      T('Семейная кухня', 136, 87, 178, 'meta', { color: 'muted' }),
      T('2 сохранённые версии', 136, 112, 178, 'label', { color: 'pine' }),
    ], { clip: true, color: 'soft', radius: 14 }),
    section('Попытки приготовления', 278),
    versionRow(1, 'Анна · 14 ноября', 'Мягкий вкус, но не хватило специй.', 323, 'attempt-original'),
    versionRow(2, 'Михаил · 17 ноября', 'Добавил паприку. Вкус стал насыщеннее.', 451, 'attempt', 1),
    button('Новая попытка', 18, 617, 324, { icon: 'add', to: 'new-attempt' }),
  ]),
  art('attempt', 'Попытка №2', 'Группы и история', [
    ...heading('Попытка №2', { back: 'dish', subtitle: 'Михаил · 17 ноября · Семейная кухня' }),
    scroll('Сохранённая версия блюда', 119, [
      P('lentil-soup-detail', 'Фото блюда', 18, 1, 324, 169, 13),
      T('Чечевичный суп', 18, 187, 324, 'section'), ...facts(224, '25 мин', '4 порции', null),
      section('Результат приготовления', 264),
      copy('Добавил немного паприки в конце. Вкус стал насыщеннее.', 302),
      listRow('Исходная попытка №1', 'Анна · 14 ноября', 361, 'history', 'attempt-original'),
      ...ingredientList(448), ...cookingSteps(615),
      notice('Сохранённая версия', 'Изменения можно внести в новой попытке.', 842, { icon: 'lock', h: 66 }),
      button('Создать вариант на основе этой', 18, 925, 324, { to: 'new-attempt' }),
      B('Нижний отступ', 18, 990, 1, 1),
    ]),
  ]),
  recipeForm('new-attempt', 'Новая попытка', { attempt: true }),
  art('members', 'Участники', 'Группы и история', [
    ...heading('Участники', { back: 'group', subtitle: 'Семейная кухня · 3 участника' }),
    listRow('Анна', '@anna · Создатель', 121, null, null, { avatar: 'А' }),
    listRow('Михаил', '@mikhail · Участник', 186, null, 'remove-member', { avatar: 'М' }),
    listRow('Ольга', '@olga · Участник', 251, null, 'remove-member', { avatar: 'О' }),
    section('Пригласить участника', 339),
    field('Логин пользователя', 'Например, ivan', 18, 379, 324, { placeholder: true }),
    button('Отправить приглашение', 18, 447, 324, { icon: 'mail', to: 'invite-sent' }),
    section('Отправленные приглашения', 526),
    listRow('@ivan', 'Ожидает ответа', 591, 'clock'),
  ]),
  art('invitations', 'Приглашения', 'Группы и история', [
    ...heading('Приглашения', { back: 'groups' }),
    G('Приглашение в группу', 18, 110, 324, 183, [
      I('mail', 16, 16, 23), T('Семейная кухня', 54, 14, 250, 'card'),
      T('Анна приглашает вас в приватную группу.', 16, 59, 292),
      button('Принять', 16, 112, 140, { to: 'group' }),
      button('Отклонить', 168, 112, 140, { tone: 'outline', to: 'empty-invitations' }),
    ], { color: 'raised', radius: 15, border: 'rule' }),
  ]),
);

function empty(title, detail, icon, y, action) {
  return G(title, 18, y, 324, action ? 211 : 154, [
    B('Подложка значка', 143, 0, 38, 38, { color: 'greenWash', radius: 11 }),
    I(icon, 152, 9, 20),
    T(title, 0, 52, 324, 'section', { align: 'center' }),
    T(detail, 24, 90, 276, 'body', { color: 'muted', align: 'center' }),
    ...(action ? [button(action.label, 48, 157, 228, { to: action.to })] : []),
  ]);
}

function state(id, title, nodes) {
  return art(id, title, 'Состояния', nodes, { state: true });
}

function confirmation(id, shortTitle, backgroundId, title, detail, yes, to, no = backgroundId) {
  return dialog(id, shortTitle, backgroundId, title, [
    T(detail, 18, 89, 270),
    button('Отмена', 18, 163, 126, { tone: 'outline', to: no }),
    button(yes, 155, 163, 131, { tone: 'danger', to }),
  ], 232);
}

function dialog(id, shortTitle, backgroundId, title, children, h, { anchored = false } = {}) {
  const bg = screens.find((screen) => screen.id === backgroundId);
  const removeLinks = (nodes) => nodes.map(({ to, children: nested, ...node }) =>
    ({ ...node, ...(nested ? { children: removeLinks(nested) } : {}) }));
  const w = anchored ? 360 : 304;
  const x = anchored ? 0 : 28;
  const y = anchored ? 800 - h : Math.floor((800 - h) / 2);
  return state(id, shortTitle, [
    ...removeLinks(bg.nodes),
    B('Затемнение', 0, 0, 360, 800, { color: 'veil', opacity: 0.35 }),
    G(title, x, y, w, h, [
      T(title, 18, 20, w - 60, 'section'),
      tap('Закрыть', w - 49, 11, 42, 44, 'close', backgroundId), ...children,
    ], { color: 'paper', border: 'rule', radius: 20 }),
  ]);
}

screens.push(
  group('group-readonly', 'Кухня выходного дня', true),
  recipeForm('validation', 'Проверка формы', { invalid: true }),
  state('catalog-soups', 'Каталог · супы', [
    ...catalogControls({ category: 'Супы' }), heroCard(221), nav('catalog'),
  ]),
  state('catalog-quick', 'Каталог · до 15 минут', [
    ...catalogControls({ time: true }),
    chip('До 15 мин', 18, 214, 94, true, 'filters'),
    dishRow('Овощной салат', 'vegetable-salad', '15 мин · Салаты · 5,0', 269), nav('catalog'),
  ]),
  state('empty-catalog', 'Пустая выдача', [
    ...catalogControls({ query: 'матча' }),
    empty('Рецепты не найдены', 'Попробуйте другой запрос или сбросьте фильтры.', 'search', 303, { label: 'Сбросить фильтры', to: 'catalog' }),
    nav('catalog'),
  ]),
  state('empty-favorites', 'Пустое избранное', [
    ...heading('Избранное'),
    empty('Пока ничего нет', 'Нажмите сердце на странице рецепта, чтобы сохранить его здесь.', 'heart', 244,
      { label: 'Перейти в каталог', to: 'catalog' }), nav('favorites'),
  ]),
  state('empty-groups', 'Пустые группы', [
    ...heading('Мои группы'),
    listRow('Входящие приглашения', null, 85, 'mail', 'invitations'),
    empty('Пока нет групп', 'Создайте группу или примите приглашение от друзей.', 'group', 250,
      { label: 'Создать группу', to: 'new-group-dialog' }), nav('groups'),
  ]),
  state('empty-invitations', 'Нет приглашений', [
    ...heading('Приглашения', { back: 'groups' }),
    empty('Новых приглашений нет', 'Когда вас пригласят в группу, приглашение появится здесь.', 'mail', 249),
  ]),
  state('profile-guest', 'Профиль гостя', [
    ...heading('Профиль'),
    P('lentil-soup-detail', 'Фото блюда', 18, 83, 324, 162, 14),
    section('Войдите в аккаунт', 274),
    copy('Сохраняйте рецепты, публикуйте свои блюда и участвуйте в приватных группах.', 315),
    button('Войти', 18, 396, 324, { to: 'login' }),
    button('Создать аккаунт', 18, 456, 324, { tone: 'outline', to: 'register' }),
    listRow('Подключение к серверу', null, 523, 'wifi', 'connection'),
    nav('profile'),
  ]),
  state('network', 'Ошибка подключения', [
    ...heading('Подключение\nк серверу', { back: 'profile' }),
    notice('Сервер не отвечает', 'Проверьте адрес и сеть. Введённые данные сохранены.', 141, { icon: 'alert', color: 'redWash', h: 82 }),
    field('Адрес сервера', 'http://10.0.2.2:8000', 18, 244, 324),
    button('Повторить', 18, 316, 324, { to: 'connection' }),
  ]),
  state('attempt-original', 'Исходная попытка №1', [
    ...heading('Попытка №1', { back: 'attempt', subtitle: 'Анна · 14 ноября · Семейная кухня' }),
    scroll('Исходная попытка', 119, [
      P('lentil-soup-catalog', 'Фото блюда', 18, 1, 324, 169, 13),
      section('Чечевичный суп', 188), ...facts(225, '25 мин', '4 порции', null),
      section('Результат приготовления', 265),
      copy('Мягкий вкус, но не хватило специй.', 303),
      ...ingredientList(359), ...cookingSteps(526),
      button('Создать вариант на основе этой', 18, 759, 324, { to: 'new-attempt' }),
      B('Нижний отступ', 18, 824, 1, 1),
    ]),
  ]),
  state('invite-sent', 'Приглашение отправлено', [
    ...heading('Участники', { back: 'group', subtitle: 'Семейная кухня · 3 участника' }),
    listRow('Анна', '@anna · Создатель', 121, null, null, { avatar: 'А' }),
    listRow('Михаил', '@mikhail · Участник', 186, null, 'remove-member', { avatar: 'М' }),
    listRow('Ольга', '@olga · Участник', 251, null, 'remove-member', { avatar: 'О' }),
    notice('Приглашение отправлено', '@ivan получит приглашение в приложении.', 340, { h: 66 }),
    listRow('@ivan', 'Ожидает ответа', 430, 'clock'),
    button('Пригласить ещё', 18, 523, 324, { tone: 'outline', icon: 'mail', to: 'members' }),
  ]),
  state('subscription-inactive', 'Подписка неактивна', [
    ...heading('Подписка', { back: 'profile' }),
    notice('Подписка неактивна', 'Ранее сохранённые материалы доступны для просмотра.', 114, { icon: 'lock', color: 'soft', h: 82 }),
    button('Активировать на 30 дней', 18, 219, 324, { to: 'subscription' }),
    T('Демонстрационная подписка. Деньги не списываются.', 18, 282, 324, 'meta', { color: 'muted' }),
    section('Что даёт подписка', 344),
    copy('Можно создавать приватные группы и сохранять новые попытки приготовления.', 384),
  ]),
);

function appendDialogs() {
  screens.push(dialog('filters', 'Фильтр по времени', 'catalog', 'Время приготовления', [
    ...[['Любое время', 'catalog'], ['До 15 минут', 'catalog-quick'], ['До 30 минут', null], ['До 60 минут', null]]
      .map(([label, to], i) => G(label, 18, 67 + i * 47, 324, 47, [
        B('Радиокнопка', 1, 12, 18, 18, { radius: 9, border: i === 0 ? 'pine' : 'border', color: 'paper' }),
        ...(i === 0 ? [B('Выбрано', 6, 17, 8, 8, { radius: 4, color: 'pine' })] : []),
        T(label, 31, 11, 278), line(0, 46),
      ], { to })),
    button('Применить', 18, 268, 324, { to: 'catalog' }),
  ], 334, { anchored: true }),
  dialog('new-group-dialog', 'Создание группы', 'groups', 'Новая группа', [
    field('Название', 'Например, Семейная кухня', 18, 76, 268, { placeholder: true }),
    field('Описание · необязательно', 'Для чего нужна группа?', 18, 144, 268, { h: 72, placeholder: true }),
    button('Отмена', 18, 232, 121, { tone: 'outline', to: 'groups' }),
    button('Создать', 153, 232, 133, { to: 'group' }),
  ], 298),
  dialog('new-dish-dialog', 'Создание блюда', 'group', 'Новая разработка\nблюда', [
    field('Название блюда', 'Например, чечевичный суп', 18, 105, 268, { placeholder: true }),
    button('Отмена', 18, 179, 121, { tone: 'outline', to: 'group' }),
    button('Создать', 153, 179, 133, { to: 'dish' }),
  ], 245),
  confirmation('remove-member', 'Исключение участника', 'members', 'Исключить участника?',
    'Михаил потеряет доступ к группе. Его попытки останутся в истории.', 'Исключить', 'members'),
  confirmation('leave-group', 'Выход из группы', 'group-readonly', 'Выйти из группы?',
    'Ваши попытки останутся в истории. Для возвращения понадобится приглашение.', 'Выйти', 'groups'),
  confirmation('logout', 'Выход из аккаунта', 'profile', 'Выйти из аккаунта?',
    'Приватные данные будут очищены с устройства.', 'Выйти', 'profile-guest'),
  confirmation('discard-form', 'Отмена заполнения', 'new-recipe', 'Отменить заполнение?',
    'Несохранённые изменения будут потеряны.', 'Отменить', 'catalog'),
  confirmation('expire', 'Завершение подписки', 'subscription', 'Завершить\nподписку?',
    'В ваших группах будет доступен только просмотр. Подписку можно активировать снова.', 'Завершить', 'subscription-inactive'),
  );
}

function accountForm(register) {
  const id = register ? 'register' : 'login';
  const title = register ? 'Регистрация' : 'Вход';
  const submitY = register ? 419 : 354;
  return art(id, title, 'Аккаунт', [
    tap('Назад', 6, 1, 48, 44, 'back', register ? 'login' : 'profile-guest'),
    P('lentil-soup-detail', 'Кулинарная фотография', 18, 57, 324, 108, 13),
    T(title, 18, 183, 324, 'title'),
    field('Логин', 'Ваш логин', 18, 235, 324, { placeholder: true }),
    ...(register ? [field('Имя', 'Как к вам обращаться?', 18, 300, 324, { placeholder: true })] : []),
    field('Пароль', 'Введите пароль', 18, register ? 365 : 300, 324, { placeholder: true, icon: 'eye' }),
    button(register ? 'Зарегистрироваться' : 'Войти', 18, submitY + 14, 324, { to: 'profile' }),
    button(register ? 'У меня уже есть аккаунт' : 'Создать аккаунт', 18, submitY + 74, 324, { tone: 'outline', to: register ? 'login' : 'register' }),
    listRow('Продолжить как гость', null, submitY + 140, 'user', 'catalog'),
    listRow('Настроить подключение', null, submitY + 205, 'wifi', 'connection'),
  ]);
}

screens.push(
  accountForm(false), accountForm(true),
  art('profile', 'Профиль', 'Аккаунт', [
    ...heading('Профиль'),
    G('Аккаунт Анны', 18, 84, 324, 105, [
      B('Аватар', 14, 17, 64, 64, { color: 'pine', radius: 32 }),
      T('А', 14, 30, 64, 'title', { align: 'center', color: 'paper' }),
      T('Анна', 94, 21, 213, 'section'),
      T('@anna', 94, 57, 205, 'meta', { color: 'muted' }),
    ], { color: 'soft', radius: 14 }),
    listRow('Мои публикации', '1 опубликованный рецепт', 208, 'list', 'my-recipes'),
    listRow('Приглашения', 'Входящие приглашения в группы', 274, 'mail', 'invitations'),
    listRow('Подписка', 'Активна', 340, 'check', 'subscription'),
    listRow('Подключение к серверу', null, 406, 'wifi', 'connection'),
    listRow('Выйти из аккаунта', null, 472, 'power', 'logout', { danger: true }),
    T('Версия приложения 1.0.0', 18, 559, 324, 'meta', { color: 'muted' }),
    nav('profile'),
  ]),
  art('subscription', 'Подписка', 'Аккаунт', [
    ...heading('Подписка', { back: 'profile' }),
    G('Активная подписка', 18, 109, 324, 152, [
      I('check', 17, 16, 21, 'paper'), T('Подписка активна', 47, 15, 252, 'label', { color: 'paper' }),
      T('Создавайте группы\nи новые попытки', 17, 54, 286, 'section', { color: 'paper' }),
      T('Действует до 16 декабря', 17, 121, 287, 'meta', { color: 'paper' }),
    ], { color: 'pine', radius: 15 }),
    copy('Приглашённым участникам своя подписка не нужна.', 280),
    button('Продлить на 30 дней', 18, 340, 324, { to: 'subscription' }),
    T('Демонстрационная подписка. Деньги не списываются.', 18, 403, 324, 'meta', { color: 'muted' }),
    section('После окончания', 457),
    copy('История и управление участниками останутся доступны. Новые блюда и попытки можно добавить после продления.', 499),
    button('Завершить подписку сейчас', 18, 589, 324, { tone: 'danger', to: 'expire' }),
  ]),
  art('connection', 'Подключение к серверу', 'Аккаунт', [
    ...heading('Подключение\nк серверу', { back: 'profile' }),
    notice('Адрес учебной среды', 'Для Android-эмулятора используйте адрес 10.0.2.2 и порт 8000.', 140, { icon: 'wifi', h: 84 }),
    field('Адрес сервера', 'http://10.0.2.2:8000', 18, 244, 324),
    button('Проверить и сохранить', 18, 316, 324, { to: 'network' }),
    T('Адрес должен начинаться с http:// или https://.', 18, 383, 324, 'meta', { color: 'muted' }),
  ]),
);

appendDialogs();

const groupOrder = ['Рецепты', 'Группы и история', 'Аккаунт', 'Состояния'];
screens.sort((a, b) => groupOrder.indexOf(a.group) - groupOrder.indexOf(b.group));
