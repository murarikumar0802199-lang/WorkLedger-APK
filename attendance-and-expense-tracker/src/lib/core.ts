// Shared domain types, constants and small helpers for the FVP Attendance Planner.

export type StatusKey = "clear" | "vacation" | "sick" | "emergency" | "holiday";
export type WorkKey = "office" | "home" | "cowork" | "field" | "trip";
export type MoneyKind = "income" | "expense";
export type FilterKey = "all" | StatusKey | "overtime" | "tardy";

export type DayRecord = {
  date: string;
  status: StatusKey;
  workplace: WorkKey;
  overtime: number;
  tardy: number;
  note: string;
};

export type EntryRecord = {
  id: string;
  date: string;
  kind: MoneyKind;
  category: string;
  amount: number;
  note: string;
};

export type UserRecord = {
  id: string;
  email: string;
  name: string;
  pro: boolean;
};

export type BackupMeta = {
  id: string;
  label: string;
  dayCount: number;
  entryCount: number;
  createdAt: string;
};

/* ------------------------------------------------------------------ */
/* Status + workplace ink set, taken from the printed register palette  */
/* ------------------------------------------------------------------ */

export const STATUS: Record<
  StatusKey,
  { label: string; short: string; color: string; tint: string }
> = {
  clear: { label: "Clear / Normal", short: "Clear", color: "#6B6A5C", tint: "#EFEBD8" },
  vacation: { label: "Vacation", short: "Vacation", color: "#2456E8", tint: "#D8E1FB" },
  sick: { label: "Sick", short: "Sick", color: "#E11D48", tint: "#FBD8E1" },
  emergency: { label: "Emergency", short: "Emerg.", color: "#C97C00", tint: "#FBE9C4" },
  holiday: { label: "Holiday", short: "Holiday", color: "#E0218A", tint: "#FAD5E9" },
};

export const STATUS_ORDER: StatusKey[] = ["clear", "vacation", "sick", "emergency", "holiday"];

export const WORKPLACE: Record<WorkKey, { label: string; color: string }> = {
  office: { label: "Office", color: "#4F46E5" },
  home: { label: "Home", color: "#06B6D4" },
  cowork: { label: "Co-work", color: "#7C3AED" },
  field: { label: "Field", color: "#F97316" },
  trip: { label: "Trip", color: "#EC4899" },
};

export const WORK_ORDER: WorkKey[] = ["office", "home", "cowork", "field", "trip"];

export const EXPENSE_CATEGORIES = [
  "Khana",
  "Travel",
  "Rent",
  "Recharge",
  "Shopping",
  "Medical",
  "Study",
  "Ghar",
  "Other",
];

export const INCOME_CATEGORIES = [
  "Salary",
  "Cash",
  "Freelance",
  "Bonus",
  "Gift",
  "Refund",
  "Other",
];

export const MONEY_COLOR = { income: "#0F766E", expense: "#B45309" } as const;

export const MONTHS = [
  "Jan",
  "Feb",
  "Mar",
  "Apr",
  "May",
  "Jun",
  "Jul",
  "Aug",
  "Sep",
  "Oct",
  "Nov",
  "Dec",
];

export const MONTHS_LONG = [
  "January",
  "February",
  "March",
  "April",
  "May",
  "June",
  "July",
  "August",
  "September",
  "October",
  "November",
  "December",
];

export const WEEKDAY_HEADER = ["S", "M", "T", "W", "T", "F", "S"];
export const WEEKDAYS = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];

/* ------------------------------------------------------------------ */
/* Date helpers — all built from parts so server and client never drift */
/* ------------------------------------------------------------------ */

export function pad2(n: number): string {
  return n < 10 ? `0${n}` : String(n);
}

export function toISODate(y: number, m: number, d: number): string {
  return `${y}-${pad2(m + 1)}-${pad2(d)}`;
}

export function todayISO(): string {
  const now = new Date();
  return toISODate(now.getFullYear(), now.getMonth(), now.getDate());
}

export function parseDate(iso: string): { y: number; m: number; d: number } {
  const [y, m, d] = iso.split("-").map((p) => parseInt(p, 10));
  return { y, m: m - 1, d };
}

export function dateFromISO(iso: string): Date {
  const { y, m, d } = parseDate(iso);
  return new Date(y, m, d);
}

export function daysInMonth(y: number, m: number): number {
  return new Date(y, m + 1, 0).getDate();
}

export function weekdayIndex(y: number, m: number, d: number): number {
  return new Date(y, m, d).getDay();
}

export function formatLongDate(iso: string): string {
  const { y, m, d } = parseDate(iso);
  return `${WEEKDAYS[weekdayIndex(y, m, d)]}, ${MONTHS[m]} ${d}, ${y}`;
}

export function formatShortDate(iso: string): string {
  const { y, m, d } = parseDate(iso);
  return `${pad2(d)} ${MONTHS[m]} ${y}`;
}

export function addDaysISO(iso: string, delta: number): string {
  const dt = dateFromISO(iso);
  dt.setDate(dt.getDate() + delta);
  return toISODate(dt.getFullYear(), dt.getMonth(), dt.getDate());
}

/* ------------------------------------------------------------------ */
/* Number formatting                                                   */
/* ------------------------------------------------------------------ */

export function formatINR(value: number): string {
  const rounded = Math.round(value);
  return `₹${rounded.toLocaleString("en-IN")}`;
}

export function formatINRShort(value: number): string {
  const abs = Math.abs(value);
  if (abs >= 100000) return `₹${(value / 100000).toFixed(1)}L`;
  if (abs >= 1000) return `₹${(value / 1000).toFixed(1)}k`;
  return `₹${Math.round(value)}`;
}

export function formatHours(value: number): string {
  return `${Math.round(value * 10) / 10}h`;
}

export function formatMinutes(value: number): string {
  if (value < 60) return `${value}m`;
  const h = Math.floor(value / 60);
  const m = value % 60;
  return m === 0 ? `${h}h` : `${h}h ${m}m`;
}

/* ------------------------------------------------------------------ */
/* Day cell look — the printed register square                         */
/* ------------------------------------------------------------------ */

export function dayCellStyle(
  rec: DayRecord | undefined,
  isSunday: boolean,
): import("react").CSSProperties {
  if (!rec) {
    return {
      backgroundColor: isSunday ? "#F3E9D6" : "#FFFBEA",
      color: isSunday ? "#B3261E" : "#4A4A3F",
    };
  }
  const s = STATUS[rec.status] ?? STATUS.clear;
  return { backgroundColor: s.tint, color: "#22251F" };
}

export function alpha(hex: string, opacity: number): string {
  const clean = hex.replace("#", "");
  const r = parseInt(clean.slice(0, 2), 16);
  const g = parseInt(clean.slice(2, 4), 16);
  const b = parseInt(clean.slice(4, 6), 16);
  return `rgba(${r}, ${g}, ${b}, ${opacity})`;
}
