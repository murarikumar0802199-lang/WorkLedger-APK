import { cookies } from "next/headers";
import { eq } from "drizzle-orm";
import { db } from "@/db";
import { days, entries, users } from "@/db/schema";
import type { DayRecord, EntryRecord, UserRecord } from "@/lib/core";

export const SESSION_COOKIE = "fvp_user";

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/** Reads the signed-in Gmail account from the session cookie. */
export async function getCurrentUser(): Promise<UserRecord | null> {
  const store = await cookies();
  const raw = store.get(SESSION_COOKIE)?.value;
  if (!raw || !UUID_RE.test(raw)) return null;

  try {
    const rows = await db.select().from(users).where(eq(users.id, raw)).limit(1);
    const row = rows[0];
    if (!row) return null;
    return { id: row.id, email: row.email, name: row.name, pro: row.pro };
  } catch {
    return null;
  }
}

/** Everything the board + report needs, in one round trip. */
export async function loadUserData(userId: string): Promise<{
  days: DayRecord[];
  entries: EntryRecord[];
}> {
  const dayRows = await db.select().from(days).where(eq(days.userId, userId));
  const entryRows = await db.select().from(entries).where(eq(entries.userId, userId));

  const dayData: DayRecord[] = dayRows
    .map((r) => ({
      date: r.day,
      status: r.status as DayRecord["status"],
      workplace: r.workplace as DayRecord["workplace"],
      overtime: Number(r.overtime ?? 0),
      tardy: r.tardy ?? 0,
      note: r.note ?? "",
    }))
    .sort((a, b) => (a.date < b.date ? -1 : 1));

  const entryData: EntryRecord[] = entryRows
    .map((r) => ({
      id: r.id,
      date: r.day,
      kind: r.kind as EntryRecord["kind"],
      category: r.category,
      amount: Number(r.amount ?? 0),
      note: r.note ?? "",
    }))
    .sort((a, b) => (a.date === b.date ? (a.id < b.id ? 1 : -1) : a.date < b.date ? 1 : -1));

  return { days: dayData, entries: entryData };
}
