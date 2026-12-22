import type { DayRecord, EntryRecord, StatusKey, WorkKey } from "@/lib/core";
import { toISODate, daysInMonth, weekdayIndex, EXPENSE_CATEGORIES, INCOME_CATEGORIES } from "@/lib/core";

/** Deterministic pseudo-random so a fresh account always gets the same demo year. */
function mulberry32(seed: number) {
  let a = seed >>> 0;
  return function () {
    a = (a + 0x6d2b79f5) | 0;
    let t = Math.imul(a ^ (a >>> 15), 1 | a);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

const NOTES = [
  "Subah 10 baje team stand-up — weekly target review kiya.",
  "Client ke saath call hui, quotation bhejna hai kal tak.",
  "Site visit karke evening me report submit kiya.",
  "Naye joining ki training di aur documents verify kiye.",
  "Invoice aur bills ka pura hisaab milaya.",
  "Ghar se kaam kiya — design files finalize kiye.",
  "Half day office, baaki time pending kaam niptaya.",
  "Boss ke saath meeting — next month ka planning banaya.",
  "Stock audit kiya, mismatch wale bills check kiye.",
  "Chhutti ke baad pending emails ke jawab diye.",
  "Travel ke din phone pe hi saara kaam handle kiya.",
  "Workshop attend ki, notes banakar team ko bheje.",
  "Payment follow-up kiya — do client ka balance aaya.",
  "Reporting sheet update karke manager ko bheji.",
];

const EXPENSE_NOTES: Record<string, string[]> = {
  Khana: ["Office lunch", "Chai + nashta", "Family dinner", "Tiffin order"],
  Travel: ["Auto / cab", "Petrol", "Bus ticket", "Train ticket"],
  Rent: ["Monthly rent", "Maintenance charge"],
  Recharge: ["Mobile recharge", "WiFi bill", "DTH"],
  Shopping: ["Kapde", "Ghar ka saman", "Stationery"],
  Medical: ["Dawai", "Doctor fee", "Lab test"],
  Study: ["Online course", "Books", "Form fee"],
  Ghar: ["Bijli bill", "Kitchen saman", "Milk / sabzi"],
  Other: ["Misc. kharch", "Gift", "Puja chanda"],
};

const INCOME_NOTES: Record<string, string[]> = {
  Salary: ["Monthly salary credit", "Salary advance"],
  Cash: ["Cash mila", "Ghar se cash", "Cashback"],
  Freelance: ["Freelance project payment", "Side kaam ka paisa"],
  Bonus: ["Performance bonus", "Festival bonus"],
  Gift: ["Gift mila", "Relative se gift"],
  Refund: ["Refund aaya", "Security deposit wapas"],
  Other: ["Udhaar wapas mila", "Interest credit"],
};

export type DemoData = {
  days: Array<Omit<DayRecord, "date"> & { date: string }>;
  entries: Array<Omit<EntryRecord, "id"> & { date: string }>;
};

export function buildDemoYear(year: number): DemoData {
  const rnd = mulberry32(year * 7919 + 13);
  const outDays: DemoData["days"] = [];
  const outEntries: DemoData["entries"] = [];

  for (let m = 0; m < 12; m++) {
    const total = daysInMonth(year, m);
    for (let d = 1; d <= total; d++) {
      const date = toISODate(year, m, d);
      const wd = weekdayIndex(year, m, d);
      const roll = rnd();

      let status: StatusKey = "clear";
      if (wd === 0) status = "holiday";
      else if (wd === 6) status = roll > 0.55 ? "holiday" : "clear";
      else if (roll < 0.035) status = "vacation";
      else if (roll < 0.062) status = "sick";
      else if (roll < 0.082) status = "emergency";

      const workRoll = rnd();
      let workplace: WorkKey = "office";
      if (workRoll > 0.94) workplace = "trip";
      else if (workRoll > 0.84) workplace = "field";
      else if (workRoll > 0.78) workplace = "cowork";
      else if (workRoll > 0.56) workplace = "home";

      const isWorkday = status === "clear";
      const otRoll = rnd();
      const overtime = isWorkday && otRoll > 0.62 ? Math.round(rnd() * 6 * 2) / 2 : 0;
      const tardy = isWorkday && rnd() > 0.86 ? [5, 10, 15, 20, 35, 60][Math.floor(rnd() * 6)] : 0;
      const hasNote = rnd() > 0.55;
      const note = hasNote ? NOTES[Math.floor(rnd() * NOTES.length)] : "";

      outDays.push({ date, status, workplace, overtime, tardy, note });

      // --- money trail -------------------------------------------------
      const spendRoll = rnd();
      if (spendRoll > 0.22) {
        const count = 1 + Math.floor(rnd() * 2.4);
        for (let i = 0; i < count; i++) {
          const category = EXPENSE_CATEGORIES[Math.floor(rnd() * EXPENSE_CATEGORIES.length)];
          const base =
            category === "Rent" ? 6000 + Math.floor(rnd() * 4000) : 60 + Math.floor(rnd() * 780);
          const pool = EXPENSE_NOTES[category] ?? ["Misc."];
          outEntries.push({
            date,
            kind: "expense",
            category,
            amount: base,
            note: pool[Math.floor(rnd() * pool.length)],
          });
        }
      }

      const incomeRoll = rnd();
      const isSalaryDay = d === 1 || d === 2;
      if (isSalaryDay && m % 1 === 0 && incomeRoll > -1 && d <= 2 && rnd() > 0.35) {
        outEntries.push({
          date,
          kind: "income",
          category: "Salary",
          amount: 32000 + Math.floor(rnd() * 9000),
          note: INCOME_NOTES.Salary[0],
        });
      } else if (incomeRoll > 0.93) {
        const category = INCOME_CATEGORIES[Math.floor(rnd() * (INCOME_CATEGORIES.length - 1))];
        const pool = INCOME_NOTES[category] ?? ["Credit"];
        outEntries.push({
          date,
          kind: "income",
          category,
          amount: 400 + Math.floor(rnd() * 4200),
          note: pool[Math.floor(rnd() * pool.length)],
        });
      }
    }
  }

  return { days: outDays, entries: outEntries };
}
