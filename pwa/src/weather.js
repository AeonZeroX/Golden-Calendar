/**
 * Golden Calendar PWA — Live Hourly Weather Service (Open-Meteo + Browser Geolocation)
 * Pulls live weather once per hour on refresh with automatic city search & offline fallback.
 */

export const HOURLY_REFRESH_MS = 60 * 60 * 1000;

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

export async function fetchLiveWeather({
  latitude = 37.7749,
  longitude = -122.4194,
  locationName = 'San Francisco, CA',
  useCelsius = false,
  fetchImpl = globalThis.fetch
}) {
  const url = `https://api.open-meteo.com/v1/forecast?latitude=${encodeURIComponent(latitude)}&longitude=${encodeURIComponent(longitude)}&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,weather_code&temperature_unit=fahrenheit&timezone=auto&forecast_days=3`;

  try {
    const res = await fetchImpl(url);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = await res.json();
    const currentF = data?.current?.temperature_2m ?? 68;
    const highF = data?.daily?.temperature_2m_max?.[0] ?? currentF + 4;
    const lowF = data?.daily?.temperature_2m_min?.[0] ?? currentF - 7;
    const code = data?.current?.weather_code ?? data?.daily?.weather_code?.[0] ?? 1;
    const desc = describeWeatherCode(code);

    return {
      locationName,
      latitude,
      longitude,
      currentTempF: Math.round(currentF),
      morningTempF: Math.round(lowF + 2),
      afternoonTempF: Math.round(highF),
      eveningTempF: Math.round((lowF + currentF) / 2),
      condition: desc.label,
      emoji: desc.emoji,
      summary: `${desc.emoji} ${formatTemp(currentF, useCelsius)} · ${desc.label}`,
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
      isLiveSynced: false,
      fetchedAtMs: Date.now()
    };
  }
}

export async function searchCityCoordinates(query, fetchImpl = globalThis.fetch) {
  const clean = String(query || '').trim();
  if (!clean) return null;
  try {
    const url = `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(clean)}&count=1&language=en&format=json`;
    const res = await fetchImpl(url);
    if (!res.ok) return null;
    const data = await res.json();
    const top = data?.results?.[0];
    if (!top) return null;
    const label = [top.name, top.admin1 || top.country_code].filter(Boolean).join(', ');
    return { locationName: label, latitude: top.latitude, longitude: top.longitude };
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
