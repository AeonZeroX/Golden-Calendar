/**
 * Golden Calendar PWA — RFC 5545 iCalendar (.ics) Import & Export Engine
 * Compatible with Google Calendar, Apple iCloud Calendar, and Microsoft Outlook exports.
 */

import { toIsoDate } from './models.js';

function escapeIcsText(value = '') {
  return String(value)
    .replace(/\\/g, '\\\\')
    .replace(/\r?\n/g, '\\n')
    .replace(/,/g, '\\,')
    .replace(/;/g, '\\;');
}

function unescapeIcsText(value = '') {
  return String(value)
    .replace(/\\n/gi, '\n')
    .replace(/\\,/g, ',')
    .replace(/\\;/g, ';')
    .replace(/\\\\/g, '\\');
}

function formatIcsDateTime(isoDate, hhmm = '09:00') {
  const datePart = isoDate.replace(/-/g, '');
  const [h = '09', m = '00'] = String(hhmm).split(':');
  return `${datePart}T${h.padStart(2, '0')}${m.padStart(2, '0')}00`;
}

export function exportEventsToIcs(events = []) {
  const lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//Golden Calendar//Web PWA v2.16.0//EN',
    'CALSCALE:GREGORIAN',
    'X-WR-CALNAME:Golden Calendar'
  ];

  const stamp = new Date().toISOString().replace(/[-:]/g, '').replace(/\.\d+Z$/, 'Z');
  for (const evt of events) {
    lines.push('BEGIN:VEVENT');
    lines.push(`UID:${escapeIcsText(evt.id)}@goldencalendar.app`);
    lines.push(`DTSTAMP:${stamp}`);
    if (evt.isAllDay) {
      lines.push(`DTSTART;VALUE=DATE:${evt.date.replace(/-/g, '')}`);
    } else {
      lines.push(`DTSTART:${formatIcsDateTime(evt.date, evt.startTime)}`);
      lines.push(`DTEND:${formatIcsDateTime(evt.date, evt.endTime)}`);
    }
    lines.push(`SUMMARY:${escapeIcsText(evt.title)}`);
    if (evt.description) lines.push(`DESCRIPTION:${escapeIcsText(evt.description)}`);
    if (evt.location) lines.push(`LOCATION:${escapeIcsText(evt.location)}`);
    if (evt.meetingUrl) lines.push(`URL:${evt.meetingUrl}`);
    if (evt.tags?.length) {
      lines.push(`CATEGORIES:${evt.tags.map((t) => t.replace(/^#/, '')).join(',')}`);
    }
    lines.push('END:VEVENT');
  }

  lines.push('END:VCALENDAR');
  return lines.join('\r\n');
}

function parseIcsDateValue(raw = '') {
  const val = raw.trim();
  const dateOnly = /^(\d{4})(\d{2})(\d{2})$/.exec(val);
  if (dateOnly) {
    return { date: `${dateOnly[1]}-${dateOnly[2]}-${dateOnly[3]}`, time: '09:00', isAllDay: true };
  }
  const dt = /^(\d{4})(\d{2})(\d{2})T(\d{2})(\d{2})/.exec(val);
  if (dt) {
    return {
      date: `${dt[1]}-${dt[2]}-${dt[3]}`,
      time: `${dt[4]}:${dt[5]}`,
      isAllDay: false
    };
  }
  return { date: toIsoDate(new Date()), time: '09:00', isAllDay: false };
}

export function importEventsFromIcs(icsText = '', sourceName = 'calendar.ics') {
  // Unfold RFC 5545 folded lines (CRLF + space/tab)
  const unfolded = String(icsText).replace(/\r?\n[ \t]/g, '');
  const lines = unfolded.split(/\r?\n/);

  const imported = [];
  let current = null;

  for (const line of lines) {
    if (line === 'BEGIN:VEVENT') {
      current = {};
    } else if (line === 'END:VEVENT' && current) {
      const start = parseIcsDateValue(current.DTSTART || '');
      const end = current.DTEND ? parseIcsDateValue(current.DTEND) : { time: '10:00' };
      const cats = (current.CATEGORIES || '')
        .split(',')
        .map((c) => c.trim())
        .filter(Boolean)
        .map((c) => (c.startsWith('#') ? c.toLowerCase() : `#${c.toLowerCase()}`));

      imported.push({
        id: `ics-${(current.UID || `${Date.now()}-${imported.length}`).replace(/[^a-zA-Z0-9_-]/g, '').slice(0, 40)}`,
        title: unescapeIcsText(current.SUMMARY || 'Imported Event'),
        date: start.date,
        startTime: start.time,
        endTime: end.time || '10:00',
        isAllDay: start.isAllDay,
        platform: sourceName.toLowerCase().includes('google') ? 'GOOGLE_CALENDAR' : 'APPLE_ICAL',
        entryType: 'EVENT',
        location: unescapeIcsText(current.LOCATION || ''),
        description: unescapeIcsText(current.DESCRIPTION || `Imported from ${sourceName}`),
        meetingUrl: current.URL || '',
        socialHandle: '',
        rsvpStatus: 'GOING',
        tags: [...new Set(['#ical', ...cats])],
        isCompleted: false
      });
      current = null;
    } else if (current) {
      const colonIdx = line.indexOf(':');
      if (colonIdx > 0) {
        const key = line.slice(0, colonIdx).split(';')[0].toUpperCase();
        const val = line.slice(colonIdx + 1);
        current[key] = val;
      }
    }
  }

  return imported;
}
