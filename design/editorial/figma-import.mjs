// The build embeds the shared design and photos above this Figma plugin entry point.
const rgb = (hex) => ({
  r: parseInt(hex.slice(1, 3), 16) / 255,
  g: parseInt(hex.slice(3, 5), 16) / 255,
  b: parseInt(hex.slice(5, 7), 16) / 255,
});

async function main() {
  const { screens, palette, typography, photos, icons } = DESIGN;
  const marker = 'recipe-editorial-complete-v1';
  const previous = figma.root.children.find((page) => page.getPluginData('design') === marker);
  if (previous) {
    await figma.setCurrentPageAsync(previous);
    figma.closePlugin('Полный макет уже есть в этом файле.');
    return;
  }

  const type = Object.fromEntries(await Promise.all(Object.entries(typography).map(async ([key, [family, style, size, leading]]) => {
    let font = { family, style };
    try {
      await figma.loadFontAsync(font);
    } catch {
      font = { family: 'Roboto', style };
      await figma.loadFontAsync(font);
    }
    return [key, { font, size, leading }];
  })));

  const collectionName = 'Мои рецепты · Кулинарный журнал · полный комплект';
  const existingTheme = (await figma.variables.getLocalVariableCollectionsAsync()).find((item) => item.name === collectionName);
  const collection = existingTheme || figma.variables.createVariableCollection(collectionName);
  const existingColors = await Promise.all(collection.variableIds.map((id) => figma.variables.getVariableByIdAsync(id)));
  const variables = {};
  for (const [key, color] of Object.entries(palette)) {
    const variable = existingColors.find((item) => item && item.name === key) || figma.variables.createVariable(key, collection, 'COLOR');
    variable.setValueForMode(collection.defaultModeId, rgb(color));
    variables[key] = variable;
  }
  const paint = (key) => figma.variables.setBoundVariableForPaint({ type: 'SOLID', color: rgb(palette[key]) }, 'color', variables[key]);
  const hashes = {};
  for (const [name, encoded] of Object.entries(photos)) hashes[name] = figma.createImage(figma.base64Decode(encoded)).hash;

  const page = figma.createPage();
  page.name = 'Кулинарный журнал · полный дизайн';
  try {
    await figma.setCurrentPageAsync(page);
    const inventory = figma.createFrame();
    inventory.name = 'Компоненты';
    inventory.resize(540, 72);
    inventory.x = -624;
    inventory.y = 80;
    inventory.fills = [paint('paper')];
    inventory.cornerRadius = 16;
    const components = new Map();
    const frames = new Map();
    const links = [];
    const childrenOf = (node) => node.children || [];

    function setPaint(layer, node) {
      if (node.color) layer.fills = [paint(node.color)];
      else layer.fills = [];
      if (node.border) {
        layer.strokes = [paint(node.border)];
        layer.strokeWeight = 1;
        layer.strokeAlign = 'INSIDE';
      }
      if (node.radius) layer.cornerRadius = node.radius;
    }

    function text(layer, node) {
      const format = type[node.style];
      layer.fontName = format.font;
      layer.fontSize = format.size;
      layer.lineHeight = { unit: 'PIXELS', value: format.leading };
      layer.textAlignHorizontal = (node.align || 'left').toUpperCase();
      layer.characters = node.value;
      layer.resize(node.w, layer.height);
      layer.textAutoResize = 'HEIGHT';
      layer.fills = [paint(node.color || 'ink')];
    }

    function setGeometry(layer, node, parent) {
      parent.appendChild(layer);
      layer.name = node.name;
      layer.x = node.x;
      layer.y = node.y;
      if (node.opacity !== undefined) layer.opacity = node.opacity;
    }

    function layout(node, parent, asMaster = false) {
      let layer;
      if (node.role && !asMaster) return instance(node, parent);
      if (node.type === 'text') {
        layer = figma.createText();
        text(layer, node);
      } else if (node.type === 'icon') {
        layer = figma.createNodeFromSvg(icons[node.icon][node.color][node.filled ? 'filled' : 'line']);
        layer.rescale(node.w / 24);
      } else if (node.type === 'frame') {
        layer = asMaster ? figma.createComponent() : figma.createFrame();
        layer.resize(node.w, node.h);
        setPaint(layer, node);
        layer.clipsContent = Boolean(node.clip);
        if (node.scroll || node.horizontal) layer.overflowDirection = node.scroll ? 'VERTICAL' : 'HORIZONTAL';
        for (const child of childrenOf(node)) layout(child, layer);
      } else {
        layer = figma.createRectangle();
        layer.resize(node.w, node.h);
        setPaint(layer, node);
        if (node.type === 'photo') layer.fills = [{ type: 'IMAGE', scaleMode: 'FILL', imageHash: hashes[node.asset] }];
      }
      setGeometry(layer, node, parent);
      if (node.to && !asMaster) links.push([layer, node.to]);
      return layer;
    }

    function instance(node, parent) {
      const types = JSON.stringify(childrenOf(node).map((child) => [
        child.type, child.x, child.y, child.w, child.h, child.style, child.color, child.icon, child.align,
      ]));
      const id = [node.role, node.w, node.h, node.color, node.border, types].join('|');
      let master = components.get(id);
      if (!master) {
        master = layout({ ...node, name: node.role, x: 22, y: inventory.height - 12, to: undefined }, inventory, true);
        inventory.resize(540, inventory.height + master.height + 16);
        components.set(id, master);
      }
      const layer = master.createInstance();
      setGeometry(layer, node, parent);
      childrenOf(node).forEach((child, i) => {
        if (child.type === 'text') {
          layer.children[i].characters = child.value;
          layer.children[i].name = child.name;
        }
      });
      if (node.to) links.push([layer, node.to]);
      return layer;
    }

    const groups = [...new Set(screens.map((screen) => screen.group))];
    let y = 0;
    for (const group of groups) {
      const items = screens.filter((screen) => screen.group === group);
      const label = layout({ type: 'text', name: group, value: group, x: 0, y, w: 555, style: 'title' }, page);
      label.name = group;
      items.forEach((screen, i) => {
        const left = (i % 5) * 410;
        const top = y + 84 + Math.floor(i / 5) * 866;
        const label = layout({ type: 'text', name: 'Подпись · ' + screen.title, value: screen.title,
          x: left, y: top - 28, w: 360, style: 'label', color: 'muted' }, page);
        label.name = 'Подпись · ' + screen.title;
        const frame = layout({ type: 'frame', name: screen.title, x: left, y: top, w: 360, h: 800,
          color: 'paper', clip: true, children: screen.nodes }, page);
        frames.set(screen.id, frame);
      });
      y += 100 + Math.ceil(items.length / 5) * 866;
    }

    for (const [layer, id] of links) {
      await layer.setReactionsAsync([{ trigger: { type: 'ON_CLICK' },
        actions: [{ type: 'NODE', navigation: 'NAVIGATE', destinationId: frames.get(id).id, transition: null }],
      }]);
    }
    page.flowStartingPoints = [{ nodeId: frames.get('catalog').id, name: 'Мои рецепты' }];
    page.setPluginData('design', marker);
    figma.viewport.scrollAndZoomIntoView([...frames.values()].slice(0, 5));
    const count = screens.filter((screen) => !screen.state).length;
    figma.closePlugin('Готово. Основных экранов: ' + count + '. Дополнительных состояний: ' + (screens.length - count) + '.');
  } catch (error) {
    page.remove();
    throw error;
  }
}

main().catch((error) => figma.closePlugin('Импорт остановлен. ' + error.message));
