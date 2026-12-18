import test from 'node:test';
import assert from 'node:assert/strict';

import {
  getMonthGridDates,
  getWeekDates,
  normalizeTag,
  resolveExternalEventUrl,
  resolveMapsLink,
  resolvePrimaryAccountDisplay
} from '../src/models.js';
import { exportEventsToIcs, importEventsFromIcs } from '../src/ics.js';
import { PASSKEY_PROVIDERS, buildWebAuthnCreationOptions, buildWebAuthnRequestOptions } from '../src/passkey.js';
import {
  HOURLY_REFRESH_MS,
  formatTemp,
  isWeatherRefreshDue,
  isWithinSevenDayWindow,
  parseSevenDayOpenMeteoPayload,
  parseZippopotamResponse,
  resolveWeatherForDate
} from '../src/weather.js';
import { createDefaultState, loadPersistedState, savePersistedState } from '../src/storage.js';

test('resolvePrimaryAccountDisplay prioritizes Google/Gmail over Outlook and blank profile', () => {
  assert.equal(resolvePrimaryAccountDisplay({}, {}).hasAccount, false);

  const msOnly = resolvePrimaryAccountDisplay({ microsoftEmail: 'work@outlook.com' }, {});
  assert.equal(msOnly.email, 'work@outlook.com');
  assert.equal(msOnly.providerBadge, 'Microsoft 365');
  assert.equal(msOnly.isGoogleGmail, false);

  const googleAndMs = resolvePrimaryAccountDisplay(
    { googleEmail: 'aeon@gmail.com', microsoftEmail: 'work@outlook.com' },
    {}
  );
  assert.equal(googleAndMs.email, 'aeon@gmail.com');
  assert.equal(googleAndMs.providerBadge, 'Google · Gmail');
  assert.equal(googleAndMs.isGoogleGmail, true);
});

test('month grid always produces 42 cells and week grid produces 7 days', () => {
  const month = getMonthGridDates('2026-12-17', false);
  assert.equal(month.length, 42);
  assert.ok(month.some((c) => c.iso === '2026-12-17' && c.inCurrentMonth));

  const week = getWeekDates('2026-12-17', true);
  assert.equal(week.length, 7);
  assert.ok(week.includes('2026-12-17'));
});

test('RFC 5545 .ics export and import round-trips events cleanly', () => {
  const sample = [
    {
      id: 'evt-roundtrip-1',
      title: 'Golden Launch, Sync',
      date: '2026-12-18',
      startTime: '10:30',
      endTime: '11:30',
      isAllDay: false,
      platform: 'GOOGLE_CALENDAR',
      location: 'San Francisco, CA',
      description: 'Line 1\nLine 2',
      meetingUrl: 'https://meet.google.com/abc-def',
      tags: ['#launch', '#pwa']
    }
  ];
  const ics = exportEventsToIcs(sample);
  assert.ok(ics.includes('BEGIN:VCALENDAR'));
  assert.ok(ics.includes('PRODID:-//Golden Calendar//Web PWA v2.16.0//EN'));

  const parsed = importEventsFromIcs(ics, 'google-export.ics');
  assert.equal(parsed.length, 1);
  assert.equal(parsed[0].title, 'Golden Launch, Sync');
  assert.equal(parsed[0].date, '2026-12-18');
  assert.equal(parsed[0].startTime, '10:30');
  assert.equal(parsed[0].location, 'San Francisco, CA');
  assert.equal(parsed[0].platform, 'GOOGLE_CALENDAR');
  assert.ok(parsed[0].tags.includes('#launch'));
});

test('WebAuthn Passkey options support Google, 1Password, and Apple iCloud Keychain with 4 first-time steps', () => {
  for (const key of ['GOOGLE_PASSKEY', 'ONE_PASSWORD', 'APPLE_ICLOUD_PASSKEY']) {
    assert.equal(PASSKEY_PROVIDERS[key].firstTimeSteps.length, 4);
  }

  const gOpts = buildWebAuthnCreationOptions({
    username: 'aeon@gmail.com',
    displayName: 'AeonZeroX',
    providerId: 'GOOGLE_PASSKEY',
    rpId: 'aeonzerox.github.io'
  });
  assert.equal(gOpts.rp.id, 'aeonzerox.github.io');
  assert.equal(gOpts.authenticatorSelection.authenticatorAttachment, 'platform');
  assert.deepEqual(gOpts.hints, ['client-device']);

  const onePassOpts = buildWebAuthnCreationOptions({
    username: 'aeon@gmail.com',
    displayName: 'AeonZeroX',
    providerId: 'ONE_PASSWORD',
    rpId: 'aeonzerox.github.io'
  });
  assert.equal(onePassOpts.authenticatorSelection.authenticatorAttachment, undefined);

  const appleCrossOpts = buildWebAuthnCreationOptions({
    username: 'aeon@gmail.com',
    displayName: 'AeonZeroX',
    providerId: 'APPLE_ICLOUD_PASSKEY',
    rpId: 'aeonzerox.github.io',
    isAppleDevice: false
  });
  assert.equal(appleCrossOpts.authenticatorSelection.authenticatorAttachment, 'cross-platform');
  assert.equal(appleCrossOpts.hints[0], 'hybrid');

  const appleSafariOpts = buildWebAuthnCreationOptions({
    username: 'aeon@gmail.com',
    displayName: 'AeonZeroX',
    providerId: 'APPLE_ICLOUD_PASSKEY',
    rpId: 'aeonzerox.github.io',
    isAppleDevice: true
  });
  assert.equal(appleSafariOpts.authenticatorSelection.authenticatorAttachment, 'platform');

  const reqOpts = buildWebAuthnRequestOptions({
    providerId: 'APPLE_ICLOUD_PASSKEY',
    rpId: 'aeonzerox.github.io'
  });
  assert.equal(reqOpts.rpId, 'aeonzerox.github.io');
  assert.equal(reqOpts.hints[0], 'hybrid');
});

test('weather hourly cadence, tag normalization, external URLs, maps & local storage work', () => {
  assert.equal(formatTemp(68, false), '68°F');
  assert.equal(formatTemp(68, true), '20°C');
  assert.equal(isWeatherRefreshDue(0, 1000), true);
  assert.equal(isWeatherRefreshDue(1000, 1000 + HOURLY_REFRESH_MS - 1), false);
  assert.equal(isWeatherRefreshDue(1000, 1000 + HOURLY_REFRESH_MS), true);

  assert.equal(normalizeTag('  Golden  '), '#golden');
  assert.equal(
    resolveExternalEventUrl({ platform: 'THREADS', socialHandle: '@aeonzerox' }),
    'https://www.threads.net/@aeonzerox'
  );
  assert.ok(resolveMapsLink('Ferry Building, San Francisco').includes('google.com/maps/search'));

  const mem = new Map();
  const fakeStorage = {
    getItem: (k) => mem.get(k) ?? null,
    setItem: (k, v) => mem.set(k, v)
  };
  const def = createDefaultState('2026-12-17');
  def.accounts.googleEmail = 'aeon@gmail.com';
  def.profile.displayName = 'AeonZeroX';
  def.profile.bio = 'Calendar Architect';
  def.profile.avatarPreset = 'INITIALS_BLUE';
  savePersistedState(def, fakeStorage);
  const reloaded = loadPersistedState(fakeStorage, '2026-12-17');
  assert.equal(reloaded.accounts.googleEmail, 'aeon@gmail.com');
  assert.equal(reloaded.profile.displayName, 'AeonZeroX');
  assert.equal(reloaded.profile.bio, 'Calendar Architect');
  assert.equal(reloaded.profile.avatarPreset, 'INITIALS_BLUE');
  assert.equal(reloaded.events.length, 5);
});

test('7-day weather forecast returns accurate day-specific predictions for days 0..6 and blocks fabricated temps beyond 7 days', () => {
  const today = '2026-12-17';
  assert.equal(isWithinSevenDayWindow('2026-12-17', today), true);
  assert.equal(isWithinSevenDayWindow('2026-12-23', today), true);  // +6 days (7th day)
  assert.equal(isWithinSevenDayWindow('2026-12-24', today), false); // +7 days (beyond 7-day window)
  assert.equal(isWithinSevenDayWindow('2026-12-16', today), false); // past date

  const samplePayload = {
    current: { temperature_2m: 67, weather_code: 0 },
    daily: {
      time: ['2026-12-17', '2026-12-18', '2026-12-19', '2026-12-20', '2026-12-21', '2026-12-22', '2026-12-23'],
      temperature_2m_max: [70, 64, 58, 61, 66, 72, 74],
      temperature_2m_min: [54, 50, 48, 49, 52, 55, 57],
      weather_code: [0, 2, 61, 3, 1, 0, 0]
    }
  };
  const dailyByDate = parseSevenDayOpenMeteoPayload(samplePayload, 'San Francisco, CA', today);
  assert.equal(Object.keys(dailyByDate).length, 7);

  const weatherState = { locationName: 'San Francisco, CA', dailyByDate };
  const rainySat = resolveWeatherForDate(weatherState, '2026-12-19', today, false);
  assert.equal(rainySat.isForecastAvailable, true);
  assert.equal(rainySat.afternoonTempF, 58);
  assert.equal(rainySat.condition, 'Rain');

  const futureBeyond = resolveWeatherForDate(weatherState, '2026-12-26', today, false);
  assert.equal(futureBeyond.isForecastAvailable, false);
  assert.ok(futureBeyond.summary.includes('7 days'));

  const zipParsed = parseZippopotamResponse(
    { places: [{ 'place name': 'Austin', 'state abbreviation': 'TX', latitude: '30.2672', longitude: '-97.7431' }] },
    '78701'
  );
  assert.equal(zipParsed.locationName, 'Austin, TX (78701)');
  assert.equal(zipParsed.zipCode, '78701');
  assert.equal(zipParsed.latitude, 30.2672);
});
