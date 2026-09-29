export function readLocalValue<T>(key: string): T | null {
  const rawValue = localStorage.getItem(key);

  if (rawValue === null) {
    return null;
  }

  try {
    return JSON.parse(rawValue) as T;
  } catch {
    localStorage.removeItem(key);
    return null;
  }
}

export function writeLocalValue<T>(key: string, value: T): void {
  localStorage.setItem(key, JSON.stringify(value));
}

export function nextLocalId(records: ReadonlyArray<{ id: number }>): number {
  return records.reduce((highestId, record) => Math.max(highestId, record.id), 0) + 1;
}
