/**
 * Golden Calendar PWA — Local Persistence Layer (localStorage with safe fallback)
 */

import { createStarterEvents, toIsoDate } from './models.js';

export const STORAGE_KEY = 'golden_calendar_pwa_state_v1';

export function createDefaultState(todayIso = toIsoDate(new Date())) {
  return {
    version: '2.28.0',
    selectedDate: todayIso,
    viewMode: 'AGENDA',
    searchQuery: '',
    events: createStarterEvents(todayIso),
    widgetConfig: {
      viewMode: 'CALENDAR',
      disabledPlatforms: []
    },
    enabledPlatforms: {
      GOOGLE_CALENDAR: true,
      MICROSOFT: true,
      APPLE_ICAL: true,
      FACEBOOK: true,
      INSTAGRAM: true,
      THREADS: true,
      TASKS: true
    },
    accounts: {
      googleEmail: '',
      microsoftEmail: '',
      appleEmail: '',
      facebookHandle: '',
      instagramHandle: '',
      threadsHandle: ''
    },
    profile: {
      displayName: 'Golden Calendar User',
      username: '',
      email: '',
      bio: '',
      phone: '',
      location: '',
      avatarDataUrl: '',
      avatarPreset: 'GOLDEN_SUN'
    },
    passkeys: [],
    customCalendars: [],
    exchangeConfig: {
      isConnected: false,
      email: '',
      domain: '',
      serverUrl: '',
      protocol: 'ActiveSync',
      useWorkProfile: false
    },
    settings: {
      themeMode: 'SYSTEM', // LIGHT | DARK | SYSTEM
      accentId: 'GOLDEN_SUN',
      scalePercent: 100,
      useCelsius: false,
      use24HourTime: false,
      useWorkProfile: false,
      startWeekOnMonday: false,
      weatherLocationName: 'San Francisco, CA',
      weatherZipCode: '',
      weatherLatitude: 37.7749,
      weatherLongitude: -122.4194,
      syncCalendarDayWeather: true,
      leftPanelPx: 276,
      rightPanelPx: 330,
      showRightPanel: true
    },
    weather: {
      locationName: 'San Francisco, CA',
      currentTempF: 68,
      morningTempF: 61,
      afternoonTempF: 72,
      eveningTempF: 64,
      condition: 'Clear Sky',
      emoji: '☀️',
      summary: '☀️ 68°F · Clear Sky',
      dailyByDate: {},
      isLiveSynced: false,
      fetchedAtMs: 0
    }
  };
}

export function loadPersistedState(storage = globalThis.localStorage, todayIso = toIsoDate(new Date())) {
  const defaults = createDefaultState(todayIso);
  try {
    const raw = storage?.getItem(STORAGE_KEY);
    if (!raw) return defaults;
    const parsed = JSON.parse(raw);
    return {
      ...defaults,
      ...parsed,
      selectedDate: parsed.selectedDate || todayIso,
      enabledPlatforms: { ...defaults.enabledPlatforms, ...(parsed.enabledPlatforms || {}) },
      accounts: { ...defaults.accounts, ...(parsed.accounts || {}) },
      profile: { ...defaults.profile, ...(parsed.profile || {}) },
      settings: { ...defaults.settings, ...(parsed.settings || {}) },
      weather: { ...defaults.weather, ...(parsed.weather || {}) },
      events: Array.isArray(parsed.events) ? parsed.events : defaults.events,
      passkeys: Array.isArray(parsed.passkeys) ? parsed.passkeys : [],
      customCalendars: Array.isArray(parsed.customCalendars) ? parsed.customCalendars : [],
      widgetConfig: { ...defaults.widgetConfig, ...(parsed.widgetConfig || {}) }
    };
  } catch {
    return defaults;
  }
}

export function savePersistedState(state, storage = globalThis.localStorage) {
  try {
    storage?.setItem(STORAGE_KEY, JSON.stringify(state));
    return true;
  } catch {
    return false;
  }
}
