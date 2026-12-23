/**
 * Golden Calendar PWA — Interactive Application Controller
 * Features: Agenda/Day/Week/Month views, Today full-view sync, Resizable 3-panel workspace,
 * Primary Google/Gmail sidebar display, WebAuthn Passkeys (Google, 1Password & Apple),
 * RFC 5545 .ics import/export, live hourly weather, and offline-first Service Worker.
 */

import {
  PLATFORMS,
  THEME_ACCENTS,
  addDaysIso,
  formatTime,
  formatTime12h,
  formatTimeRange,
  getMonthGridDates,
  getWeekDates,
  normalizeTag,
  parseIsoDate,
  resolveExternalEventUrl,
  resolveMapsLink,
  resolvePrimaryAccountDisplay,
  toIsoDate
} from './models.js';
import { createDefaultState, loadPersistedState, savePersistedState } from './storage.js';
import { exportEventsToIcs, importEventsFromIcs } from './ics.js';
import {
  HOURLY_REFRESH_MS,
  autoDetectBrowserLocation,
  fetchLiveWeather,
  formatTemp,
  isWeatherRefreshDue,
  resolveWeatherForDate,
  searchCityCoordinates
} from './weather.js';
import {
  PASSKEY_PROVIDERS,
  createBrowserPasskey,
  detectWebAuthnCapabilities,
  signInBrowserPasskey
} from './passkey.js';

const todayIso = toIsoDate(new Date());
let state = loadPersistedState(globalThis.localStorage, todayIso);
let selectedEventId = state.events[0]?.id || null;
let activePasskeyProvider = 'GOOGLE_PASSKEY';
let activeSettingsTab = 'ALL'; // 'ALL' | 'PROFILE'
let passkeyStatusText = '';
let deferredInstallPrompt = null;
let toastTimer = null;

const $ = (id) => document.getElementById(id);

function escapeHtml(str = '') {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function showToast(msg) {
  const el = $('toastBanner');
  if (!el) return;
  el.textContent = msg;
  el.classList.remove('hidden');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.add('hidden'), 3400);
}

function persist() {
  savePersistedState(state);
}

function applyThemeAndScale() {
  const { themeMode, accentId, scalePercent, leftPanelPx, rightPanelPx, showRightPanel } = state.settings;
  const prefersDark = window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;
  const resolvedDark = themeMode === 'DARK' || (themeMode === 'SYSTEM' && prefersDark);
  document.documentElement.setAttribute('data-theme', resolvedDark ? 'dark' : 'light');

  const accent = THEME_ACCENTS.find((a) => a.id === accentId) || THEME_ACCENTS[0];
  document.documentElement.style.setProperty('--accent', accent.primary);
  document.documentElement.style.setProperty('--accent-2', accent.secondary);
  document.documentElement.style.setProperty('--ui-scale', String((scalePercent || 100) / 100));

  const quickBtn = $('themeQuickBtn');
  if (quickBtn) quickBtn.textContent = resolvedDark ? '☀️' : '🌙';

  const left = $('leftSidebar');
  const right = $('rightInspector');
  const rightHandle = $('rightResizeHandle');
  if (left && window.innerWidth > 820) left.style.width = `${leftPanelPx || 276}px`;
  if (right) {
    right.style.width = `${rightPanelPx || 330}px`;
    right.classList.toggle('hidden', !showRightPanel && window.innerWidth > 1060);
    right.classList.toggle('mobile-closed', !showRightPanel || !selectedEventId);
  }
  if (rightHandle) rightHandle.classList.toggle('hidden', !showRightPanel);
}

function getFilteredEvents() {
  const q = state.searchQuery.trim().toLowerCase();
  return state.events
    .filter((evt) => state.enabledPlatforms[evt.platform] !== false)
    .filter((evt) => {
      if (!q) return true;
      return (
        evt.title.toLowerCase().includes(q) ||
        (evt.description || '').toLowerCase().includes(q) ||
        (evt.location || '').toLowerCase().includes(q) ||
        (evt.tags || []).some((t) => t.toLowerCase().includes(q)) ||
        (PLATFORMS[evt.platform]?.name || '').toLowerCase().includes(q)
      );
    })
    .sort((a, b) => a.date.localeCompare(b.date) || (a.isAllDay ? -1 : 1) - (b.isAllDay ? -1 : 1) || a.startTime.localeCompare(b.startTime));
}

function getUserInitials() {
  const src = (state.profile.displayName || state.profile.username || state.profile.email?.split('@')[0] || 'GC').trim();
  const parts = src.split(/[\s._-]+/).filter(Boolean);
  if (parts.length >= 2) return `${parts[0][0]}${parts[1][0]}`.toUpperCase();
  return src.slice(0, 2).toUpperCase() || 'GC';
}

function renderSidebarAccount() {
  const primary = resolvePrimaryAccountDisplay(state.accounts, state.profile);
  const emailEl = $('sidebarPrimaryEmail');
  const badgeEl = $('sidebarPrimaryBadge');
  const card = $('sidebarAccountCard');
  if (!emailEl || !badgeEl || !card) return;

  const brandEl = card.querySelector('.sidebar-brand-label');
  if (brandEl) {
    brandEl.textContent = (state.profile.displayName && state.profile.displayName !== 'Golden Calendar User')
      ? state.profile.displayName
      : 'Golden Calendar';
  }
  const iconEl = card.querySelector('.sidebar-account-icon');
  if (iconEl) {
    if (state.profile.avatarDataUrl) {
      iconEl.src = state.profile.avatarDataUrl;
      iconEl.style.objectFit = 'cover';
      iconEl.style.borderRadius = '999px';
    } else {
      iconEl.src = '../golden-calendar-icon.svg';
      iconEl.style.borderRadius = '9px';
    }
  }

  if (primary.hasAccount && primary.email) {
    emailEl.textContent = primary.email;
    emailEl.classList.toggle('is-google', primary.isGoogleGmail);
    badgeEl.textContent = `${primary.providerBadge} · Primary`;
    badgeEl.classList.remove('hidden');
  } else {
    emailEl.textContent = primary.providerBadge;
    emailEl.classList.remove('is-google');
    badgeEl.classList.add('hidden');
  }
}

function renderMiniMonth(events) {
  const anchor = parseIsoDate(state.selectedDate);
  const title = anchor.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
  $('miniMonthTitle').textContent = title;

  const weekdays = state.settings.startWeekOnMonday
    ? ['M', 'T', 'W', 'T', 'F', 'S', 'S']
    : ['S', 'M', 'T', 'W', 'T', 'F', 'S'];
  $('miniWeekdayRow').innerHTML = weekdays.map((d) => `<span>${d}</span>`).join('');

  const eventDates = new Set(events.map((e) => e.date));
  const cells = getMonthGridDates(state.selectedDate, state.settings.startWeekOnMonday);
  $('miniMonthGrid').innerHTML = cells
    .map((c) => {
      const classes = [
        'mini-day',
        !c.inCurrentMonth ? 'outside' : '',
        c.iso === todayIso ? 'today' : '',
        c.iso === state.selectedDate ? 'selected' : ''
      ].filter(Boolean).join(' ');
      const dot = eventDates.has(c.iso) ? '<span class="dot"></span>' : '';
      return `<button class="${classes}" data-date="${c.iso}" type="button">${c.dayNumber}${dot}</button>`;
    })
    .join('');

  $('miniMonthGrid').querySelectorAll('button[data-date]').forEach((btn) => {
    btn.addEventListener('click', () => selectDate(btn.dataset.date, true));
  });
}

function renderWeatherUi() {
  const c = state.settings.useCelsius;
  const todayW = resolveWeatherForDate(state.weather, todayIso, todayIso, c);
  const selW = resolveWeatherForDate(state.weather, state.selectedDate, todayIso, c);

  $('weatherPillText').textContent = todayW.isForecastAvailable
    ? `${todayW.emoji} ${formatTemp(todayW.currentTempF, c)}`
    : '☀️ Weather';
  $('sidebarWeatherLocation').textContent = `${selW.locationName} · ${selW.horizonNote || ''}`;
  $('sidebarWeatherSummary').textContent = selW.summary;
  if (selW.isForecastAvailable) {
    $('sidebarWeatherParts').innerHTML = `
      <span>🌅 ${formatTemp(selW.morningTempF, c)}</span>
      <span>☀️ ${formatTemp(selW.afternoonTempF, c)}</span>
      <span>🌙 ${formatTemp(selW.eveningTempF, c)}</span>
    `;
  } else {
    $('sidebarWeatherParts').innerHTML = `<span>${escapeHtml(selW.horizonNote)}</span>`;
  }
}

function renderPlatformFilters(allVisibleCount) {
  $('totalEventsBadge').textContent = String(allVisibleCount);
  const container = $('platformFiltersList');
  container.innerHTML = Object.values(PLATFORMS)
    .map((p) => {
      const checked = state.enabledPlatforms[p.id] !== false ? 'checked' : '';
      return `
        <label class="source-item">
          <input type="checkbox" data-platform="${p.id}" ${checked} />
          <span class="source-dot" style="background:${p.color}"></span>
          <span>${escapeHtml(p.name)}</span>
        </label>
      `;
    })
    .join('');

  container.querySelectorAll('input[data-platform]').forEach((input) => {
    input.addEventListener('change', () => {
      state.enabledPlatforms[input.dataset.platform] = input.checked;
      persist();
      renderAll();
    });
  });
}

function renderTopbarHeader() {
  const d = parseIsoDate(state.selectedDate);
  const title = state.viewMode === 'DAY'
    ? d.toLocaleDateString('en-US', { weekday: 'short', month: 'short', day: 'numeric', year: 'numeric' })
    : d.toLocaleDateString('en-US', { month: 'long', year: 'numeric' });
  $('activePeriodTitle').textContent = title;

  document.querySelectorAll('.view-tab').forEach((tab) => {
    tab.classList.toggle('active', tab.dataset.view === state.viewMode);
  });
}

function renderEventCardHtml(evt) {
  const plat = PLATFORMS[evt.platform] || PLATFORMS.GOOGLE_CALENDAR;
  const isSelected = evt.id === selectedEventId;
  const tagsHtml = (evt.tags || [])
    .map((t) => `<span class="tag-chip" data-tag="${escapeHtml(t)}">${escapeHtml(t)}</span>`)
    .join('');

  return `
    <article class="event-card ${isSelected ? 'selected' : ''} ${evt.isCompleted ? 'completed' : ''}"
             data-event-id="${escapeHtml(evt.id)}"
             style="border-left-color:${plat.color}">
      <div class="event-time-col">
        ${evt.entryType === 'TASK' ? `<input type="checkbox" class="task-toggle" data-task-id="${escapeHtml(evt.id)}" ${evt.isCompleted ? 'checked' : ''} aria-label="Mark task complete" /> ` : ''}
        ${escapeHtml(formatTimeRange(evt.startTime, evt.endTime, evt.isAllDay, state.settings.use24HourTime))}
      </div>
      <div class="event-body-col">
        <div class="event-title-row">
          <span class="event-title">${escapeHtml(evt.title)}</span>
          <span class="badge-pill" style="background:${plat.color}">${escapeHtml(plat.short)}</span>
        </div>
        ${evt.location ? `<div class="event-meta">📍 ${escapeHtml(evt.location)}</div>` : ''}
        ${evt.description ? `<div class="event-meta">${escapeHtml(evt.description.slice(0, 120))}</div>` : ''}
        ${Array.isArray(evt.attendees) && evt.attendees.length ? `<div style="display:flex;align-items:center;gap:4px;margin-top:6px;">${evt.attendees.slice(0, 4).map((p) => {
          const clean = String(p).trim().replace(/^@/, '').split('@')[0];
          const init = clean.split(/[\s._-]+/).filter(Boolean).slice(0, 2).map((s) => s[0].toUpperCase()).join('') || 'U';
          return `<span title="${escapeHtml(p)}" style="width:22px;height:22px;border-radius:99px;background:rgba(0,120,212,0.16);border:1px solid #0078D4;color:#0078D4;font-size:0.62rem;font-weight:800;display:inline-flex;align-items:center;justify-content:center;">${escapeHtml(init)}</span>`;
        }).join('')}${evt.attendees.length > 4 ? `<span class="muted" style="font-size:0.68rem;">+${evt.attendees.length - 4}</span>` : ''}</div>` : ''}
        ${tagsHtml ? `<div class="tag-row">${tagsHtml}</div>` : ''}
      </div>
    </article>
  `;
}

function bindEventCardListeners(root) {
  root.querySelectorAll('[data-event-id]').forEach((el) => {
    el.addEventListener('click', (e) => {
      if (e.target.closest('.task-toggle') || e.target.closest('.tag-chip')) return;
      selectedEventId = el.dataset.eventId;
      state.settings.showRightPanel = true;
      renderAll();
    });
  });

  root.querySelectorAll('.task-toggle').forEach((cb) => {
    cb.addEventListener('change', (e) => {
      e.stopPropagation();
      const target = state.events.find((ev) => ev.id === cb.dataset.taskId);
      if (target) {
        target.isCompleted = cb.checked;
        persist();
        renderAll();
      }
    });
  });

  root.querySelectorAll('.tag-chip').forEach((chip) => {
    chip.addEventListener('click', (e) => {
      e.stopPropagation();
      state.searchQuery = chip.dataset.tag;
      $('searchInput').value = state.searchQuery;
      renderAll();
    });
  });
}

function renderMainStage(events) {
  const stage = $('mainStage');
  if (state.viewMode === 'AGENDA') {
    const grouped = new Map();
    if (!grouped.has(state.selectedDate)) grouped.set(state.selectedDate, []);
    for (const evt of events) {
      if (!grouped.has(evt.date)) grouped.set(evt.date, []);
      grouped.get(evt.date).push(evt);
    }
    const sortedDates = [...grouped.keys()].sort();
    stage.innerHTML = sortedDates
      .map((iso) => {
        const list = grouped.get(iso);
        const label = parseIsoDate(iso).toLocaleDateString('en-US', {
          weekday: 'long',
          month: 'short',
          day: 'numeric'
        });
        const isToday = iso === todayIso;
        const dayWeather = state.settings.syncCalendarDayWeather !== false
          ? resolveWeatherForDate(state.weather, iso, todayIso, state.settings.useCelsius)
          : null;
        const weatherChip = dayWeather
          ? (dayWeather.isForecastAvailable
            ? `${dayWeather.emoji} ${formatTemp(dayWeather.afternoonTempF, state.settings.useCelsius)}`
            : '📅 7-day forecast window')
          : '';
        const body = list.length
          ? list.map(renderEventCardHtml).join('')
          : `<div class="muted" style="padding:8px 12px;">No events scheduled — <button class="link-btn" data-quick-add="${iso}" type="button">+ Add event for this day</button></div>`;
        return `
          <section class="agenda-group" id="agenda-${iso}">
            <div class="agenda-date-header ${isToday ? 'is-today' : ''}">
              <span>${escapeHtml(label)}${isToday ? ' · TODAY' : ''}</span>
              <span class="muted">${weatherChip ? `${escapeHtml(weatherChip)} · ` : ''}${list.length} item${list.length === 1 ? '' : 's'}</span>
            </div>
            ${body}
          </section>
        `;
      })
      .join('');

    stage.querySelectorAll('[data-quick-add]').forEach((btn) => {
      btn.addEventListener('click', () => openEventModal(null, btn.dataset.quickAdd));
    });
    bindEventCardListeners(stage);
  } else if (state.viewMode === 'DAY') {
    const dayEvents = events.filter((e) => e.date === state.selectedDate);
    const hours = Array.from({ length: 18 }, (_, i) => i + 6); // 6 AM .. 11 PM
    stage.innerHTML = `
      <div class="day-timeline">
        ${hours
          .map((h) => {
            const hh = String(h).padStart(2, '0');
            const matching = dayEvents.filter((e) => !e.isAllDay && e.startTime.startsWith(`${hh}:`));
            return `
              <div class="hour-row">
                <div class="hour-label">${formatTime(`${hh}:00`, state.settings.use24HourTime)}</div>
                <div class="hour-slot" data-add-hour="${hh}:00">
                  ${matching.map(renderEventCardHtml).join('')}
                </div>
              </div>
            `;
          })
          .join('')}
      </div>
    `;
    stage.querySelectorAll('.hour-slot').forEach((slot) => {
      slot.addEventListener('click', (e) => {
        if (e.target.closest('[data-event-id]')) return;
        openEventModal(null, state.selectedDate, slot.dataset.addHour);
      });
    });
    bindEventCardListeners(stage);
  } else if (state.viewMode === 'WEEK') {
    const weekDays = getWeekDates(state.selectedDate, state.settings.startWeekOnMonday);
    stage.innerHTML = `
      <div class="week-grid">
        ${weekDays
          .map((iso) => {
            const d = parseIsoDate(iso);
            const list = events.filter((e) => e.date === iso);
            return `
              <div class="week-col ${iso === todayIso ? 'is-today' : ''}">
                <div class="week-col-head" data-pick-day="${iso}">
                  <div class="muted">${d.toLocaleDateString('en-US', { weekday: 'short' })}</div>
                  <strong>${d.getDate()}</strong>
                </div>
                ${list
                  .map((evt) => {
                    const p = PLATFORMS[evt.platform] || PLATFORMS.GOOGLE_CALENDAR;
                    return `<div class="week-event-pill" data-event-id="${escapeHtml(evt.id)}" style="background:${p.color}">${escapeHtml(evt.startTime)} · ${escapeHtml(evt.title)}</div>`;
                  })
                  .join('') || '<div class="muted" style="text-align:center;font-size:0.74rem;">Free</div>'}
              </div>
            `;
          })
          .join('')}
      </div>
    `;
    stage.querySelectorAll('[data-pick-day]').forEach((h) => {
      h.addEventListener('click', () => {
        state.selectedDate = h.dataset.pickDay;
        state.viewMode = 'DAY';
        persist();
        renderAll();
      });
    });
    bindEventCardListeners(stage);
  } else if (state.viewMode === 'MONTH') {
    const cells = getMonthGridDates(state.selectedDate, state.settings.startWeekOnMonday);
    stage.innerHTML = `
      <div class="month-grid-full">
        ${cells
          .map((c) => {
            const list = events.filter((e) => e.date === c.iso);
            return `
              <div class="month-cell ${!c.inCurrentMonth ? 'outside' : ''} ${c.iso === todayIso ? 'is-today' : ''} ${c.iso === state.selectedDate ? 'is-selected' : ''}" data-month-date="${c.iso}">
                <span class="month-cell-num">${c.dayNumber}</span>
                ${list
                  .slice(0, 3)
                  .map((evt) => {
                    const p = PLATFORMS[evt.platform] || PLATFORMS.GOOGLE_CALENDAR;
                    return `<div class="month-pill" data-event-id="${escapeHtml(evt.id)}" style="background:${p.color}">${escapeHtml(evt.title)}</div>`;
                  })
                  .join('')}
                ${list.length > 3 ? `<span class="muted" style="font-size:0.68rem;">+${list.length - 3} more</span>` : ''}
              </div>
            `;
          })
          .join('')}
      </div>
    `;
    stage.querySelectorAll('[data-month-date]').forEach((cell) => {
      cell.addEventListener('click', (e) => {
        if (e.target.closest('[data-event-id]')) return;
        selectDate(cell.dataset.monthDate);
      });
    });
    bindEventCardListeners(stage);
  } else if (state.viewMode === 'WIDGET') {
    if (!state.widgetConfig) state.widgetConfig = { viewMode: 'CALENDAR', disabledPlatforms: [] };
    const wMode = state.widgetConfig.viewMode || 'CALENDAR';
    const disabled = new Set(state.widgetConfig.disabledPlatforms || []);
    const widgetEvents = events.filter((e) => !disabled.has(e.platform));
    const modes = [
      { id: 'AGENDA', label: 'Agenda' },
      { id: 'DAY', label: 'Day' },
      { id: 'WEEK', label: 'Week' },
      { id: 'MONTH', label: 'Month' },
      { id: 'CALENDAR', label: 'Calendar' }
    ];
    const sel = parseIsoDate(state.selectedDate);
    const sundayWeek = [];
    const weekStart = new Date(sel);
    weekStart.setDate(sel.getDate() - sel.getDay());
    for (let i = 0; i < 7; i++) {
      const d = new Date(weekStart);
      d.setDate(weekStart.getDate() + i);
      sundayWeek.push(d);
    }
    const showCalStrip = wMode === 'CALENDAR' || wMode === 'WEEK' || wMode === 'MONTH';
    const calStripHtml = showCalStrip
      ? `<div style="display:grid;grid-template-columns:repeat(7,1fr);gap:4px;padding:10px 12px;border-bottom:1px solid var(--border,#e2e8f0);">
          ${sundayWeek.map((d, idx) => {
            const iso = toIsoDate(d);
            const isT = iso === todayIso;
            const dow = d.toLocaleDateString('en-US', { weekday: 'narrow' });
            const hasEv = widgetEvents.some((e) => e.date === iso);
            return `<button type="button" data-widget-date="${iso}" style="background:${isT ? 'rgba(255,90,54,0.18)' : 'transparent'};border:0;border-radius:8px;padding:5px 2px;cursor:pointer;display:flex;flex-direction:column;align-items:center;gap:2px;color:inherit;">
              <span style="font-size:0.65rem;font-weight:700;color:${idx === 0 || isT ? '#FF5A36' : 'var(--text-muted,#64748b)'};">${dow}</span>
              <span style="font-size:0.85rem;font-weight:${isT ? '800' : '600'};">${d.getDate()}</span>
              <span style="width:5px;height:5px;border-radius:99px;background:${hasEv ? '#FFB340' : 'transparent'};"></span>
            </button>`;
          }).join('')}
        </div>`
      : '';
    const platformChipsHtml = Object.entries(PLATFORMS).map(([id, meta]) => {
      const active = !disabled.has(id);
      return `<button type="button" data-widget-platform="${id}" class="btn btn-sm ${active ? 'btn-primary' : 'btn-outline'}" style="font-size:0.74rem;padding:4px 10px;">
        <span style="display:inline-block;width:7px;height:7px;border-radius:99px;background:${meta.color};margin-right:5px;"></span>${escapeHtml(meta.short)}
      </button>`;
    }).join('');
    stage.innerHTML = `
      <div style="display:flex;flex-direction:column;gap:14px;max-width:760px;margin:0 auto;">
        <div style="background:var(--surface,#fff);border:1px solid var(--border,#e2e8f0);border-radius:18px;overflow:hidden;box-shadow:0 10px 28px rgba(0,0,0,0.08);">
          <div style="background:linear-gradient(120deg,#FF5A36,#FFB340);color:#fff;padding:14px 16px;">
            <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
              <div>
                <div style="font-size:0.72rem;font-weight:800;letter-spacing:0.06em;opacity:0.92;">GOLDEN CALENDAR WIDGET · ${escapeHtml(wMode)}</div>
                <div style="font-size:1.15rem;font-weight:800;">${escapeHtml(sel.toLocaleDateString('en-US', { weekday: 'long', month: 'short', day: 'numeric' }))}</div>
              </div>
              <div style="font-size:0.85rem;font-weight:700;">${escapeHtml(state.weather.summary || '☀️ 68°F')}</div>
            </div>
            <div style="display:flex;gap:6px;margin-top:10px;flex-wrap:wrap;">
              ${modes.map((m) => `<button type="button" data-widget-mode="${m.id}" style="border:0;border-radius:8px;padding:5px 11px;font-size:0.74rem;font-weight:800;cursor:pointer;background:${wMode === m.id ? '#fff' : 'rgba(255,255,255,0.22)'};color:${wMode === m.id ? '#FF5A36' : '#fff'};">${m.label}</button>`).join('')}
            </div>
          </div>
          ${calStripHtml}
          <div style="max-height:280px;overflow-y:auto;padding:10px 12px;display:flex;flex-direction:column;gap:8px;" aria-label="Scrollable widget events">
            ${widgetEvents.length
              ? widgetEvents.map(renderEventCardHtml).join('')
              : '<div class="muted" style="padding:14px;text-align:center;">No upcoming events for the selected widget calendars.</div>'}
          </div>
        </div>
        <div style="background:var(--surface,#fff);border:1px solid var(--border,#e2e8f0);border-radius:14px;padding:14px;">
          <div style="font-size:0.8rem;font-weight:800;margin-bottom:8px;">Synced Calendars Shown on Widget</div>
          <div style="display:flex;gap:6px;flex-wrap:wrap;">${platformChipsHtml}</div>
        </div>
      </div>
    `;
    stage.querySelectorAll('[data-widget-mode]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.widgetConfig.viewMode = btn.dataset.widgetMode;
        persist();
        renderAll();
      });
    });
    stage.querySelectorAll('[data-widget-platform]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const id = btn.dataset.widgetPlatform;
        const set = new Set(state.widgetConfig.disabledPlatforms || []);
        if (set.has(id)) set.delete(id);
        else set.add(id);
        state.widgetConfig.disabledPlatforms = [...set];
        persist();
        renderAll();
      });
    });
    stage.querySelectorAll('[data-widget-date]').forEach((btn) => {
      btn.addEventListener('click', () => selectDate(btn.dataset.widgetDate));
    });
    bindEventCardListeners(stage);
  }
}

function renderInspector() {
  const panel = $('rightInspector');
  const evt = state.events.find((e) => e.id === selectedEventId);
  if (!evt) {
    panel.innerHTML = `
      <div class="inspector-empty">
        <img src="../golden-calendar-icon.svg" alt="Golden Calendar" width="52" height="52" style="margin-bottom:10px;border-radius:14px;" />
        <h3>Event Inspector</h3>
        <p class="muted" style="margin-top:6px;">Select any event or task to inspect details, RSVP, launch social/meeting links, or view location directions.</p>
      </div>
    `;
    return;
  }

  const plat = PLATFORMS[evt.platform] || PLATFORMS.GOOGLE_CALENDAR;
  const extUrl = resolveExternalEventUrl(evt);
  const mapsUrl = resolveMapsLink(evt.location, evt.description);
  const dateLabel = parseIsoDate(evt.date).toLocaleDateString('en-US', {
    weekday: 'long',
    month: 'long',
    day: 'numeric',
    year: 'numeric'
  });

  panel.innerHTML = `
    <div class="inspector-card">
      <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
        <span class="badge-pill" style="background:${plat.color}">${escapeHtml(plat.name)}</span>
        <button id="closeInspectorBtn" class="icon-btn" type="button" aria-label="Close inspector">✕</button>
      </div>
      <h2 style="font-size:1.15rem;line-height:1.25;">${escapeHtml(evt.title)}</h2>
      <div class="muted">📅 ${escapeHtml(dateLabel)}<br />🕒 ${escapeHtml(formatTimeRange(evt.startTime, evt.endTime, evt.isAllDay, state.settings.use24HourTime))}</div>

      ${evt.description ? `<p style="font-size:0.86rem;line-height:1.5;">${escapeHtml(evt.description)}</p>` : ''}

      <div class="rsvp-row">
        ${['GOING', 'MAYBE', 'DECLINED']
          .map((r) => `<button class="rsvp-btn ${evt.rsvpStatus === r ? 'active' : ''}" data-rsvp="${r}" type="button">${r === 'GOING' ? '✓ Going' : r === 'MAYBE' ? '? Maybe' : '✕ Declined'}</button>`)
          .join('')}
      </div>

      ${mapsUrl ? `
        <div class="map-preview-card">
          <span class="kicker">LOCATION &amp; MINI-MAP</span>
          <strong>📍 ${escapeHtml(evt.location)}</strong>
          <a class="btn btn-outline btn-sm" href="${escapeHtml(mapsUrl)}" target="_blank" rel="noopener">🗺️ Open in Google Maps</a>
        </div>
      ` : ''}

      <a class="btn btn-primary btn-sm btn-block" href="${escapeHtml(extUrl)}" target="_blank" rel="noopener">
        ↗ Open in ${escapeHtml(plat.short)}
      </a>

      <div style="display:flex;gap:8px;">
        <button id="inspectorEditBtn" class="btn btn-outline btn-sm" style="flex:1;" type="button">✏️ Edit</button>
        <button id="inspectorDeleteBtn" class="btn btn-danger btn-sm" style="flex:1;" type="button">🗑 Delete</button>
      </div>
    </div>
  `;

  $('closeInspectorBtn')?.addEventListener('click', () => {
    selectedEventId = null;
    if (window.innerWidth <= 1060) state.settings.showRightPanel = false;
    renderAll();
  });

  panel.querySelectorAll('[data-rsvp]').forEach((btn) => {
    btn.addEventListener('click', () => {
      evt.rsvpStatus = btn.dataset.rsvp;
      persist();
      showToast(`RSVP updated to ${evt.rsvpStatus}`);
      renderAll();
    });
  });

  $('inspectorEditBtn')?.addEventListener('click', () => openEventModal(evt));
  $('inspectorDeleteBtn')?.addEventListener('click', () => {
    state.events = state.events.filter((e) => e.id !== evt.id);
    selectedEventId = state.events[0]?.id || null;
    persist();
    showToast(`Deleted "${evt.title}"`);
    renderAll();
  });
}

function selectDate(iso, scrollAgenda = false) {
  state.selectedDate = iso;
  persist();
  renderAll();
  if (scrollAgenda && state.viewMode === 'AGENDA') {
    document.getElementById(`agenda-${iso}`)?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  }
  closeMobileDrawer();
}

function jumpToToday() {
  selectDate(todayIso, true);
  showToast('Jumped to Today across Mini Calendar & Schedule');
}

function shiftPeriod(dir) {
  const d = parseIsoDate(state.selectedDate);
  if (state.viewMode === 'DAY') d.setDate(d.getDate() + dir);
  else if (state.viewMode === 'WEEK') d.setDate(d.getDate() + dir * 7);
  else d.setMonth(d.getMonth() + dir);
  selectDate(toIsoDate(d), true);
}

function openEventModal(existing = null, defaultDate = state.selectedDate, defaultStart = '09:00') {
  const select = $('evtPlatform');
  select.innerHTML = Object.values(PLATFORMS)
    .map((p) => `<option value="${p.id}">${escapeHtml(p.name)}</option>`)
    .join('');

  $('eventModalTitle').textContent = existing ? 'Edit Event / Task' : 'New Event / Task';
  $('evtId').value = existing?.id || '';
  $('evtType').value = existing?.entryType || 'EVENT';
  $('evtPlatform').value = existing?.platform || 'GOOGLE_CALENDAR';
  $('evtTitle').value = existing?.title || '';
  $('evtDate').value = existing?.date || defaultDate || todayIso;
  $('evtStart').value = existing?.startTime || defaultStart;
  const startH = Number((existing?.startTime || defaultStart).split(':')[0] || 9);
  $('evtEnd').value = existing?.endTime || `${String(Math.min(startH + 1, 23)).padStart(2, '0')}:00`;
  $('evtAllDay').checked = Boolean(existing?.isAllDay);
  $('evtLocation').value = existing?.location || '';
  $('evtUrl').value = existing?.meetingUrl || '';
  $('evtTags').value = (existing?.tags || []).join(', ');
  $('evtDescription').value = existing?.description || '';
  $('deleteEventBtn').classList.toggle('hidden', !existing);
  $('eventModal').classList.remove('hidden');
  $('evtTitle').focus();
}

function closeEventModal() {
  $('eventModal').classList.add('hidden');
}

async function renderSettingsModal() {
  const body = $('settingsBody');
  $('settingsTabAllBtn')?.classList.toggle('active', activeSettingsTab === 'ALL');
  $('settingsTabProfileBtn')?.classList.toggle('active', activeSettingsTab === 'PROFILE');

  if (activeSettingsTab === 'PROFILE') {
    const avatarPresets = [
      { id: 'GOLDEN_SUN', label: 'Golden Sun' },
      { id: 'INITIALS_GOLD', label: 'Gold Initials' },
      { id: 'INITIALS_BLUE', label: 'Ocean Blue' },
      { id: 'INITIALS_TEAL', label: 'Emerald Teal' },
      { id: 'INITIALS_VIOLET', label: 'Royal Violet' }
    ];
    const initials = getUserInitials();
    const avatarPreviewHtml = state.profile.avatarDataUrl
      ? `<img src="${escapeHtml(state.profile.avatarDataUrl)}" alt="Profile Picture" style="width:72px;height:72px;border-radius:999px;object-fit:cover;border:2px solid var(--accent);" />`
      : state.profile.avatarPreset === 'GOLDEN_SUN'
        ? `<img src="../golden-calendar-icon.svg" alt="Golden Sun" style="width:72px;height:72px;border-radius:18px;" />`
        : `<div style="width:72px;height:72px;border-radius:999px;background:var(--accent-grad);color:#fff;font-weight:900;font-size:1.5rem;display:grid;place-items:center;">${escapeHtml(initials)}</div>`;

    body.innerHTML = `
      <section class="settings-section">
        <div class="settings-sec-head"><span class="sec-num">👤</span><strong>Your Golden Calendar Profile</strong></div>
        <div style="display:flex;align-items:center;gap:14px;flex-wrap:wrap;">
          ${avatarPreviewHtml}
          <div style="flex:1;min-width:180px;display:flex;flex-direction:column;gap:6px;">
            <strong>${escapeHtml(state.profile.displayName || 'Golden Calendar User')}</strong>
            <div class="muted">${escapeHtml(state.profile.email || state.accounts.googleEmail || 'Add your primary email below')}</div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <label class="btn btn-primary btn-sm" style="cursor:pointer;">
                📷 Upload Profile Photo
                <input id="profilePhotoInput" type="file" accept="image/*" hidden />
              </label>
              ${state.profile.avatarDataUrl ? '<button id="clearProfilePhotoBtn" class="btn btn-outline btn-sm" type="button">Clear Photo</button>' : ''}
            </div>
          </div>
        </div>
        <div class="chip-row">
          ${avatarPresets.map((p) => `<button class="chip-btn ${state.profile.avatarPreset === p.id && !state.profile.avatarDataUrl ? 'active' : ''}" data-avatar-preset="${p.id}" type="button">${escapeHtml(p.label)}</button>`).join('')}
        </div>
        <div class="form-row-2">
          <label class="field">
            <span>Display Name</span>
            <input id="profDisplayName" type="text" value="${escapeHtml(state.profile.displayName || '')}" placeholder="Your name" />
          </label>
          <label class="field">
            <span>Username / Handle</span>
            <input id="profUsername" type="text" value="${escapeHtml(state.profile.username || '')}" placeholder="@aeonzerox" />
          </label>
        </div>
        <label class="field">
          <span>Primary Email (shown under Golden Calendar in sidebar)</span>
          <input id="profEmail" type="email" value="${escapeHtml(state.profile.email || state.accounts.googleEmail || '')}" placeholder="you@gmail.com" />
        </label>
        <label class="field">
          <span>Bio / Role / Title</span>
          <textarea id="profBio" rows="2" placeholder="Product builder, designer, organizer...">${escapeHtml(state.profile.bio || '')}</textarea>
        </label>
        <div class="form-row-2">
          <label class="field">
            <span>Phone Number</span>
            <input id="profPhone" type="tel" value="${escapeHtml(state.profile.phone || '')}" placeholder="+1 (555) 000-0000" />
          </label>
          <label class="field">
            <span>Home City / Location</span>
            <input id="profLocation" type="text" value="${escapeHtml(state.profile.location || '')}" placeholder="San Francisco, CA" />
          </label>
        </div>
        <button id="saveProfileTabBtn" class="btn btn-primary btn-sm" type="button">✓ Save Profile Changes</button>
      </section>
    `;

    $('profilePhotoInput')?.addEventListener('change', (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      const reader = new FileReader();
      reader.onload = () => {
        const img = new Image();
        img.onload = () => {
          const canvas = document.createElement('canvas');
          canvas.width = 160;
          canvas.height = 160;
          const ctx = canvas.getContext('2d');
          const minSide = Math.min(img.width, img.height);
          const sx = (img.width - minSide) / 2;
          const sy = (img.height - minSide) / 2;
          ctx.drawImage(img, sx, sy, minSide, minSide, 0, 0, 160, 160);
          state.profile.avatarDataUrl = canvas.toDataURL('image/jpeg', 0.84);
          persist();
          renderAll();
          renderSettingsModal();
          showToast('Updated profile picture ✓');
        };
        img.src = reader.result;
      };
      reader.readAsDataURL(file);
    });

    $('clearProfilePhotoBtn')?.addEventListener('click', () => {
      state.profile.avatarDataUrl = '';
      persist();
      renderAll();
      renderSettingsModal();
    });

    body.querySelectorAll('[data-avatar-preset]').forEach((btn) => {
      btn.addEventListener('click', () => {
        state.profile.avatarPreset = btn.dataset.avatarPreset;
        state.profile.avatarDataUrl = '';
        persist();
        renderAll();
        renderSettingsModal();
      });
    });

    $('saveProfileTabBtn')?.addEventListener('click', () => {
      state.profile.displayName = $('profDisplayName').value.trim();
      state.profile.username = $('profUsername').value.trim().replace(/^@+/, '');
      state.profile.email = $('profEmail').value.trim();
      state.profile.bio = $('profBio').value.trim();
      state.profile.phone = $('profPhone').value.trim();
      state.profile.location = $('profLocation').value.trim();
      if (state.profile.email.toLowerCase().endsWith('@gmail.com') && !state.accounts.googleEmail) {
        state.accounts.googleEmail = state.profile.email;
      }
      persist();
      renderAll();
      renderSettingsModal();
      showToast('Profile saved & updated across Golden Calendar ✓');
    });
    return;
  }

  const caps = await detectWebAuthnCapabilities();
  const provider = PASSKEY_PROVIDERS[activePasskeyProvider] || PASSKEY_PROVIDERS.GOOGLE_PASSKEY;

  body.innerHTML = `
    <section id="sec-appearance" class="settings-section">
      <div class="settings-sec-head"><span class="sec-num">1</span><strong>Theme, Accent &amp; Display Scale</strong></div>
      <div class="chip-row">
        ${['SYSTEM', 'LIGHT', 'DARK'].map((m) => `<button class="chip-btn ${state.settings.themeMode === m ? 'active' : ''}" data-theme-mode="${m}" type="button">${m}</button>`).join('')}
      </div>
      <div class="chip-row">
        ${THEME_ACCENTS.map((a) => `<button class="chip-btn ${state.settings.accentId === a.id ? 'active' : ''}" data-accent="${a.id}" type="button">${escapeHtml(a.name)}</button>`).join('')}
      </div>
      <label class="field">
        <span>Display &amp; Font Scale: <strong id="scaleReadout">${state.settings.scalePercent}%</strong></span>
        <input id="scaleSlider" type="range" min="75" max="140" step="5" value="${state.settings.scalePercent}" />
      </label>
      <label class="checkbox-field">
        <input id="mondayToggle" type="checkbox" ${state.settings.startWeekOnMonday ? 'checked' : ''} />
      </div>
      <div class="settings-row" style="margin-top:10px;">
        <div><strong>Use 24-Hour Time Format</strong><div class="muted" style="font-size:0.78rem;">${state.settings.use24HourTime ? 'Showing 14:30 (24-hour clock)' : 'Showing 2:30 PM (12-hour AM/PM)'}</div></div>
        <input id="time24hToggle" type="checkbox" ${state.settings.use24HourTime ? 'checked' : ''} />
        <span>Start calendar week on Monday</span>
      </label>
    </section>

    <section id="sec-accounts" class="settings-section">
      <div class="settings-sec-head"><span class="sec-num">2</span><strong>Primary Account (Google / Gmail) &amp; Connected Calendars</strong></div>
      <p class="muted">Enter your Google / Gmail email to display it directly beneath <strong>Golden Calendar</strong> in the sidebar menu and use it as your default Passkey identity.</p>
      <div class="form-row-2">
        <label class="field">
          <span>Google / Gmail Email (Primary)</span>
          <input id="accGoogleEmail" type="email" value="${escapeHtml(state.accounts.googleEmail)}" placeholder="you@gmail.com" />
        </label>
        <label class="field">
          <span>Microsoft 365 / Outlook Email</span>
          <input id="accMsftEmail" type="email" value="${escapeHtml(state.accounts.microsoftEmail)}" placeholder="you@outlook.com" />
        </label>
      </div>
      <div class="form-row-3">
        <label class="field">
          <span>Facebook Handle</span>
          <input id="accFb" type="text" value="${escapeHtml(state.accounts.facebookHandle)}" placeholder="@facebook" />
        </label>
        <label class="field">
          <span>Instagram Handle</span>
          <input id="accIg" type="text" value="${escapeHtml(state.accounts.instagramHandle)}" placeholder="@instagram" />
        </label>
        <label class="field">
          <span>Threads Handle</span>
          <input id="accThreads" type="text" value="${escapeHtml(state.accounts.threadsHandle)}" placeholder="@threads" />
        </label>
      </div>
      <button id="saveAccountsBtn" class="btn btn-primary btn-sm" type="button">Save Accounts &amp; Update Sidebar</button>
    </section>

    <section id="sec-passkeys" class="settings-section">
      <div class="settings-sec-head"><span class="sec-num">3</span><strong>Passkeys (Google · 1Password · Apple iCloud Keychain)</strong></div>
      <div class="muted">
        WebAuthn Engine: <strong>${caps.supported && caps.secureContext ? 'Ready (HTTPS / FIDO2 ✓)' : 'Open over HTTPS to activate hardware passkeys'}</strong> · RP ID: <code>${escapeHtml(caps.rpId)}</code>
      </div>
      <div class="chip-row">
        ${Object.values(PASSKEY_PROVIDERS).map((p) => `<button class="chip-btn ${activePasskeyProvider === p.id ? 'active' : ''}" data-passkey-tab="${p.id}" type="button">${escapeHtml(p.displayName)}</button>`).join('')}
      </div>
      <div class="map-preview-card">
        <strong>${escapeHtml(provider.displayName)}</strong>
        <div class="muted">${escapeHtml(provider.tagline)}</div>
        <div style="display:flex;gap:8px;margin-top:6px;">
          <button id="createPasskeyBtn" class="btn btn-teal btn-sm" style="flex:1;" type="button">🔐 Create ${escapeHtml(provider.shortBadge)} Passkey</button>
          <button id="signinPasskeyBtn" class="btn btn-outline btn-sm" style="flex:1;" type="button">Sign In (${escapeHtml(provider.shortBadge)})</button>
        </div>
      </div>
      <div>
        <strong style="font-size:0.82rem;">First-Time Setup Steps (${escapeHtml(provider.displayName)})</strong>
        <ol class="step-list" style="margin-top:6px;">
          ${provider.firstTimeSteps.map((s) => `<li>${escapeHtml(s)}</li>`).join('')}
        </ol>
      </div>
      ${passkeyStatusText ? `<div style="color:var(--teal);font-weight:700;font-size:0.82rem;">${escapeHtml(passkeyStatusText)}</div>` : ''}
      ${state.passkeys.length ? `
        <div>
          <strong style="font-size:0.8rem;">Saved Passkeys (${state.passkeys.length})</strong>
          ${state.passkeys.map((pk) => `<div class="muted">✓ ${escapeHtml(pk.providerLabel)} · RP: ${escapeHtml(pk.rpId)}</div>`).join('')}
        </div>
      ` : ''}
    </section>

    <section id="sec-weather" class="settings-section">
      <div class="settings-sec-head"><span class="sec-num">4</span><strong>ZIP Code / Weather Location &amp; Day-to-Day Calendar Forecast</strong></div>
      <p class="muted">Linked Location: <strong>${escapeHtml(state.settings.weatherLocationName)}</strong>${state.settings.weatherZipCode ? ` · ZIP ${escapeHtml(state.settings.weatherZipCode)}` : ''}</p>
      <label class="checkbox-field">
        <input id="syncDayWeatherToggle" type="checkbox" ${state.settings.syncCalendarDayWeather !== false ? 'checked' : ''} />
        <span>Sync calendar day-to-day weather (links Agenda &amp; Week dates to your 7-day location forecast)</span>
      </label>
      <div class="form-row-2">
        <label class="field">
          <span>ZIP Code or City (e.g. 94107, 10001, Austin TX)</span>
          <input id="citySearchInput" type="text" value="${escapeHtml(state.settings.weatherZipCode || state.settings.weatherLocationName)}" placeholder="e.g. 94107 or Tokyo" />
        </label>
        <div style="display:flex;align-items:flex-end;gap:6px;">
          <button id="citySearchBtn" class="btn btn-primary btn-sm" type="button">Update ZIP / City</button>
          <button id="settingsAutoLocateBtn" class="btn btn-outline btn-sm" type="button">📍 Auto-Locate</button>
        </div>
      </div>
      <label class="checkbox-field">
        <input id="celsiusToggle" type="checkbox" ${state.settings.useCelsius ? 'checked' : ''} />
        <span>Display temperatures in Celsius (°C)</span>
      </label>
    </section>

    <section id="sec-feedback" class="settings-section">
      <div class="settings-sec-head"><span class="sec-num">5</span><strong>Feedback · Bug Reports &amp; Feature Requests</strong></div>
      <p class="muted">Report an issue or request a feature directly on the Golden Calendar GitHub Issue Tracker.</p>
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <a class="btn btn-outline btn-sm" href="https://github.com/AeonZeroX/Golden-Calendar/issues/new?labels=bug&title=%5BBug%5D%20" target="_blank" rel="noopener">🐞 Report a Bug on GitHub</a>
        <a class="btn btn-outline btn-sm" href="https://github.com/AeonZeroX/Golden-Calendar/issues/new?labels=enhancement&title=%5BFeature%5D%20" target="_blank" rel="noopener">💡 Request a Feature on GitHub</a>
      </div>
    </section>

    <section id="sec-purge" class="settings-section">
      <div class="settings-sec-head"><span class="sec-num">6</span><strong>Verified Account Purge</strong></div>
      <p class="muted">Type <code>PURGE</code> below to disconnect all saved emails, social handles, and passkeys on this browser.</p>
      <div style="display:flex;gap:8px;">
        <input id="purgeConfirmInput" type="text" placeholder="Type PURGE to confirm" style="flex:1;padding:7px 10px;border-radius:10px;border:1px solid var(--border);background:var(--surface);" />
        <button id="purgeAccountsBtn" class="btn btn-danger btn-sm" type="button" disabled>Purge Accounts</button>
      </div>
    </section>
  `;

  body.querySelectorAll('[data-theme-mode]').forEach((b) => {
    b.addEventListener('click', () => {
      state.settings.themeMode = b.dataset.themeMode;
      persist();
      applyThemeAndScale();
      renderSettingsModal();
    });
  });

  body.querySelectorAll('[data-accent]').forEach((b) => {
    b.addEventListener('click', () => {
      state.settings.accentId = b.dataset.accent;
      persist();
      applyThemeAndScale();
      renderSettingsModal();
    });
  });

  $('scaleSlider')?.addEventListener('input', (e) => {
    state.settings.scalePercent = Number(e.target.value);
    $('scaleReadout').textContent = `${state.settings.scalePercent}%`;
    persist();
    applyThemeAndScale();
  });

  $('mondayToggle')?.addEventListener('change', (e) => {
    state.settings.startWeekOnMonday = e.target.checked;
    persist();
    renderAll();
  });
  $('time24hToggle')?.addEventListener('change', (e) => {
    state.settings.use24HourTime = e.target.checked;
    persist();
    renderAll();
  });

  $('saveAccountsBtn')?.addEventListener('click', () => {
    state.accounts.googleEmail = $('accGoogleEmail').value.trim();
    state.accounts.microsoftEmail = $('accMsftEmail').value.trim();
    state.accounts.facebookHandle = $('accFb').value.trim();
    state.accounts.instagramHandle = $('accIg').value.trim();
    state.accounts.threadsHandle = $('accThreads').value.trim();
    if (state.accounts.googleEmail) state.profile.email = state.accounts.googleEmail;
    persist();
    renderAll();
    showToast('Saved accounts · Sidebar primary email updated ✓');
  });

  body.querySelectorAll('[data-passkey-tab]').forEach((b) => {
    b.addEventListener('click', () => {
      activePasskeyProvider = b.dataset.passkeyTab;
      renderSettingsModal();
    });
  });

  $('createPasskeyBtn')?.addEventListener('click', async () => {
    const primary = resolvePrimaryAccountDisplay(state.accounts, state.profile);
    const res = await createBrowserPasskey({
      username: primary.email || 'golden.user@goldencalendar.app',
      displayName: state.profile.displayName,
      providerId: activePasskeyProvider
    });
    passkeyStatusText = res.message;
    if (res.ok && res.credential) {
      state.passkeys = [...state.passkeys.filter((p) => p.credentialId !== res.credential.credentialId), res.credential];
      persist();
    }
    showToast(res.message);
    renderSettingsModal();
  });

  $('signinPasskeyBtn')?.addEventListener('click', async () => {
    const res = await signInBrowserPasskey({ providerId: activePasskeyProvider });
    passkeyStatusText = res.message;
    showToast(res.message);
    renderSettingsModal();
  });

  $('syncDayWeatherToggle')?.addEventListener('change', (e) => {
    state.settings.syncCalendarDayWeather = e.target.checked;
    persist();
    renderAll();
    showToast(e.target.checked ? 'Linked day-to-day calendar weather to location ✓' : 'Hidden day-to-day weather badges');
  });

  $('citySearchBtn')?.addEventListener('click', async () => {
    const q = $('citySearchInput').value.trim();
    const found = await searchCityCoordinates(q);
    if (!found) {
      showToast('ZIP code or city not found — check spelling or network');
      return;
    }
    state.settings.weatherLocationName = found.locationName;
    state.settings.weatherZipCode = found.zipCode || '';
    state.settings.weatherLatitude = found.latitude;
    state.settings.weatherLongitude = found.longitude;
    await refreshWeather(true);
    renderAll();
    renderSettingsModal();
  });

  $('settingsAutoLocateBtn')?.addEventListener('click', async () => {
    await triggerAutoLocate();
    renderSettingsModal();
  });

  $('celsiusToggle')?.addEventListener('change', (e) => {
    state.settings.useCelsius = e.target.checked;
    persist();
    renderWeatherUi();
  });

  const purgeInput = $('purgeConfirmInput');
  const purgeBtn = $('purgeAccountsBtn');
  purgeInput?.addEventListener('input', () => {
    purgeBtn.disabled = purgeInput.value.trim().toUpperCase() !== 'PURGE';
  });
  purgeBtn?.addEventListener('click', () => {
    state.accounts = createDefaultState(todayIso).accounts;
    state.profile.email = '';
    state.passkeys = [];
    passkeyStatusText = '';
    persist();
    renderAll();
    renderSettingsModal();
    showToast('Purged all connected accounts & passkeys');
  });
}

async function refreshWeather(force = false) {
  if (!force && !isWeatherRefreshDue(state.weather.fetchedAtMs)) return;
  const fresh = await fetchLiveWeather({
    latitude: state.settings.weatherLatitude,
    longitude: state.settings.weatherLongitude,
    locationName: state.settings.weatherLocationName,
    useCelsius: state.settings.useCelsius
  });
  state.weather = fresh;
  persist();
  renderWeatherUi();
  if (force) showToast(`Live weather updated: ${fresh.locationName}`);
}

async function triggerAutoLocate() {
  showToast('Detecting current location…');
  const detected = await autoDetectBrowserLocation();
  if (!detected) {
    showToast('Unable to auto-detect location — search a city in Settings');
    return;
  }
  state.settings.weatherLocationName = detected.locationName;
  state.settings.weatherLatitude = detected.latitude;
  state.settings.weatherLongitude = detected.longitude;
  await refreshWeather(true);
}

function openMobileDrawer() {
  $('leftSidebar').classList.add('open');
  $('drawerBackdrop').classList.remove('hidden');
}

function closeMobileDrawer() {
  $('leftSidebar').classList.remove('open');
  $('drawerBackdrop').classList.add('hidden');
}

function setupResizeHandles() {
  const bindDrag = (handleId, side) => {
    const handle = $(handleId);
    if (!handle) return;
    handle.addEventListener('pointerdown', (startEvt) => {
      startEvt.preventDefault();
      handle.classList.add('dragging');
      const startX = startEvt.clientX;
      const startW = side === 'left' ? state.settings.leftPanelPx : state.settings.rightPanelPx;
      const onMove = (e) => {
        const dx = e.clientX - startX;
        if (side === 'left') {
          state.settings.leftPanelPx = Math.max(220, Math.min(400, startW + dx));
        } else {
          state.settings.rightPanelPx = Math.max(260, Math.min(480, startW - dx));
        }
        applyThemeAndScale();
      };
      const onUp = () => {
        handle.classList.remove('dragging');
        window.removeEventListener('pointermove', onMove);
        window.removeEventListener('pointerup', onUp);
        persist();
      };
      window.addEventListener('pointermove', onMove);
      window.addEventListener('pointerup', onUp);
    });
  };
  bindDrag('leftResizeHandle', 'left');
  bindDrag('rightResizeHandle', 'right');
}

function renderAll() {
  applyThemeAndScale();
  const events = getFilteredEvents();
  renderSidebarAccount();
  renderTopbarHeader();
  renderMiniMonth(events);
  renderWeatherUi();
  renderPlatformFilters(events.length);
  renderMainStage(events);
  renderInspector();
}

function wireEvents() {
  $('sourcesToggleBtn')?.addEventListener('click', () => {
    const list = $('platformFiltersList');
    const btn = $('sourcesToggleBtn');
    const chev = $('sourcesToggleChevron');
    if (!list || !btn) return;
    const willOpen = list.classList.contains('hidden');
    list.classList.toggle('hidden', !willOpen);
    btn.setAttribute('aria-expanded', willOpen ? 'true' : 'false');
    if (chev) chev.textContent = willOpen ? '▴' : '▾';
  });
  $('drawerToggleBtn')?.addEventListener('click', openMobileDrawer);
  $('drawerBackdrop')?.addEventListener('click', closeMobileDrawer);
  $('todayBtn')?.addEventListener('click', jumpToToday);
  $('prevPeriodBtn')?.addEventListener('click', () => shiftPeriod(-1));
  $('nextPeriodBtn')?.addEventListener('click', () => shiftPeriod(1));
  $('miniPrevBtn')?.addEventListener('click', () => {
    const d = parseIsoDate(state.selectedDate);
    d.setMonth(d.getMonth() - 1);
    selectDate(toIsoDate(d));
  });
  $('miniNextBtn')?.addEventListener('click', () => {
    const d = parseIsoDate(state.selectedDate);
    d.setMonth(d.getMonth() + 1);
    selectDate(toIsoDate(d));
  });

  document.querySelectorAll('.view-tab').forEach((tab) => {
    tab.addEventListener('click', () => {
      state.viewMode = tab.dataset.view;
      persist();
      renderAll();
    });
  });

  $('searchInput')?.addEventListener('input', (e) => {
    state.searchQuery = e.target.value;
    renderAll();
  });

  $('weatherPillBtn')?.addEventListener('click', () => refreshWeather(true));
  $('autoLocateBtn')?.addEventListener('click', triggerAutoLocate);
  $('newEventBtn')?.addEventListener('click', () => openEventModal(null, state.selectedDate));
  $('themeQuickBtn')?.addEventListener('click', () => {
    const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
    state.settings.themeMode = isDark ? 'LIGHT' : 'DARK';
    persist();
    applyThemeAndScale();
  });
  $('inspectorToggleBtn')?.addEventListener('click', () => {
    state.settings.showRightPanel = !state.settings.showRightPanel;
    persist();
    applyThemeAndScale();
  });

  const openSettings = () => {
    $('settingsModal').classList.remove('hidden');
    renderSettingsModal();
    closeMobileDrawer();
  };
  $('settingsBtn')?.addEventListener('click', openSettings);
  $('sidebarAccountCard')?.addEventListener('click', () => {
    activeSettingsTab = 'PROFILE';
    openSettings();
  });
  $('settingsTabAllBtn')?.addEventListener('click', () => {
    activeSettingsTab = 'ALL';
    renderSettingsModal();
  });
  $('settingsTabProfileBtn')?.addEventListener('click', () => {
    activeSettingsTab = 'PROFILE';
    renderSettingsModal();
  });
  $('closeSettingsBtn')?.addEventListener('click', () => $('settingsModal').classList.add('hidden'));
  $('closeEventModalBtn')?.addEventListener('click', closeEventModal);
  $('cancelEventBtn')?.addEventListener('click', closeEventModal);
  $('closeIosInstallBtn')?.addEventListener('click', () => $('iosInstallModal').classList.add('hidden'));

  $('eventForm')?.addEventListener('submit', (e) => {
    e.preventDefault();
    const id = $('evtId').value || `gc-${Date.now()}`;
    const tags = $('evtTags').value
      .split(/[\s,]+/)
      .map(normalizeTag)
      .filter(Boolean);
    const record = {
      id,
      entryType: $('evtType').value,
      platform: $('evtPlatform').value,
      title: $('evtTitle').value.trim(),
      date: $('evtDate').value || todayIso,
      startTime: $('evtStart').value || '09:00',
      endTime: $('evtEnd').value || '10:00',
      isAllDay: $('evtAllDay').checked,
      location: $('evtLocation').value.trim(),
      meetingUrl: $('evtUrl').value.trim(),
      socialHandle: '',
      description: $('evtDescription').value.trim(),
      rsvpStatus: 'GOING',
      tags: [...new Set(tags)],
      isCompleted: false
    };
    const idx = state.events.findIndex((ev) => ev.id === id);
    if (idx >= 0) {
      record.isCompleted = state.events[idx].isCompleted;
      record.rsvpStatus = state.events[idx].rsvpStatus;
      state.events[idx] = record;
    } else {
      state.events.push(record);
    }
    selectedEventId = record.id;
    state.selectedDate = record.date;
    persist();
    closeEventModal();
    renderAll();
    showToast(`Saved "${record.title}"`);
  });

  $('deleteEventBtn')?.addEventListener('click', () => {
    const id = $('evtId').value;
    state.events = state.events.filter((e) => e.id !== id);
    selectedEventId = state.events[0]?.id || null;
    persist();
    closeEventModal();
    renderAll();
    showToast('Event deleted');
  });

  $('icsFileInput')?.addEventListener('change', async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const text = await file.text();
    const imported = importEventsFromIcs(text, file.name);
    if (imported.length === 0) {
      showToast('No VEVENT entries found in .ics file');
      return;
    }
    const existingIds = new Set(state.events.map((ev) => ev.id));
    const merged = imported.filter((ev) => !existingIds.has(ev.id));
    state.events.push(...merged);
    persist();
    renderAll();
    showToast(`Imported ${merged.length} events from ${file.name}`);
    e.target.value = '';
  });

  $('exportIcsBtn')?.addEventListener('click', () => {
    const ics = exportEventsToIcs(state.events);
    const blob = new Blob([ics], { type: 'text/calendar;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'golden-calendar.ics';
    a.click();
    URL.revokeObjectURL(url);
    showToast(`Exported ${state.events.length} items to golden-calendar.ics`);
  });

  // PWA Install Prompt (Chrome/Edge/Android + iOS Safari fallback)
  const installBtn = $('installPwaBtn');
  const isIosSafari = /iPhone|iPad|iPod/i.test(navigator.userAgent) && !window.matchMedia('(display-mode: standalone)').matches;
  if (isIosSafari && installBtn) {
    installBtn.classList.remove('hidden');
    installBtn.textContent = '📲 Add to iPhone';
  }
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    deferredInstallPrompt = e;
    installBtn?.classList.remove('hidden');
  });
  installBtn?.addEventListener('click', async () => {
    if (deferredInstallPrompt) {
      deferredInstallPrompt.prompt();
      await deferredInstallPrompt.userChoice;
      deferredInstallPrompt = null;
      installBtn.classList.add('hidden');
    } else if (isIosSafari) {
      $('iosInstallModal').classList.remove('hidden');
    }
  });

  // Keyboard shortcuts
  window.addEventListener('keydown', (e) => {
    if (['INPUT', 'TEXTAREA', 'SELECT'].includes(document.activeElement?.tagName)) return;
    if (e.key === 't' || e.key === 'T') jumpToToday();
    else if (e.key === 'n' || e.key === 'N') openEventModal(null, state.selectedDate);
    else if (e.key === '/') { e.preventDefault(); $('searchInput')?.focus(); }
    else if (e.key === '1') { state.viewMode = 'AGENDA'; persist(); renderAll(); }
    else if (e.key === '2') { state.viewMode = 'DAY'; persist(); renderAll(); }
    else if (e.key === '3') { state.viewMode = 'WEEK'; persist(); renderAll(); }
    else if (e.key === '4') { state.viewMode = 'MONTH'; persist(); renderAll(); }
    else if (e.key === 'd' || e.key === 'D') $('themeQuickBtn')?.click();
    else if (e.key === ',') openSettings();
    else if (e.key === 'Escape') {
      closeEventModal();
      $('settingsModal').classList.add('hidden');
      $('iosInstallModal').classList.add('hidden');
      $('yearPickerModal')?.classList.add('hidden');
      closeMobileDrawer();
    }
  });

  // Year & Mini Calendar Picker wiring
  $('miniMonthTitleBtn')?.addEventListener('click', () => openYearPicker(state.selectedDate, 'main'));
  $('evtOpenYearPickerBtn')?.addEventListener('click', () => openYearPicker($('evtDate')?.value || state.selectedDate, 'event'));
  $('closeYearPickerBtn')?.addEventListener('click', () => $('yearPickerModal')?.classList.add('hidden'));
  $('yearPickerCancelBtn')?.addEventListener('click', () => $('yearPickerModal')?.classList.add('hidden'));
  $('yearPickerPrevYearBtn')?.addEventListener('click', () => { yearPickerState.year -= 1; renderYearPicker(); });
  $('yearPickerNextYearBtn')?.addEventListener('click', () => { yearPickerState.year += 1; renderYearPicker(); });
  $('yearPickerTodayBtn')?.addEventListener('click', () => {
    const t = parseIsoDate(todayIso);
    yearPickerState.year = t.getFullYear();
    yearPickerState.month = t.getMonth();
    yearPickerState.draftIso = todayIso;
    renderYearPicker();
  });
  $('yearPickerConfirmBtn')?.addEventListener('click', () => {
    const picked = yearPickerState.draftIso;
    if (yearPickerState.target === 'event' && $('evtDate')) {
      $('evtDate').value = picked;
    } else {
      selectDate(picked, true);
    }
    $('yearPickerModal')?.classList.add('hidden');
  });

  setupResizeHandles();
}

const yearPickerState = {
  year: parseIsoDate(todayIso).getFullYear(),
  month: parseIsoDate(todayIso).getMonth(),
  draftIso: todayIso,
  target: 'main'
};

function openYearPicker(initialIso, target = 'main') {
  const safeIso = /^\d{4}-\d{2}-\d{2}$/.test(initialIso || '') ? initialIso : todayIso;
  const d = parseIsoDate(safeIso);
  yearPickerState.year = d.getFullYear();
  yearPickerState.month = d.getMonth();
  yearPickerState.draftIso = safeIso;
  yearPickerState.target = target;
  renderYearPicker();
  $('yearPickerModal')?.classList.remove('hidden');
}

function renderYearPicker() {
  const monthNames = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
  const shortMonths = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
  $('yearPickerYearLabel').textContent = String(yearPickerState.year);
  const focusedIso = `${yearPickerState.year}-${String(yearPickerState.month + 1).padStart(2, '0')}-01`;
  const cells = getMonthGridDates(focusedIso, false); // Always Sunday-first
  const weekdays = ['S', 'M', 'T', 'W', 'T', 'F', 'S'];
  $('yearPickerMiniCard').innerHTML = `
    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
      <strong>${monthNames[yearPickerState.month]} ${yearPickerState.year}</strong>
      <span style="font-size:0.78rem;color:var(--coral);font-weight:700;">Selected: ${yearPickerState.draftIso}</span>
    </div>
    <div class="mini-weekdays">${weekdays.map((d) => `<span>${d}</span>`).join('')}</div>
    <div class="mini-grid">
      ${cells.map((c) => {
        const cls = ['mini-day', !c.inCurrentMonth ? 'outside' : '', c.iso === todayIso ? 'today' : '', c.iso === yearPickerState.draftIso ? 'selected' : ''].filter(Boolean).join(' ');
        return `<button class="${cls}" type="button" data-yp-day="${c.iso}">${c.dayNumber}</button>`;
      }).join('')}
    </div>
  `;
  $('yearPickerMiniCard').querySelectorAll('button[data-yp-day]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const iso = btn.dataset.ypDay;
      const d = parseIsoDate(iso);
      yearPickerState.draftIso = iso;
      yearPickerState.year = d.getFullYear();
      yearPickerState.month = d.getMonth();
      renderYearPicker();
    });
  });
  $('yearPickerMonthsGrid').innerHTML = shortMonths.map((label, mIdx) => {
    const mIso = `${yearPickerState.year}-${String(mIdx + 1).padStart(2, '0')}-01`;
    const mCells = getMonthGridDates(mIso, false);
    const focused = mIdx === yearPickerState.month ? 'focused' : '';
    return `
      <button type="button" class="year-month-card ${focused}" data-yp-month="${mIdx}">
        <div class="ym-title">${label}</div>
        <div class="ym-grid">
          ${mCells.map((c) => {
            if (!c.inCurrentMonth) return '<span></span>';
            const cls = c.iso === yearPickerState.draftIso ? 'ym-selected' : (c.iso === todayIso ? 'ym-today' : '');
            return `<span class="${cls}">${c.dayNumber}</span>`;
          }).join('')}
        </div>
      </button>
    `;
  }).join('');
  $('yearPickerMonthsGrid').querySelectorAll('button[data-yp-month]').forEach((btn) => {
    btn.addEventListener('click', () => {
      yearPickerState.month = Number(btn.dataset.ypMonth);
      renderYearPicker();
    });
  });
  $('yearPickerConfirmBtn').textContent = `Use ${yearPickerState.draftIso}`;
}

function registerServiceWorker() {
  if ('serviceWorker' in navigator && (location.protocol === 'https:' || location.hostname === 'localhost')) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
}

function handleLaunchParams() {
  const params = new URLSearchParams(location.search);
  if (params.get('action') === 'new-event') openEventModal(null, todayIso);
  else if (params.get('action') === 'today') jumpToToday();
  else if (params.get('action') === 'year-picker') openYearPicker(todayIso, 'main');
}

// Boot Golden Calendar PWA
wireEvents();
renderAll();
registerServiceWorker();
refreshWeather(false);
setInterval(() => refreshWeather(false), HOURLY_REFRESH_MS);
handleLaunchParams();
