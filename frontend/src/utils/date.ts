interface ZonedParts {
  year: number
  month: number
  day: number
  hour: number
  minute: number
  second: number
}

const formatterCache = new Map<string, Intl.DateTimeFormat>()

function formatterFor(timeZone: string): Intl.DateTimeFormat {
  const existing = formatterCache.get(timeZone)
  if (existing) {
    return existing
  }
  const formatter = new Intl.DateTimeFormat('en-CA', {
    timeZone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hourCycle: 'h23'
  })
  formatterCache.set(timeZone, formatter)
  return formatter
}

function zonedParts(date: Date, timeZone: string): ZonedParts {
  const values = Object.fromEntries(
    formatterFor(timeZone)
      .formatToParts(date)
      .filter(part => part.type !== 'literal')
      .map(part => [part.type, part.value])
  )
  return {
    year: Number(values.year),
    month: Number(values.month),
    day: Number(values.day),
    hour: Number(values.hour),
    minute: Number(values.minute),
    second: Number(values.second)
  }
}

function offsetMilliseconds(date: Date, timeZone: string): number {
  const parts = zonedParts(date, timeZone)
  const representedAsUtc = Date.UTC(
    parts.year,
    parts.month - 1,
    parts.day,
    parts.hour,
    parts.minute,
    parts.second
  )
  return representedAsUtc - date.getTime()
}

export function instantToLocalInput(instant: string, timeZone: string): string {
  const date = new Date(instant)
  const parts = zonedParts(date, timeZone)
  return [
    String(parts.year).padStart(4, '0'),
    String(parts.month).padStart(2, '0'),
    String(parts.day).padStart(2, '0')
  ].join('-') + 'T' + [
    String(parts.hour).padStart(2, '0'),
    String(parts.minute).padStart(2, '0')
  ].join(':')
}

export function localInputToInstant(value: string, timeZone: string): string | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})$/.exec(value)
  if (!match) {
    return null
  }
  const [, year, month, day, hour, minute] = match.map(Number)
  const wantedAsUtc = Date.UTC(year, month - 1, day, hour, minute)
  let candidate = wantedAsUtc
  for (let attempt = 0; attempt < 2; attempt += 1) {
    candidate = wantedAsUtc - offsetMilliseconds(new Date(candidate), timeZone)
  }
  return new Date(candidate).toISOString()
}

export function formatLocalDateTime(instant: string, timeZone: string): string {
  return instantToLocalInput(instant, timeZone).replace('T', ' ')
}

export function formatTime(instant: string, timeZone: string): string {
  return instantToLocalInput(instant, timeZone).slice(11, 16)
}

export function formatDate(instant: string, timeZone: string): string {
  return instantToLocalInput(instant, timeZone).slice(0, 10)
}
