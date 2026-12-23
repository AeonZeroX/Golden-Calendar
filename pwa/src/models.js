/**
 * Golden Calendar PWA — Core Domain Models, Date Helpers & Primary Account Resolution
 * Mirrors the Android Golden Calendar v2.16.0 data model by AeonZeroX.
 */

export const PLATFORMS = {
  GOOGLE_CALENDAR: { id: 'GOOGLE_CALENDAR', name: 'Google Calendar', short: 'Google', color: '#4285F4', icon: 'G', defaultUrl: 'https://calendar.google.com/' },
  MICROSOFT: { id: 'MICROSOFT', name: 'Microsoft 365 Outlook', short: 'Outlook', color: '#0078D4', icon: 'M', defaultUrl: 'https://outlook.live.com/calendar/' },
  APPLE_ICAL: { id: 'APPLE_ICAL', name: 'Apple iCloud / iCal (.ics)', short: 'iCloud', color: '#1D1D1F', icon: '', defaultUrl: 'https://www.icloud.com/calendar/' },
  FACEBOOK: { id: 'FACEBOOK', name: 'Facebook Events', short: 'Facebook', color: '#1877F2', icon: 'f', defaultUrl: 'https://www.facebook.com/events/' },
  INSTAGRAM: { id: 'INSTAGRAM', name: 'Instagram Events', short: 'Instagram', color: '#E1306C', icon: 'IG', defaultUrl: 'https://www.instagram.com/' },
  THREADS: { id: 'THREADS', name: 'Threads Events', short: 'Threads', color: '#7C4DFF', icon: '@', defaultUrl: 'https://www.threads.net/' },
  TASKS: { id: 'TASKS', name: 'Tasks & To Do', short: 'Tasks', color: '#00897B', icon: '✓', defaultUrl: 'https://tasks.google.com/' }
};

export const THEME_ACCENTS = [
  { id: 'GOLDEN_SUN', name: 'Golden Sun', primary: '#F59E0B', secondary: '#FF6D00' },
  { id: 'SUNRISE_CORAL', name: 'Sunrise Coral', primary: '#FF5A36', secondary: '#FFB340' },
  { id: 'OCEAN_BLUE', name: 'Ocean Blue', primary: '#2563EB', secondary: '#0EA5E9' },
  { id: 'EMERALD_MINT', name: 'Emerald Mint', primary: '#059669', secondary: '#14B8A6' },
  { id: 'ROYAL_VIOLET', name: 'Royal Violet', primary: '#7C3AED', secondary: '#EC4899' }
];

export const VIEW_MODES = ['AGENDA', 'DAY', 'WEEK', 'MONTH'];

export function toIsoDate(date) {
  const d = date instanceof Date ? date : new Date(date);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export function parseIsoDate(iso) {
  const [y, m, d] = String(iso).split('-').map(Number);
  return new Date(y, (m || 1) - 1, d || 1);
}

export function addDaysIso(iso, deltaDays) {
  const d = parseIsoDate(iso);
  d.setDate(d.getDate() + deltaDays);
  return toIsoDate(d);
}

export function getMonthGridDates(isoDate, startWeekOnMonday = false) {
  const anchor = parseIsoDate(isoDate);
  const firstOfMonth = new Date(anchor.getFullYear(), anchor.getMonth(), 1);
  const dow = firstOfMonth.getDay(); // 0=Sun..6=Sat
  const offset = startWeekOnMonday ? (dow === 0 ? 6 : dow - 1) : dow;
  const gridStart = new Date(firstOfMonth);
  gridStart.setDate(1 - offset);

  const cells = [];
  for (let i = 0; i < 42; i++) {
    const cell = new Date(gridStart);
    cell.setDate(gridStart.getDate() + i);
    cells.push({
      iso: toIsoDate(cell),
      dayNumber: cell.getDate(),
      inCurrentMonth: cell.getMonth() === anchor.getMonth()
    });
  }
  return cells;
}

export function getWeekDates(isoDate, startWeekOnMonday = false) {
  const anchor = parseIsoDate(isoDate);
  const dow = anchor.getDay();
  const offset = startWeekOnMonday ? (dow === 0 ? 6 : dow - 1) : dow;
  const start = new Date(anchor);
  start.setDate(anchor.getDate() - offset);
  const days = [];
  for (let i = 0; i < 7; i++) {
    const d = new Date(start);
    d.setDate(start.getDate() + i);
    days.push(toIsoDate(d));
  }
  return days;
}

export function formatTime(hhmm, use24Hour = false) {
  if (!hhmm || !hhmm.includes(':')) return hhmm || '';
  if (use24Hour) {
    const [hStr, mStr] = hhmm.split(':');
    return `${String(Number(hStr)).padStart(2, '0')}:${String(Number(mStr)).padStart(2, '0')}`;
  }
  return formatTime12h(hhmm);
}

export function formatTimeRange(startTime, endTime, isAllDay = false, use24Hour = false) {
  if (isAllDay) return 'All day';
  return `${formatTime(startTime, use24Hour)} – ${formatTime(endTime, use24Hour)}`;
}

export function formatTime12h(hhmm) {
  if (!hhmm || !hhmm.includes(':')) return hhmm || '';
  const [hStr, mStr] = hhmm.split(':');
  const h = Number(hStr);
  const suffix = h >= 12 ? 'PM' : 'AM';
  const h12 = h % 12 === 0 ? 12 : h % 12;
  return `${h12}:${mStr} ${suffix}`;
}

export function normalizeTag(raw) {
  const cleaned = String(raw || '').trim().replace(/^#+/, '').replace(/\s+/g, '');
  return cleaned ? `#${cleaned.toLowerCase()}` : '';
}

/**
 * Resolves the primary account email to display directly beneath "Golden Calendar"
 * in the sidebar menu, prioritizing connected Google / Gmail accounts.
 */
export function resolvePrimaryAccountDisplay(accounts = {}, profile = {}) {
  const cleanEmail = (v) => {
    const s = String(v || '').trim();
    return s.includes('@') && !s.startsWith('@') ? s : '';
  };
  const isGmail = (e) => {
    const lower = e.toLowerCase();
    return lower.endsWith('@gmail.com') || lower.endsWith('@googlemail.com');
  };

  const googleEmail = cleanEmail(accounts.googleEmail) ||
    (isGmail(cleanEmail(profile.email)) ? cleanEmail(profile.email) : '');

  if (googleEmail) {
    return {
      email: googleEmail,
      providerBadge: isGmail(googleEmail) ? 'Google · Gmail' : 'Google Account',
      isGoogleGmail: true,
      hasAccount: true
    };
  }

  const profileEmail = cleanEmail(profile.email);
  if (profileEmail) {
    const lower = profileEmail.toLowerCase();
    let badge = 'Primary Email';
    if (lower.endsWith('@outlook.com') || lower.endsWith('@hotmail.com') || lower.endsWith('@live.com')) {
      badge = 'Microsoft 365';
    } else if (lower.endsWith('@icloud.com') || lower.endsWith('@me.com')) {
      badge = 'Apple iCloud';
    }
    return { email: profileEmail, providerBadge: badge, isGoogleGmail: false, hasAccount: true };
  }

  const msftEmail = cleanEmail(accounts.microsoftEmail);
  if (msftEmail) {
    return { email: msftEmail, providerBadge: 'Microsoft 365', isGoogleGmail: false, hasAccount: true };
  }

  const appleEmail = cleanEmail(accounts.appleEmail);
  if (appleEmail) {
    return { email: appleEmail, providerBadge: 'Apple iCloud', isGoogleGmail: false, hasAccount: true };
  }

  return {
    email: '',
    providerBadge: 'Sign in (Google / Passkey)',
    isGoogleGmail: false,
    hasAccount: false
  };
}

/**
 * Resolves the best external clickable URL for an event (meeting link, social handle, or platform default).
 */
export function resolveExternalEventUrl(event) {
  const direct = String(event.meetingUrl || '').trim();
  if (/^https?:\/\//i.test(direct)) return direct;
  const handle = String(event.socialHandle || '').trim();
  if (/^https?:\/\//i.test(handle)) return handle;
  if (handle.startsWith('fb.com/') || handle.startsWith('facebook.com/')) return `https://${handle}`;
  if (handle.startsWith('threads.net/') || handle.startsWith('instagram.com/')) return `https://${handle}`;
  if (event.platform === 'THREADS' && handle.startsWith('@')) {
    return `https://www.threads.net/${handle}`;
  }
  if (event.platform === 'INSTAGRAM' && handle.startsWith('@')) {
    return `https://www.instagram.com/${handle.slice(1)}/`;
  }
  return PLATFORMS[event.platform]?.defaultUrl || 'https://calendar.google.com/';
}

/**
 * Builds a clean Google Maps search/directions URL from an event location or embedded maps link.
 */
export function resolveMapsLink(location = '', description = '') {
  const combined = `${location} ${description}`;
  const mapsMatch = combined.match(/https?:\/\/(?:maps\.google\.com|www\.google\.com\/maps|maps\.app\.goo\.gl)\S+/i);
  if (mapsMatch) return mapsMatch[0];
  const loc = String(location || '').trim();
  if (!loc || /zoom|meet|teams|online|virtual/i.test(loc)) return '';
  return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(loc)}`;
}

export function createStarterEvents(todayIso) {
  const tomorrow = addDaysIso(todayIso, 1);
  const inTwoDays = addDaysIso(todayIso, 2);
  return [
    {
      id: 'gc-welcome-1',
      title: 'Morning Kickoff & Weekly Priorities',
      date: todayIso,
      startTime: '09:30',
      endTime: '10:15',
      isAllDay: false,
      platform: 'GOOGLE_CALENDAR',
      entryType: 'EVENT',
      location: 'San Francisco, CA',
      description: 'Review key milestones across Android, iOS, and Golden Calendar Web PWA.',
      meetingUrl: 'https://calendar.google.com/',
      socialHandle: '',
      rsvpStatus: 'GOING',
      tags: ['#work', '#focus'],
      isCompleted: false
    },
    {
      id: 'gc-task-1',
      title: 'Enable Google, 1Password or Apple Passkey',
      date: todayIso,
      startTime: '11:00',
      endTime: '11:30',
      isAllDay: false,
      platform: 'TASKS',
      entryType: 'TASK',
      location: '',
      description: 'Open Settings → Passkeys to enroll your preferred WebAuthn passkey ecosystem.',
      meetingUrl: '',
      socialHandle: '',
      rsvpStatus: 'GOING',
      tags: ['#security', '#passkeys'],
      isCompleted: false
    },
    {
      id: 'gc-outlook-1',
      title: 'Product Sync (Microsoft Teams)',
      date: todayIso,
      startTime: '14:00',
      endTime: '14:45',
      isAllDay: false,
      platform: 'MICROSOFT',
      entryType: 'EVENT',
      location: 'Microsoft Teams',
      description: 'Cross-platform sync for Outlook 365 calendars and To Do tasks.',
      meetingUrl: 'https://outlook.live.com/calendar/',
      socialHandle: '',
      rsvpStatus: 'GOING',
      tags: ['#outlook', '#team'],
      isCompleted: false
    },
    {
      id: 'gc-social-1',
      title: 'Golden Hour Design Meetup',
      date: tomorrow,
      startTime: '18:00',
      endTime: '20:00',
      isAllDay: false,
      platform: 'FACEBOOK',
      entryType: 'EVENT',
      location: 'Ferry Building, San Francisco, CA',
      description: 'Community meetup synced from Facebook Events & Threads.',
      meetingUrl: 'https://www.facebook.com/events/',
      socialHandle: 'fb.com/events/golden-hour-meetup',
      rsvpStatus: 'MAYBE',
      tags: ['#facebook', '#community'],
      isCompleted: false
    },
    {
      id: 'gc-threads-1',
      title: 'Live Q&A Thread: Golden Calendar PWA & iOS',
      date: inTwoDays,
      startTime: '17:00',
      endTime: '18:00',
      isAllDay: false,
      platform: 'THREADS',
      entryType: 'EVENT',
      location: 'Threads Live',
      description: 'Share feedback and feature ideas for the Web PWA & iOS SwiftUI build.',
      meetingUrl: 'https://www.threads.net/',
      socialHandle: '@aeonzerox',
      rsvpStatus: 'GOING',
      tags: ['#threads', '#launch'],
      isCompleted: false
    }
  ];
}
