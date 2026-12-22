"use server";

import { revalidatePath } from "next/cache";
import { cookies } from "next/headers";
import { and, desc, eq } from "drizzle-orm";
import { db } from "@/db";
import { backups, days, entries, users, type BackupPayload } from "@/db/schema";
import { getCurrentUser, loadUserData, SESSION_COOKIE } from "@/lib/auth";
import { buildDemoYear } from "@/lib/seed";
import { todayISO, type DayRecord, type MoneyKind } from "@/lib/core";

type ActionResult = { ok: boolean; error?: string; [key: string]: unknown };

function fail(error: string): ActionResult {
  return { ok: false, error };
}

async function requireUserId(): Promise<string | null> {
  const user = await getCurrentUser();
  return user?.id ?? null;
}

function revalidateAll() {
  revalidatePath("/");
  revalidatePath("/report");
  revalidatePath("/login");
}

/* ------------------------------------------------------------------ */
/* Gmail account (session)                                             */
/* ------------------------------------------------------------------ */

export async function signIn(input: { email: string; name?: string }): Promise<ActionResult> {
  const email = (input.email ?? "").trim().toLowerCase();
  const name = (input.name ?? "").trim();
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
    return fail("Sahi Gmail address daalein.");
  }

  let userRows = await db.select().from(users).where(eq(users.email, email)).limit(1);
  let isNew = false;

  if (userRows.length === 0) {
    const inserted = await db
      .insert(users)
      .values({ email, name: name || email.split("@")[0] })
      .returning();
    userRows = inserted;
    isNew = true;
  } else if (name && userRows[0].name !== name) {
    userRows = await db
      .update(users)
      .set({ name })
      .where(eq(users.id, userRows[0].id))
      .returning();
  }

  const user = userRows[0];

  // Naye account ke liye ek demo saal taaki board khali na dikhe.
  // Agar kabhi fail bhi ho jaye to login kabhi block nahi hoga.
  if (isNew) {
    try {
      const demo = buildDemoYear(new Date().getFullYear());
      if (demo.days.length) {
        await db.insert(days).values(
          demo.days.map((d) => ({
            userId: user.id,
            day: d.date,
            status: d.status,
            workplace: d.workplace,
            overtime: String(d.overtime),
            tardy: d.tardy,
            note: d.note,
          })),
        );
      }
      if (demo.entries.length) {
        await db.insert(entries).values(
          demo.entries.map((e) => ({
            userId: user.id,
            day: e.date,
            kind: e.kind,
            category: e.category,
            amount: String(e.amount),
            note: e.note,
          })),
        );
      }
    } catch (err) {
      console.error("demo seed failed", err);
    }
  }

  const store = await cookies();
  store.set(SESSION_COOKIE, user.id, {
    httpOnly: true,
    sameSite: "lax",
    path: "/",
    maxAge: 60 * 60 * 24 * 365,
  });

  revalidateAll();
  return { ok: true, email: user.email, isNew };
}

export async function signOut(): Promise<ActionResult> {
  const store = await cookies();
  store.delete(SESSION_COOKIE);
  revalidateAll();
  return { ok: true };
}

/* ------------------------------------------------------------------ */
/* Day record: attendance + task note                                  */
/* ------------------------------------------------------------------ */

export async function saveDay(input: {
  date: string;
  status: DayRecord["status"];
  workplace: DayRecord["workplace"];
  overtime: number;
  tardy: number;
  note: string;
}): Promise<ActionResult> {
  const userId = await requireUserId();
  if (!userId) return fail("Pehle Gmail se login karein.");
  if (!/^\d{4}-\d{2}-\d{2}$/.test(input.date)) return fail("Date galat hai.");

  const overtime = Math.max(0, Math.min(24, Number(input.overtime) || 0));
  const tardy = Math.max(0, Math.min(1440, Math.round(Number(input.tardy) || 0)));

  await db
    .insert(days)
    .values({
      userId,
      day: input.date,
      status: input.status,
      workplace: input.workplace,
      overtime: overtime.toFixed(2),
      tardy,
      note: (input.note ?? "").slice(0, 8000),
    })
    .onConflictDoUpdate({
      target: [days.userId, days.day],
      set: {
        status: input.status,
        workplace: input.workplace,
        overtime: overtime.toFixed(2),
        tardy,
        note: (input.note ?? "").slice(0, 8000),
        updatedAt: new Date(),
      },
    });

  revalidateAll();
  return { ok: true };
}

export async function clearDay(date: string): Promise<ActionResult> {
  const userId = await requireUserId();
  if (!userId) return fail("Pehle Gmail se login karein.");
  await db.delete(days).where(and(eq(days.userId, userId), eq(days.day, date)));
  revalidateAll();
  return { ok: true };
}

/* ------------------------------------------------------------------ */
/* Money: daily kharch / income                                        */
/* ------------------------------------------------------------------ */

export async function addEntry(input: {
  date: string;
  kind: MoneyKind;
  category: string;
  amount: number;
  note: string;
}): Promise<ActionResult> {
  const userId = await requireUserId();
  if (!userId) return fail("Pehle Gmail se login karein.");
  if (!/^\d{4}-\d{2}-\d{2}$/.test(input.date)) return fail("Date galat hai.");
  const amount = Math.max(0, Number(input.amount) || 0);
  if (amount <= 0) return fail("Amount 0 se zyada hona chahiye.");

  const inserted = await db
    .insert(entries)
    .values({
      userId,
      day: input.date,
      kind: input.kind === "income" ? "income" : "expense",
      category: (input.category || "Other").slice(0, 32),
      amount: amount.toFixed(2),
      note: (input.note ?? "").slice(0, 500),
    })
    .returning({ id: entries.id });

  revalidateAll();
  return { ok: true, id: inserted[0]?.id };
}

export async function deleteEntry(id: string): Promise<ActionResult> {
  const userId = await requireUserId();
  if (!userId) return fail("Pehle Gmail se login karein.");
  await db.delete(entries).where(eq(entries.id, id));
  revalidateAll();
  return { ok: true };
}

export async function togglePro(pro: boolean): Promise<ActionResult> {
  const userId = await requireUserId();
  if (!userId) return fail("Pehle Gmail se login karein.");
  await db.update(users).set({ pro: !!pro }).where(eq(users.id, userId));
  revalidateAll();
  return { ok: true };
}

/* ------------------------------------------------------------------ */
/* Backup / restore against the Gmail account                          */
/* ------------------------------------------------------------------ */

export async function createBackup(): Promise<ActionResult> {
  const user = await getCurrentUser();
  if (!user) return fail("Pehle Gmail se login karein.");

  const { days: dayData, entries: entryData } = await loadUserData(user.id);
  const payload: BackupPayload = {
    version: 1,
    app: "FVP Attendance Planner",
    exportedAt: new Date().toISOString(),
    email: user.email,
    days: dayData.map(({ date, status, workplace, overtime, tardy, note }) => ({
      date,
      status,
      workplace,
      overtime,
      tardy,
      note,
    })),
    entries: entryData.map(({ date, kind, category, amount, note }) => ({
      date,
      kind,
      category,
      amount,
      note,
    })),
  };

  const label = `Backup ${todayISO()}`;
  const inserted = await db
    .insert(backups)
    .values({
      userId: user.id,
      label,
      dayCount: payload.days.length,
      entryCount: payload.entries.length,
      payload,
    })
    .returning({ id: backups.id });

  revalidateAll();
  return {
    ok: true,
    id: inserted[0]?.id,
    label,
    dayCount: payload.days.length,
    entryCount: payload.entries.length,
  };
}

export async function listBackups(): Promise<ActionResult> {
  const user = await getCurrentUser();
  if (!user) return fail("Pehle Gmail se login karein.");
  const rows = await db
    .select()
    .from(backups)
    .where(eq(backups.userId, user.id))
    .orderBy(desc(backups.createdAt))
    .limit(20);
  return {
    ok: true,
    items: rows.map((r) => ({
      id: r.id,
      label: r.label,
      dayCount: r.dayCount,
      entryCount: r.entryCount,
      createdAt: r.createdAt.toISOString(),
    })),
  };
}

export async function getBackup(id: string): Promise<ActionResult> {
  const user = await getCurrentUser();
  if (!user) return fail("Pehle Gmail se login karein.");
  const rows = await db.select().from(backups).where(eq(backups.id, id)).limit(1);
  const row = rows[0];
  if (!row || row.userId !== user.id) return fail("Backup nahi mila.");
  return { ok: true, payload: row.payload, createdAt: row.createdAt.toISOString() };
}

export async function deleteBackup(id: string): Promise<ActionResult> {
  const user = await getCurrentUser();
  if (!user) return fail("Pehle Gmail se login karein.");
  await db.delete(backups).where(eq(backups.id, id));
  revalidateAll();
  return { ok: true };
}

/** Poora data us Gmail account par restore — kisi bhi phone par login karke. */
export async function restoreBackup(payload: BackupPayload): Promise<ActionResult> {
  const user = await getCurrentUser();
  if (!user) return fail("Pehle Gmail se login karein.");
  if (!payload || !Array.isArray(payload.days) || !Array.isArray(payload.entries)) {
    return fail("Backup file sahi nahi hai.");
  }

  await db.delete(entries).where(eq(entries.userId, user.id));
  await db.delete(days).where(eq(days.userId, user.id));

  const dayRows = payload.days
    .filter((d) => /^\d{4}-\d{2}-\d{2}$/.test(d.date))
    .map((d) => ({
      userId: user.id,
      day: d.date,
      status: d.status || "clear",
      workplace: d.workplace || "office",
      overtime: String(Math.max(0, Number(d.overtime) || 0)),
      tardy: Math.max(0, Math.round(Number(d.tardy) || 0)),
      note: (d.note ?? "").slice(0, 8000),
    }));

  const entryRows = payload.entries
    .filter((e) => /^\d{4}-\d{2}-\d{2}$/.test(e.date))
    .map((e) => ({
      userId: user.id,
      day: e.date,
      kind: e.kind === "income" ? "income" : "expense",
      category: (e.category || "Other").slice(0, 32),
      amount: String(Math.max(0, Number(e.amount) || 0)),
      note: (e.note ?? "").slice(0, 500),
    }));

  if (dayRows.length) await db.insert(days).values(dayRows);
  if (entryRows.length) await db.insert(entries).values(entryRows);

  revalidateAll();
  return { ok: true, restoredDays: dayRows.length, restoredEntries: entryRows.length };
}
