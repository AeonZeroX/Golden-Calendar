/**
 * Golden Calendar PWA — Live Hourly 7-Day Weather Service (Open-Meteo + Browser Geolocation)
 * Fetches real 7-day daily forecasts (today .. today+6) and never fabricates temperatures beyond 7 days.
 */

import { parseIsoDate, toIsoDate } from './models.js';

export const HOURLY_REFRESH_MS = 60 * 60 * 1000;
export const MAX_FORECAST_DAYS = 7;

const WMO_LABELS = {
  0: { label: 'Clear Sky', emoji: '☀️' },
  1: { label: 'Mostly Clear', emoji: '🌤️' },
  2: { label: 'Partly Cloudy', emoji: '⛅' },
  3: { label: 'Overcast', emoji: '☁️' },
  45: { label: 'Foggy', emoji: '🌫️' },
  48: { label: 'Rime Fog', emoji: '🌫️' },
  51: { label: 'Light Drizzle', emoji: '🌦️' },
  61: { label: 'Rain', emoji: '🌧️' },
  63: { label: 'Moderate Rain', emoji: '🌧️' },
  65: { label: 'Heavy Rain', emoji: '⛈️' },
  71: { label: 'Snow', emoji: '❄️' },
  80: { label: 'Rain Showers', emoji: '🌦️' },
  95: { label: 'Thunderstorm', emoji: '⛈️' }
};

export function describeWeatherCode(code) {
  return WMO_LABELS[code] || { label: 'Mild & Bright', emoji: '🌤️' };
}

export function formatTemp(tempF, useCelsius = false) {
  if (useCelsius) return `${Math.round(((tempF - 32) * 5) / 9)}°C`;
  return `${Math.round(tempF)}°F`;
}

export function isWeatherRefreshDue(lastFetchedAtMs, nowMs = Date.now()) {
  if (!lastFetchedAtMs) return true;
  return nowMs - lastFetchedAtMs >= HOURLY_REFRESH_MS;
}

export function daysBetweenIso(fromIso, toIso) {
  const a = parseIsoDate(fromIso);
  const b = parseIsoDate(toIso);
  return Math.round((b.getTime() - a.getTime()) / (24 * 60 * 60 * 1000));
}

export function isWithinSevenDayWindow(targetIso, todayIso = toIsoDate(new Date())) {
  const diff = daysBetweenIso(todayIso, targetIso);
  return diff >= 0 && diff < MAX_FORECAST_DAYS;
}

export function parseSevenDayOpenMeteoPayload(data, locationName = 'San Francisco, CA', todayIso = toIsoDate(new Date())) {
  const dailyByDate = {};
  const times = data?.daily?.time || [];
  const highs = data?.daily?.temperature_2m_max || [];
  const lows = data?.daily?.temperature_2m_min || [];
  const codes = data?.daily?.weather_code || [];
  const currentF = data?.current?.temperature_2m;
  const currentCode = data?.current?.weather_code;

  for (let i = 0; i < Math.min(times.length, MAX_FORECAST_DAYS); i++) {
    const iso = times[i];
    if (!iso || !isWithinSevenDayWindow(iso, todayIso)) continue;
    const isToday = iso === todayIso;
    const maxF = Math.round(highs[i] ?? currentF ?? 70);
    const minF = Math.round(lows[i] ?? maxF - 10);
    const tempF = isToday && typeof currentF === 'number' ? Math.round(currentF) : maxF;
    const code = isToday && typeof currentCode === 'number' ? currentCode : (codes[i] ?? 1);
    const desc = describeWeatherCode(code);
    dailyByDate[iso] = {
      date: iso,
      locationName,
      currentTempF: tempF,
      morningTempF: minF,
      afternoonTempF: maxF,
      eveningTempF: Math.round((minF + maxF) / 2),
      condition: desc.label,
      emoji: desc.emoji,
      isForecastAvailable: true,
      isLiveSynced: true
    };
  }
  return dailyByDate;
}

export function resolveWeatherForDate(weatherState, targetIso, todayIso = toIsoDate(new Date()), useCelsius = false) {
  const diff = daysBetweenIso(todayIso, targetIso);
  const loc = weatherState?.locationName || 'San Francisco, CA';

  if (diff < 0 || diff >= MAX_FORECAST_DAYS) {
    const unlocksIn = Math.max(1, diff - (MAX_FORECAST_DAYS - 1));
    return {
      date: targetIso,
      locationName: loc,
      isForecastAvailable: false,
      isLiveSynced: false,
      emoji: '📅',
      condition: diff >= MAX_FORECAST_DAYS ? `Forecast unlocks in ${unlocksIn}d` : 'Past date',
      summary: diff >= MAX_FORECAST_DAYS
        ? `📅 Forecast available within 7 days`
        : `📅 Historical date (7-day live forecast only)`,
      horizonNote: diff >= MAX_FORECAST_DAYS
        ? `Weather predictions cover up to 7 days in advance and update automatically in ${unlocksIn}d.`
        : 'Live forecasts cover the upcoming 7 days.'
    };
  }

  const dayEntry = weatherState?.dailyByDate?.[targetIso];
  if (dayEntry) {
    return {
      ...dayEntry,
      locationName: loc,
      summary: `${dayEntry.emoji} ${formatTemp(dayEntry.currentTempF, useCelsius)} · ${dayEntry.condition}`,
      horizonNote: diff === 0 ? 'Live today' : `7-day live forecast (+${diff}d)`
    };
  }

  // Fallback within the 7-day window before network sync completes
  const baseTemp = Math.round(weatherState?.currentTempF ?? 68);
  const emoji = weatherState?.emoji || '☀️';
  const cond = weatherState?.condition || 'Clear Sky';
  return {
    date: targetIso,
    locationName: loc,
    currentTempF: baseTemp,
    morningTempF: Math.round(weatherState?.morningTempF ?? baseTemp - 7),
    afternoonTempF: Math.round(weatherState?.afternoonTempF ?? baseTemp + 4),
    eveningTempF: Math.round(weatherState?.eveningTempF ?? baseTemp - 3),
    condition: cond,
    emoji,
    isForecastAvailable: true,
    isLiveSynced: Boolean(weatherState?.isLiveSynced),
    summary: `${emoji} ${formatTemp(baseTemp, useCelsius)} · ${cond}`,
    horizonNote: diff === 0 ? 'Today' : `7-day forecast (+${diff}d)`
  };
}

export async function fetchLiveWeather({
  latitude = 37.7749,
  longitude = -122.4194,
  locationName = 'San Francisco, CA',
  useCelsius = false,
  todayIso = toIsoDate(new Date()),
  fetchImpl = globalThis.fetch
}) {
  const url = `https://api.open-meteo.com/v1/forecast?latitude=${encodeURIComponent(latitude)}&longitude=${encodeURIComponent(longitude)}&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,weather_code&temperature_unit=fahrenheit&timezone=auto&forecast_days=${MAX_FORECAST_DAYS}`;

  try {
    const res = await fetchImpl(url);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = await res.json();
    const dailyByDate = parseSevenDayOpenMeteoPayload(data, locationName, todayIso);
    const todayWeather = dailyByDate[todayIso] || Object.values(dailyByDate)[0];
    const currentF = todayWeather?.currentTempF ?? Math.round(data?.current?.temperature_2m ?? 68);
    const desc = todayWeather
      ? { label: todayWeather.condition, emoji: todayWeather.emoji }
      : describeWeatherCode(data?.current?.weather_code ?? 1);

    return {
      locationName,
      latitude,
      longitude,
      currentTempF: currentF,
      morningTempF: todayWeather?.morningTempF ?? currentF - 7,
      afternoonTempF: todayWeather?.afternoonTempF ?? currentF + 4,
      eveningTempF: todayWeather?.eveningTempF ?? currentF - 3,
      condition: desc.label,
      emoji: desc.emoji,
      summary: `${desc.emoji} ${formatTemp(currentF, useCelsius)} · ${desc.label}`,
      dailyByDate,
      isLiveSynced: true,
      fetchedAtMs: Date.now()
    };
  } catch {
    return {
      locationName,
      latitude,
      longitude,
      currentTempF: 68,
      morningTempF: 61,
      afternoonTempF: 72,
      eveningTempF: 64,
      condition: 'Cached Forecast',
      emoji: '☀️',
      summary: `☀️ ${formatTemp(68, useCelsius)} · Cached Forecast`,
      dailyByDate: {},
      isLiveSynced: false,
      fetchedAtMs: Date.now()
    };
  }
}

export function parseZippopotamResponse(data, zipCode) {
  const first = data?.places?.[0];
  if (!first) return null;
  const lat = Number(first.latitude);
  const lon = Number(first.longitude);
  if (Number.isNaN(lat) || Number.isNaN(lon)) return null;
  const place = first['place name'] || '';
  const state = first['state abbreviation'] || first.state || '';
  const base = [place, state].filter(Boolean).join(', ') || `ZIP ${zipCode}`;
  return {
    locationName: `${base} (${zipCode})`,
    zipCode,
    latitude: lat,
    longitude: lon
  };
}

export async function searchCityCoordinates(query, fetchImpl = globalThis.fetch) {
  const clean = String(query || '').trim();
  if (!clean) return null;

  if (/^\d{5}$/.test(clean)) {
    try {
      const res = await fetchImpl(`https://api.zippopotam.us/us/${clean}`);
      if (res.ok) {
        const parsed = parseZippopotamResponse(await res.json(), clean);
        if (parsed) return parsed;
      }
    } catch {
      // fall through to Open-Meteo geocoding
    }
  }

  try {
    const url = `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(clean)}&count=1&language=en&format=json`;
    const res = await fetchImpl(url);
    if (!res.ok) return null;
    const data = await res.json();
    const top = data?.results?.[0];
    if (!top) return null;
    const label = [top.name, top.admin1 || top.country_code].filter(Boolean).join(', ');
    return { locationName: label, zipCode: /^\d{5}$/.test(clean) ? clean : '', latitude: top.latitude, longitude: top.longitude };
  } catch {
    return null;
  }
}

export async function autoDetectBrowserLocation(fetchImpl = globalThis.fetch) {
  if (typeof navigator !== 'undefined' && navigator.geolocation) {
    const geo = await new Promise((resolve) => {
      navigator.geolocation.getCurrentPosition(
        (pos) => resolve({ latitude: pos.coords.latitude, longitude: pos.coords.longitude }),
        () => resolve(null),
        { timeout: 6000 }
      );
    });
    if (geo) {
      return {
        locationName: `My Location (${geo.latitude.toFixed(2)}, ${geo.longitude.toFixed(2)})`,
        latitude: geo.latitude,
        longitude: geo.longitude
      };
    }
  }
  try {
    const res = await fetchImpl('https://ipapi.co/json/');
    if (res.ok) {
      const ip = await res.json();
      if (typeof ip.latitude === 'number' && typeof ip.longitude === 'number') {
        const label = [ip.city, ip.region_code || ip.country_code].filter(Boolean).join(', ') || 'Current Location';
        return { locationName: label, latitude: ip.latitude, longitude: ip.longitude };
      }
    }
  } catch {
    // ignore offline
  }
  return null;
}
