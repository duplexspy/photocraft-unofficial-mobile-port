// Virtual Laptop Keyboard for PhotoCraft Pocket Android & Mobile Web
(function () {
  'use strict';

  // State
  const state = {
    visible: false,
    transparent: false,
    ctrl: false,
    alt: false,
    shift: false,
    meta: false,
    capsLock: false,
    ctrlLocked: false,
    altLocked: false,
    shiftLocked: false,
    metaLocked: false,
    currentTab: 'tools', // 'tools' | 'qwerty' | 'shortcuts'
  };

  const canvasId = 'photocraft_canvas';

  function getCanvas() {
    return document.getElementById(canvasId) || document.querySelector('canvas') || document.body;
  }

  // Dual Dispatch: DOM KeyboardEvent
  function sendKeyEvent(action, keyName, codeName, keyCodeVal, isChar) {
    const isDown = action === 'keydown';
    const target = getCanvas();

    const effectiveShift = state.shift || (state.capsLock && isChar);
    const effectiveCtrl = state.ctrl;
    const effectiveAlt = state.alt;
    const effectiveMeta = state.meta;

    const eventInit = {
      key: keyName,
      code: codeName,
      keyCode: keyCodeVal,
      which: keyCodeVal,
      charCode: isDown && isChar && keyName.length === 1 ? keyName.charCodeAt(0) : 0,
      bubbles: true,
      cancelable: true,
      composed: true,
      ctrlKey: effectiveCtrl,
      altKey: effectiveAlt,
      shiftKey: effectiveShift,
      metaKey: effectiveMeta,
    };

    const evt = new KeyboardEvent(action, eventInit);
    try {
      target.dispatchEvent(evt);
      window.dispatchEvent(evt);
      document.dispatchEvent(evt);
    } catch (e) {
      console.warn('Dispatch event error:', e);
    }
  }

  // Send full key press (down then up)
  function sendKeyPress(keyName, codeName, keyCodeVal, isChar) {
    sendKeyEvent('keydown', keyName, codeName, keyCodeVal, isChar);
    setTimeout(() => {
      sendKeyEvent('keyup', keyName, codeName, keyCodeVal, isChar);
      // If modifiers were latched (not locked), unlatch them
      if (state.ctrl && !state.ctrlLocked) { state.ctrl = false; }
      if (state.alt && !state.altLocked) { state.alt = false; }
      if (state.shift && !state.shiftLocked) { state.shift = false; }
      if (state.meta && !state.metaLocked) { state.meta = false; }
      updateModifierUI();
    }, 20);
  }

  // Modifier latching / locking
  function toggleModifier(modName) {
    const lockKey = modName + 'Locked';
    if (!state[modName]) {
      // Step 1: Latch (one-shot)
      state[modName] = true;
      state[lockKey] = false;
      sendKeyEvent('keydown', modName === 'ctrl' ? 'Control' : (modName === 'alt' ? 'Alt' : (modName === 'shift' ? 'Shift' : 'Meta')),
        modName === 'ctrl' ? 'ControlLeft' : (modName === 'alt' ? 'AltLeft' : (modName === 'shift' ? 'ShiftLeft' : 'MetaLeft')), 0, false);
    } else if (state[modName] && !state[lockKey]) {
      // Step 2: Lock (stays on until pressed again)
      state[lockKey] = true;
    } else {
      // Step 3: Turn off
      state[modName] = false;
      state[lockKey] = false;
      sendKeyEvent('keyup', modName === 'ctrl' ? 'Control' : (modName === 'alt' ? 'Alt' : (modName === 'shift' ? 'Shift' : 'Meta')),
        modName === 'ctrl' ? 'ControlLeft' : (modName === 'alt' ? 'AltLeft' : (modName === 'shift' ? 'ShiftLeft' : 'MetaLeft')), 0, false);
    }
    updateModifierUI();
  }

  function updateModifierUI() {
    ['ctrl', 'alt', 'shift', 'meta'].forEach(mod => {
      const el = document.getElementById('pc-key-' + mod);
      if (!el) return;
      el.classList.remove('pc-mod-latched', 'pc-mod-locked');
      if (state[mod + 'Locked']) {
        el.classList.add('pc-mod-locked');
      } else if (state[mod]) {
        el.classList.add('pc-mod-latched');
      }
    });

    const capsEl = document.getElementById('pc-key-caps');
    if (capsEl) {
      if (state.capsLock) {
        capsEl.classList.add('pc-mod-locked');
      } else {
        capsEl.classList.remove('pc-mod-locked');
      }
    }
  }

  // Send combination of keys (e.g. Ctrl+Z)
  function sendCombo(comboStr) {
    const parts = comboStr.split('+');
    const hasCtrl = parts.includes('Ctrl');
    const hasShift = parts.includes('Shift');
    const hasAlt = parts.includes('Alt');
    const hasMeta = parts.includes('Meta');
    const mainKey = parts[parts.length - 1];

    if (hasCtrl) sendKeyEvent('keydown', 'Control', 'ControlLeft', 17, false);
    if (hasShift) sendKeyEvent('keydown', 'Shift', 'ShiftLeft', 16, false);
    if (hasAlt) sendKeyEvent('keydown', 'Alt', 'AltLeft', 18, false);
    if (hasMeta) sendKeyEvent('keydown', 'Meta', 'MetaLeft', 91, false);

    const code = 'Key' + mainKey.toUpperCase();
    const keyCode = mainKey.charCodeAt(0);
    sendKeyEvent('keydown', mainKey.toLowerCase(), code, keyCode, true);

    setTimeout(() => {
      sendKeyEvent('keyup', mainKey.toLowerCase(), code, keyCode, true);
      if (hasMeta) sendKeyEvent('keyup', 'Meta', 'MetaLeft', 91, false);
      if (hasAlt) sendKeyEvent('keyup', 'Alt', 'AltLeft', 18, false);
      if (hasShift) sendKeyEvent('keyup', 'Shift', 'ShiftLeft', 16, false);
      if (hasCtrl) sendKeyEvent('keyup', 'Control', 'ControlLeft', 17, false);
    }, 25);
  }

  // Build UI
  function toggleHorizontalMode() {
    if (window.AndroidBridge && window.AndroidBridge.toggleHorizontalMode) {
      window.AndroidBridge.toggleHorizontalMode();
    } else if (screen.orientation && screen.orientation.lock) {
      if (screen.orientation.type.startsWith('portrait')) {
        screen.orientation.lock('landscape').catch(() => {});
      } else {
        screen.orientation.unlock();
      }
    }
  }
  window.toggleHorizontalMode = toggleHorizontalMode;

  function createKeyboardUI() {
    if (document.getElementById('pc-keyboard-container')) return;

    const container = document.createElement('div');
    container.id = 'pc-keyboard-container';
    container.className = 'pc-kb-hidden';

    // Header
    const header = document.createElement('div');
    header.className = 'pc-kb-header';
    header.innerHTML = `
      <div class="pc-kb-header-left">
        <span>PhotoCraft Pocket</span>
        <span style="color:#718096;font-size:10px;font-weight:normal;">by duplexspy</span>
        <a href="https://discord.gg/xyTRSa9SK" target="_blank" style="color:#7289da;text-decoration:none;font-size:10px;padding:1px 5px;background:rgba(114,137,218,0.2);border-radius:3px;font-weight:normal;">Discord</a>
        <a href="https://t.me/+hAhK5AnoAvI3Y2U1" target="_blank" style="color:#29b6f6;text-decoration:none;font-size:10px;padding:1px 5px;background:rgba(41,182,246,0.2);border-radius:3px;font-weight:normal;">Telegram</a>
      </div>
      <div class="pc-kb-header-right">
        <button class="pc-kb-header-btn" id="pc-kb-btn-rotate" title="Toggle Full Screen Horizontal Mode">⛶ Horizontal Mode</button>
        <button class="pc-kb-header-btn" id="pc-kb-btn-trans">50% Trans</button>
        <button class="pc-kb-header-btn" id="pc-kb-btn-close">✕ Close</button>
      </div>
    `;
    container.appendChild(header);

    // Tab buttons
    const tabs = document.createElement('div');
    tabs.className = 'pc-kb-tabs';
    tabs.innerHTML = `
      <button class="pc-kb-tab active" data-tab="tools">🎨 Photo Tools</button>
      <button class="pc-kb-tab" data-tab="shortcuts">⚡ Quick Actions</button>
      <button class="pc-kb-tab" data-tab="qwerty">⌨ Full Laptop</button>
    `;
    container.appendChild(tabs);

    // Body
    const body = document.createElement('div');
    body.id = 'pc-kb-body';
    body.className = 'pc-kb-body';
    container.appendChild(body);

    document.body.appendChild(container);

    // Header events
    document.getElementById('pc-kb-btn-rotate').addEventListener('click', toggleHorizontalMode);
    document.getElementById('pc-kb-btn-close').addEventListener('click', hideVirtualKeyboard);
    document.getElementById('pc-kb-btn-trans').addEventListener('click', () => {
      state.transparent = !state.transparent;
      container.classList.toggle('pc-kb-transparent', state.transparent);
      document.getElementById('pc-kb-btn-trans').textContent = state.transparent ? 'Solid' : '50% Trans';
    });

    // Tab clicks
    tabs.querySelectorAll('.pc-kb-tab').forEach(tab => {
      tab.addEventListener('click', () => {
        tabs.querySelectorAll('.pc-kb-tab').forEach(t => t.classList.remove('active'));
        tab.classList.add('active');
        state.currentTab = tab.dataset.tab;
        renderTabContent();
      });
    });

    renderTabContent();
  }

  function renderTabContent() {
    const body = document.getElementById('pc-kb-body');
    if (!body) return;
    body.innerHTML = '';

    if (state.currentTab === 'tools') {
      renderToolsTab(body);
    } else if (state.currentTab === 'shortcuts') {
      renderShortcutsTab(body);
    } else {
      renderQwertyTab(body);
    }
  }

  // 1. Photo Tools Tab
  function renderToolsTab(body) {
    const rows = [
      [
        { name: 'Move (V)', key: 'v', code: 'KeyV', kc: 86 },
        { name: 'Marquee (M)', key: 'm', code: 'KeyM', kc: 77 },
        { name: 'Lasso (L)', key: 'l', code: 'KeyL', kc: 76 },
        { name: 'Wand (W)', key: 'w', code: 'KeyW', kc: 87 },
        { name: 'Crop (C)', key: 'c', code: 'KeyC', kc: 67 },
      ],
      [
        { name: 'Eyedrop (I)', key: 'i', code: 'KeyI', kc: 73 },
        { name: 'Brush (B)', key: 'b', code: 'KeyB', kc: 66 },
        { name: 'Eraser (E)', key: 'e', code: 'KeyE', kc: 69 },
        { name: 'Fill/Grad (G)', key: 'g', code: 'KeyG', kc: 71 },
        { name: 'Pen (P)', key: 'p', code: 'KeyP', kc: 80 },
      ],
      [
        { name: 'Type (T)', key: 't', code: 'KeyT', kc: 84 },
        { name: 'Hand (H)', key: 'h', code: 'KeyH', kc: 72 },
        { name: 'Zoom (Z)', key: 'z', code: 'KeyZ', kc: 90 },
        { name: 'Brush - [', key: '[', code: 'BracketLeft', kc: 219 },
        { name: 'Brush + ]', key: ']', code: 'BracketRight', kc: 221 },
      ],
      [
        { name: 'Reset Col (D)', key: 'd', code: 'KeyD', kc: 68 },
        { name: 'Swap Col (X)', key: 'x', code: 'KeyX', kc: 88 },
        { name: 'Space (Pan)', key: ' ', code: 'Space', kc: 32, wide: true },
        { name: 'Esc', key: 'Escape', code: 'Escape', kc: 27 },
        { name: 'Enter', key: 'Enter', code: 'Enter', kc: 13 },
      ]
    ];

    rows.forEach(r => {
      const rowEl = document.createElement('div');
      rowEl.className = 'pc-kb-row';
      r.forEach(btn => {
        const keyEl = document.createElement('div');
        keyEl.className = 'pc-key pc-shortcut-btn' + (btn.wide ? ' pc-key-wide-20' : '');
        keyEl.innerHTML = `<span class="pc-key-main">${btn.name}</span>`;
        keyEl.addEventListener('click', () => sendKeyPress(btn.key, btn.code, btn.kc, true));
        rowEl.appendChild(keyEl);
      });
      body.appendChild(rowEl);
    });
  }

  // 2. Quick Actions Tab
  function renderShortcutsTab(body) {
    const rows = [
      [
        { name: '⛶ Horizontal Mode', combo: 'Screen Rotate' },
        { name: 'Undo', combo: 'Ctrl+Z' },
        { name: 'Redo', combo: 'Ctrl+Y' },
        { name: 'Deselect', combo: 'Ctrl+D' },
      ],
      [
        { name: 'Duplicate Layer', combo: 'Ctrl+J' },
        { name: 'Free Transform', combo: 'Ctrl+T' },
        { name: 'Fit Canvas', combo: 'Ctrl+0' },
        { name: '100% Zoom', combo: 'Ctrl+1' },
      ],
      [
        { name: 'New Layer', combo: 'Ctrl+Shift+N' },
        { name: 'Merge Down', combo: 'Ctrl+E' },
        { name: 'Select All', combo: 'Ctrl+A' },
        { name: 'Invert', combo: 'Ctrl+I' },
      ],
      [
        { name: 'Save', combo: 'Ctrl+S' },
        { name: 'Levels', combo: 'Ctrl+L' },
        { name: 'Curves', combo: 'Ctrl+M' },
        { name: 'Copy', combo: 'Ctrl+C' },
        { name: 'Paste', combo: 'Ctrl+V' },
      ]
    ];

    rows.forEach(r => {
      const rowEl = document.createElement('div');
      rowEl.className = 'pc-kb-row';
      r.forEach(btn => {
        const keyEl = document.createElement('div');
        keyEl.className = 'pc-key pc-shortcut-btn';
        keyEl.innerHTML = `<span class="pc-key-main">${btn.name}</span><span class="pc-key-sub">${btn.combo}</span>`;
        keyEl.addEventListener('click', () => {
          if (btn.combo === 'Screen Rotate') {
            toggleHorizontalMode();
          } else {
            sendCombo(btn.combo);
          }
        });
        rowEl.appendChild(keyEl);
      });
      body.appendChild(rowEl);
    });
  }

  // 3. Full QWERTY Laptop Tab
  function renderQwertyTab(body) {
    const qwertyRows = [
      [
        { main: 'Esc', key: 'Escape', code: 'Escape', kc: 27, cls: 'pc-key-wide-12' },
        { main: '1', sub: '!', key: '1', shiftKey: '!', code: 'Digit1', kc: 49 },
        { main: '2', sub: '@', key: '2', shiftKey: '@', code: 'Digit2', kc: 50 },
        { main: '3', sub: '#', key: '3', shiftKey: '#', code: 'Digit3', kc: 51 },
        { main: '4', sub: '$', key: '4', shiftKey: '$', code: 'Digit4', kc: 52 },
        { main: '5', sub: '%', key: '5', shiftKey: '%', code: 'Digit5', kc: 53 },
        { main: '6', sub: '^', key: '6', shiftKey: '^', code: 'Digit6', kc: 54 },
        { main: '7', sub: '&', key: '7', shiftKey: '&', code: 'Digit7', kc: 55 },
        { main: '8', sub: '*', key: '8', shiftKey: '*', code: 'Digit8', kc: 56 },
        { main: '9', sub: '(', key: '9', shiftKey: '(', code: 'Digit9', kc: 57 },
        { main: '0', sub: ')', key: '0', shiftKey: ')', code: 'Digit0', kc: 48 },
        { main: 'Del', key: 'Delete', code: 'Delete', kc: 46, cls: 'pc-key-wide-12' },
        { main: '⌫', key: 'Backspace', code: 'Backspace', kc: 8, cls: 'pc-key-wide-15' },
      ],
      [
        { main: 'Tab', key: 'Tab', code: 'Tab', kc: 9, cls: 'pc-key-wide-15' },
        { main: 'q', key: 'q', shiftKey: 'Q', code: 'KeyQ', kc: 81 },
        { main: 'w', key: 'w', shiftKey: 'W', code: 'KeyW', kc: 87 },
        { main: 'e', key: 'e', shiftKey: 'E', code: 'KeyE', kc: 69 },
        { main: 'r', key: 'r', shiftKey: 'R', code: 'KeyR', kc: 82 },
        { main: 't', key: 't', shiftKey: 'T', code: 'KeyT', kc: 84 },
        { main: 'y', key: 'y', shiftKey: 'Y', code: 'KeyY', kc: 89 },
        { main: 'u', key: 'u', shiftKey: 'U', code: 'KeyU', kc: 85 },
        { main: 'i', key: 'i', shiftKey: 'I', code: 'KeyI', kc: 73 },
        { main: 'o', key: 'o', shiftKey: 'O', code: 'KeyO', kc: 79 },
        { main: 'p', key: 'p', shiftKey: 'P', code: 'KeyP', kc: 80 },
        { main: '[', sub: '{', key: '[', shiftKey: '{', code: 'BracketLeft', kc: 219 },
        { main: ']', sub: '}', key: ']', shiftKey: '}', code: 'BracketRight', kc: 221 },
      ],
      [
        { main: 'Caps', special: 'caps', id: 'pc-key-caps', cls: 'pc-key-wide-17' },
        { main: 'a', key: 'a', shiftKey: 'A', code: 'KeyA', kc: 65 },
        { main: 's', key: 's', shiftKey: 'S', code: 'KeyS', kc: 83 },
        { main: 'd', key: 'd', shiftKey: 'D', code: 'KeyD', kc: 68 },
        { main: 'f', key: 'f', shiftKey: 'F', code: 'KeyF', kc: 70 },
        { main: 'g', key: 'g', shiftKey: 'G', code: 'KeyG', kc: 71 },
        { main: 'h', key: 'h', shiftKey: 'H', code: 'KeyH', kc: 72 },
        { main: 'j', key: 'j', shiftKey: 'J', code: 'KeyJ', kc: 74 },
        { main: 'k', key: 'k', shiftKey: 'K', code: 'KeyK', kc: 75 },
        { main: 'l', key: 'l', shiftKey: 'L', code: 'KeyL', kc: 76 },
        { main: ';', sub: ':', key: ';', shiftKey: ':', code: 'Semicolon', kc: 59 },
        { main: 'Enter', key: 'Enter', code: 'Enter', kc: 13, cls: 'pc-key-wide-20' },
      ],
      [
        { main: 'Shift', special: 'shift', id: 'pc-key-shift', cls: 'pc-key-wide-20' },
        { main: 'z', key: 'z', shiftKey: 'Z', code: 'KeyZ', kc: 90 },
        { main: 'x', key: 'x', shiftKey: 'X', code: 'KeyX', kc: 88 },
        { main: 'c', key: 'c', shiftKey: 'C', code: 'KeyC', kc: 67 },
        { main: 'v', key: 'v', shiftKey: 'V', code: 'KeyV', kc: 86 },
        { main: 'b', key: 'b', shiftKey: 'B', code: 'KeyB', kc: 66 },
        { main: 'n', key: 'n', shiftKey: 'N', code: 'KeyN', kc: 78 },
        { main: 'm', key: 'm', shiftKey: 'M', code: 'KeyM', kc: 77 },
        { main: ',', sub: '<', key: ',', shiftKey: '<', code: 'Comma', kc: 188 },
        { main: '.', sub: '>', key: '.', shiftKey: '>', code: 'Period', kc: 190 },
        { main: '▲', key: 'ArrowUp', code: 'ArrowUp', kc: 38 },
        { main: 'Shift', special: 'shift', cls: 'pc-key-wide-15' },
      ],
      [
        { main: 'Ctrl', special: 'ctrl', id: 'pc-key-ctrl', cls: 'pc-key-wide-15' },
        { main: 'Alt', special: 'alt', id: 'pc-key-alt', cls: 'pc-key-wide-15' },
        { main: 'Space', key: ' ', code: 'Space', kc: 32, cls: 'pc-key-space' },
        { main: '◄', key: 'ArrowLeft', code: 'ArrowLeft', kc: 37 },
        { main: '▼', key: 'ArrowDown', code: 'ArrowDown', kc: 40 },
        { main: '►', key: 'ArrowRight', code: 'ArrowRight', kc: 39 },
      ]
    ];

    qwertyRows.forEach(r => {
      const rowEl = document.createElement('div');
      rowEl.className = 'pc-kb-row';
      r.forEach(btn => {
        const keyEl = document.createElement('div');
        keyEl.className = 'pc-key' + (btn.cls ? ' ' + btn.cls : '');
        if (btn.id) keyEl.id = btn.id;

        if (btn.special) {
          keyEl.innerHTML = `<span class="pc-key-main">${btn.main}</span>`;
          if (btn.special === 'caps') {
            keyEl.addEventListener('click', () => {
              state.capsLock = !state.capsLock;
              updateModifierUI();
            });
          } else {
            keyEl.addEventListener('click', () => toggleModifier(btn.special));
          }
        } else {
          keyEl.innerHTML = (btn.sub ? `<span class="pc-key-sub">${btn.sub}</span>` : '') +
                            `<span class="pc-key-main">${btn.main}</span>`;
          keyEl.addEventListener('click', () => {
            const charKey = (state.shift || (state.capsLock && /^[a-z]$/i.test(btn.key))) && btn.shiftKey ? btn.shiftKey : btn.key;
            sendKeyPress(charKey, btn.code, btn.kc, true);
          });
        }
        rowEl.appendChild(keyEl);
      });
      body.appendChild(rowEl);
    });

    updateModifierUI();
  }

  // Public methods
  function toggleVirtualKeyboard() {
    const kb = document.getElementById('pc-keyboard-container');
    if (!kb) {
      createKeyboardUI();
      showVirtualKeyboard();
      return;
    }
    if (kb.classList.contains('pc-kb-hidden')) {
      showVirtualKeyboard();
    } else {
      hideVirtualKeyboard();
    }
  }

  function showVirtualKeyboard() {
    createKeyboardUI();
    const kb = document.getElementById('pc-keyboard-container');
    if (kb) {
      kb.classList.remove('pc-kb-hidden');
      state.visible = true;
    }
  }

  function hideVirtualKeyboard() {
    const kb = document.getElementById('pc-keyboard-container');
    if (kb) {
      kb.classList.add('pc-kb-hidden');
      state.visible = false;
    }
  }

  function createFloatingOrientationButton() {
    if (document.getElementById('pc-floating-orient-btn')) return;
    const btn = document.createElement('div');
    btn.id = 'pc-floating-orient-btn';
    btn.title = 'Toggle Horizontal Mode';
    btn.innerHTML = `<span style="font-size:18px;display:flex;align-items:center;justify-content:center;">⛶</span>`;
    btn.addEventListener('click', toggleHorizontalMode);
    document.body.appendChild(btn);
  }

  // 2-Finger Touch Drag Scrolling helper for mobile touchscreens
  (function initTouchScroll() {
    let lastTouchX = null;
    let lastTouchY = null;

    window.addEventListener('touchstart', (e) => {
      if (e.touches.length >= 2) {
        lastTouchX = (e.touches[0].clientX + e.touches[1].clientX) / 2;
        lastTouchY = (e.touches[0].clientY + e.touches[1].clientY) / 2;
      } else {
        lastTouchX = null;
        lastTouchY = null;
      }
    }, { passive: true });

    window.addEventListener('touchmove', (e) => {
      if (e.touches.length >= 2 && lastTouchX !== null && lastTouchY !== null) {
        const curX = (e.touches[0].clientX + e.touches[1].clientX) / 2;
        const curY = (e.touches[0].clientY + e.touches[1].clientY) / 2;
        const dx = curX - lastTouchX;
        const dy = curY - lastTouchY;
        lastTouchX = curX;
        lastTouchY = curY;

        // Dispatch synthetic wheel event on canvas to scroll
        const canvas = getCanvas();
        if (canvas) {
          const wheelEvt = new WheelEvent('wheel', {
            clientX: curX,
            clientY: curY,
            deltaX: -dx * 1.5,
            deltaY: -dy * 1.5,
            deltaMode: 0,
            bubbles: true,
            cancelable: true
          });
          canvas.dispatchEvent(wheelEvt);
        }
      }
    }, { passive: true });

    window.addEventListener('touchend', () => {
      lastTouchX = null;
      lastTouchY = null;
    });
  })();

  window.toggleVirtualKeyboard = toggleVirtualKeyboard;
  window.showVirtualKeyboard = showVirtualKeyboard;
  window.hideVirtualKeyboard = hideVirtualKeyboard;

  window.addEventListener('DOMContentLoaded', () => {
    createKeyboardUI();
    createFloatingOrientationButton();
  });
})();
