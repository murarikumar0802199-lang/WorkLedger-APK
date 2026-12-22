"use client";

import { useMemo, useState, type ReactNode } from "react";
import Link from "next/link";
import {
  AlarmClock,
  BarChart3,
  Building2,
  ChevronLeft,
  ChevronRight,
  Clock3,
  DatabaseBackup,
  NotebookPen,
  Settings,
  Wallet,
  X,
} from "lucide-react";
import { FvpMark, GoogleG } from "@/components/Brand";
import YearGrid, { MonthCard } from "@/components/YearGrid";
import DayModal from "@/components/DayModal";
import AccountPanel from "@/components/AccountPanel";
import {
  MONTHS,
  STATUS,
  WORKPLACE,
  formatHours,
  formatINR,
  formatMinutes,
  formatShortDate,
  todayISO,
  type DayRecord,
  type EntryRecord,
  type FilterKey,
  type UserRecord,
} from "@/lib/core";

const LEGEND: { key: FilterKey; label: string; color: string }[] = [
  { key: "all", label: "ALL", color: "#14213d" },
  { key: "vacation", label: "Vacation", color: STATUS.vacation.color },
  { key: "sick", label: "Sick", color: STATUS.sick.color },
  { key: "emergency", label: "Emergency", color: STATUS.emergency.color },
  { key: "overtime", label: "Overtime", color: "#16A34A" },
  { key: "tardy", label: "Tardy", color: "#B3261E" },
  { key: "holiday", label: "Holiday", color: STATUS.holiday.color },
];

export default function AppShell({
  user,
  days,
  entries,
}: {
  user: UserRecord;
  days: DayRecord[];
  entries: EntryRecord[];
}) {
  const now = new Date();
  const [year, setYear] = useState(now.getFullYear());
  const [filter, setFilter] = useState<FilterKey>("all");
  const [activeDate, setActiveDate] = useState<string | null>(null);
  const [initialTab, setInitialTab] = useState<"attendance" | "note" | "money">("attendance");
  const [panelOpen, setPanelOpen] = useState(false);
  const [focusMonth, setFocusMonth] = useState<number | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const today = todayISO();

  function notify(msg: string) {
    setToast(msg);
    window.setTimeout(() => setToast((t) => (t === msg ? null : t)), 3200);
  }

  const daysByDate = useMemo(() => {
    const map: Record<string, DayRecord> = {};
    for (const d of days) map[d.date] = d;
    return map;
  }, [days]);

  const entriesByDate = useMemo(() => {
    const map: Record<string, EntryRecord[]> = {};
    for (const e of entries) (map[e.date] ??= []).push(e);
    return map;
  }, [entries]);

  const yearStats = useMemo(() => {
    const inYear = (d: string) => d.startsWith(String(year));
    const yd = days.filter((d) => inYear(d.date));
    const ye = entries.filter((e) => inYear(e.date));
    return {
      marked: yd.length,
      overtime: yd.reduce((s, d) => s + d.overtime, 0),
      tardy: yd.reduce((s, d) => s + d.tardy, 0),
      income: ye.filter((e) => e.kind === "income").reduce((s, e) => s + e.amount, 0),
      expense: ye.filter((e) => e.kind === "expense").reduce((s, e) => s + e.amount, 0),
    };
  }, [days, entries, year]);

  const focusData = useMemo(() => {
    if (focusMonth === null) return null;
    const prefix = `${year}-${String(focusMonth + 1).padStart(2, "0")}`;
    const md = days.filter((d) => d.date.startsWith(prefix)).sort((a, b) => (a.date < b.date ? -1 : 1));
    const me = entries.filter((e) => e.date.startsWith(prefix));
    return {
      days: md,
      overtime: md.reduce((s, d) => s + d.overtime, 0),
      tardy: md.reduce((s, d) => s + d.tardy, 0),
      income: me.filter((e) => e.kind === "income").reduce((s, e) => s + e.amount, 0),
      expense: me.filter((e) => e.kind === "expense").reduce((s, e) => s + e.amount, 0),
    };
  }, [days, entries, focusMonth, year]);

  const todayRec = daysByDate[today];
  const todayEntries = entriesByDate[today] ?? [];
  const todayExpense = todayEntries.filter((e) => e.kind === "expense").reduce((s, e) => s + e.amount, 0);
  const todayIncome = todayEntries.filter((e) => e.kind === "income").reduce((s, e) => s + e.amount, 0);

  function openDay(date: string, tab: "attendance" | "note" | "money" = "attendance") {
    setInitialTab(tab);
    setActiveDate(date);
  }

  return (
    <div className="paper-surface min-h-screen pb-24">
      {/* ---------------- top bar ---------------- */}
      <header className="sticky top-0 z-30 border-b border-black/25 bg-ink text-card">
        <div className="mx-auto flex max-w-[1280px] items-center gap-2 px-3 py-2.5 sm:gap-3 sm:px-5">
          <FvpMark size={30} ink="#fffdf2" paper="#14213d" accent="#f0a201" />

          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={() => setYear(now.getFullYear())}
              className="rounded-full border border-white/15 px-2.5 py-1 text-[10px] font-semibold uppercase tracking-[0.14em] text-card/75 transition hover:bg-white/10 hover:text-card"
            >
              Aaj
            </button>
            <button
              type="button"
              aria-label="Pichhla saal"
              onClick={() => setYear((y) => y - 1)}
              className="rounded-full p-1.5 text-card/60 transition hover:bg-white/10 hover:text-card"
            >
              <ChevronLeft size={18} strokeWidth={3} />
            </button>
            <span className="font-display text-[26px] font-black leading-none tracking-[0.02em] sm:text-[30px]">
              {year}
            </span>
            <button
              type="button"
              aria-label="Agla saal"
              onClick={() => setYear((y) => y + 1)}
              className="rounded-full p-1.5 text-card/70 transition hover:bg-white/10 hover:text-card"
            >
              <ChevronRight size={18} />
            </button>
          </div>

          <div className="ml-auto flex items-center gap-1.5 sm:gap-2">
            <button
              type="button"
              onClick={() => setPanelOpen(true)}
              className="flex items-center gap-2 rounded-full border border-white/15 bg-white/[0.07] px-2.5 py-1.5 text-[12px] font-medium text-card/90 transition hover:bg-white/15 sm:px-3.5 sm:text-[12.5px]"
            >
              <GoogleG size={15} />
              <span className="hidden max-w-[130px] truncate sm:inline">{user.email}</span>
              <span className="sr-only sm:hidden">{user.email} — account &amp; backup</span>
            </button>

            <Link
              href="/report"
              title="Full report (manually)"
              className="rounded-[10px] border border-white/15 bg-white/[0.07] p-2 transition hover:bg-white/15"
            >
              <BarChart3 size={18} />
            </Link>
            <button
              type="button"
              onClick={() => setPanelOpen(true)}
              title="Backup & restore"
              className="rounded-[10px] border border-white/15 bg-white/[0.07] p-2 transition hover:bg-white/15"
            >
              <DatabaseBackup size={18} />
            </button>
            <button
              type="button"
              onClick={() => setPanelOpen(true)}
              title="Settings / PRO"
              className="hidden rounded-[10px] border border-white/15 bg-white/[0.07] p-2 transition hover:bg-white/15 sm:block"
            >
              <Settings size={18} />
            </button>
          </div>
        </div>
      </header>

      {/* ---------------- privacy strip ---------------- */}
      <div className="border-b border-line/80 bg-paper-deep/50">
        <div className="mx-auto flex max-w-[1280px] flex-wrap items-center gap-x-3 gap-y-1 px-4 py-2 text-[11.5px] text-muted sm:px-6">
          <span className="small-caps text-print">Private</span>
          <span>
            Report board par nahi dikhta — sirf upar ke report icon par tap karke manually khulta hai.
          </span>
        </div>
      </div>

      <main className="mx-auto max-w-[1280px] px-3 pt-4 sm:px-6">
        {/* year ledger summary */}
        <div className="grid grid-cols-2 gap-2 sm:gap-3 lg:grid-cols-4">
          <Tile label="Record kiye din" value={String(yearStats.marked)} accent="#14213d" />
          <Tile label="Kul overtime" value={formatHours(yearStats.overtime)} accent="#16A34A" />
          <Tile label="Kul kharch" value={formatINR(yearStats.expense)} accent="#B45309" />
          <Tile label="Kul income" value={formatINR(yearStats.income)} accent="#0F766E" />
        </div>

        {/* mobile legend */}
        <div className="scrollbar-thin mt-4 flex gap-2 overflow-x-auto pb-1 lg:hidden">
          {LEGEND.map((l) => {
            const active = filter === l.key;
            return (
              <button
                key={l.key}
                type="button"
                onClick={() => setFilter(active ? "all" : l.key)}
                className="shrink-0 rounded-full border px-3.5 py-1.5 text-[11.5px] font-semibold uppercase tracking-[0.12em] transition"
                style={{
                  background: active ? l.color : "transparent",
                  color: active ? "#fffdf2" : l.color,
                  borderColor: l.color,
                }}
              >
                {l.label}
              </button>
            );
          })}
        </div>

        {/* board + vertical legend rail */}
        <div className="mt-3 flex items-start gap-3">
          <div className="min-w-0 flex-1">
            <YearGrid
              year={year}
              daysByDate={daysByDate}
              entriesByDate={entriesByDate}
              filter={filter}
              today={today}
              onPick={(d) => openDay(d)}
              onMonthClick={(m) => setFocusMonth(m)}
            />
          </div>

          <aside className="sticky top-[84px] hidden shrink-0 flex-col gap-1.5 lg:flex">
            {LEGEND.map((l) => {
              const active = filter === l.key;
              return (
                <button
                  key={l.key}
                  type="button"
                  onClick={() => setFilter(active ? "all" : l.key)}
                  className="rounded-l-[10px] px-2 py-4 text-[11px] font-bold uppercase tracking-[0.22em] transition"
                  style={{
                    writingMode: "vertical-rl",
                    background: active ? l.color : "#EDE4BE",
                    color: active ? "#fffdf2" : l.color,
                    boxShadow: active ? "0 4px 14px rgba(20,33,61,0.22)" : "none",
                  }}
                >
                  {l.label}
                </button>
              );
            })}
          </aside>
        </div>

        {/* legend key */}
        <div className="mt-5 flex flex-wrap items-center gap-x-4 gap-y-2 rounded-[12px] border border-line/80 bg-card/60 px-4 py-3 text-[11.5px] text-muted">
          <span className="small-caps text-ink">Key</span>
          <Key color="#16A34A" label="Corner = overtime ghante" />
          <Key color="#B3261E" label="Red border = late (tardy)" />
          <Key color="#14213d" label="Dot = task note" />
          <Key color="#B45309" label="Dot = paisa (kharch/income)" />
        </div>
      </main>

      {/* ---------------- bottom strip ---------------- */}
      <div className="fixed bottom-0 left-0 right-0 z-30 border-t border-line bg-card/95 backdrop-blur">
        <div className="mx-auto flex max-w-[1280px] gap-2 overflow-x-auto px-3 py-2.5 sm:px-6">
          <QuickChip
            icon={<Clock3 size={15} />}
            label="Overtime"
            value={formatHours(todayRec?.overtime ?? 0)}
            onClick={() => openDay(today, "attendance")}
          />
          <QuickChip
            icon={<AlarmClock size={15} />}
            label="Tardy"
            value={formatMinutes(todayRec?.tardy ?? 0)}
            onClick={() => openDay(today, "attendance")}
          />
          <QuickChip
            icon={<Building2 size={15} />}
            label="PRO Work"
            value={todayRec?.workplace ?? "office"}
            onClick={() => openDay(today, "attendance")}
          />
          <QuickChip
            icon={<NotebookPen size={15} />}
            label="PRO Task Note"
            value={todayRec?.note ? `${todayRec.note.length} chars` : "khali"}
            onClick={() => openDay(today, "note")}
          />
          <QuickChip
            icon={<Wallet size={15} />}
            label="PRO Kharch & Cash"
            value={`${formatINR(todayExpense)} / ${formatINR(todayIncome)}`}
            onClick={() => openDay(today, "money")}
          />
        </div>
      </div>

      {focusMonth !== null && focusData && (
        <div className="fixed inset-0 z-40 overflow-y-auto">
          <div
            className="anim-fade absolute inset-0 bg-ink/55 backdrop-blur-[2px]"
            onClick={() => setFocusMonth(null)}
            aria-hidden="true"
          />
          <div className="anim-sheet relative mx-auto my-4 w-[min(620px,94vw)]">
            <div className="overflow-hidden rounded-[18px] border border-line bg-card shadow-[0_24px_70px_rgba(20,33,61,0.35)]">
              <header className="flex items-center justify-between gap-3 bg-ink px-5 py-3.5 text-card">
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    aria-label="Pichhla mahina"
                    onClick={() => setFocusMonth((m) => ((m ?? 0) + 11) % 12)}
                    className="rounded-full p-1.5 text-card/70 transition hover:bg-white/10 hover:text-card"
                  >
                    <ChevronLeft size={19} />
                  </button>
                  <h2 className="font-display text-[21px] font-black leading-none tracking-tight">
                    {MONTHS[focusMonth]} {year}
                  </h2>
                  <button
                    type="button"
                    aria-label="Agla mahina"
                    onClick={() => setFocusMonth((m) => ((m ?? 0) + 1) % 12)}
                    className="rounded-full p-1.5 text-card/70 transition hover:bg-white/10 hover:text-card"
                  >
                    <ChevronRight size={19} />
                  </button>
                </div>
                <button
                  type="button"
                  onClick={() => setFocusMonth(null)}
                  aria-label="Band karein"
                  className="rounded-full p-1.5 text-card/80 transition hover:bg-white/10 hover:text-card"
                >
                  <X size={20} />
                </button>
              </header>

              <div className="p-4">
                <MonthCard
                  big
                  year={year}
                  month={focusMonth}
                  daysByDate={daysByDate}
                  entriesByDate={entriesByDate}
                  filter={filter}
                  today={today}
                  onPick={(d) => openDay(d)}
                />

                <div className="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-4">
                  <MiniTile label="Record din" value={String(focusData.days.length)} color="#14213d" />
                  <MiniTile label="Overtime" value={formatHours(focusData.overtime)} color="#16A34A" />
                  <MiniTile label="Kharch" value={formatINR(focusData.expense)} color="#B45309" />
                  <MiniTile label="Income" value={formatINR(focusData.income)} color="#0F766E" />
                </div>

                <div className="mt-5">
                  <p className="small-caps text-muted">Is mahine ke din</p>
                  {focusData.days.length === 0 ? (
                    <p className="mt-3 rounded-[12px] border border-dashed border-line px-4 py-8 text-center text-[13px] text-muted">
                      Is mahine abhi koi record nahi hai.
                    </p>
                  ) : (
                    <ul className="scrollbar-thin mt-2 max-h-[320px] divide-y divide-line/70 overflow-y-auto">
                      {focusData.days.map((d) => (
                        <li key={d.date}>
                          <button
                            type="button"
                            onClick={() => openDay(d.date)}
                            className="flex w-full items-start gap-3 py-2.5 text-left transition hover:bg-paper/60"
                          >
                            <span className="tnum w-[62px] shrink-0 text-[12px] text-muted">
                              {formatShortDate(d.date).slice(0, 6)}
                            </span>
                            <span
                              className="shrink-0 rounded-full px-2.5 py-1 text-[10px] font-semibold uppercase tracking-[0.12em]"
                              style={{
                                background: STATUS[d.status].tint,
                                color: STATUS[d.status].color,
                              }}
                            >
                              {STATUS[d.status].short}
                            </span>
                            <span
                              className="shrink-0 rounded-full px-2.5 py-1 text-[10px] font-semibold uppercase tracking-[0.12em]"
                              style={{
                                background: "rgba(79,70,229,0.10)",
                                color: WORKPLACE[d.workplace].color,
                              }}
                            >
                              {WORKPLACE[d.workplace].label}
                            </span>
                            <span className="min-w-0 flex-1 truncate text-[12px] text-muted">
                              {d.note ||
                                (d.overtime > 0 ? `OT ${formatHours(d.overtime)}` : "—")}
                            </span>
                            {d.tardy > 0 && (
                              <span className="tnum shrink-0 text-[11px] font-semibold text-[#B3261E]">
                                {formatMinutes(d.tardy)}
                              </span>
                            )}
                          </button>
                        </li>
                      ))}
                    </ul>
                  )}
                </div>
              </div>
            </div>
          </div>
        </div>
      )}

      {activeDate && (
        <DayModal
          date={activeDate}
          rec={daysByDate[activeDate]}
          entries={entriesByDate[activeDate] ?? []}
          pro={user.pro}
          initialTab={initialTab}
          onClose={() => setActiveDate(null)}
          notify={notify}
        />
      )}

      <AccountPanel
        user={user}
        open={panelOpen}
        onClose={() => setPanelOpen(false)}
        notify={notify}
      />

      {toast && (
        <div className="anim-fade pointer-events-none fixed bottom-24 left-1/2 z-[60] -translate-x-1/2 rounded-full bg-ink px-5 py-3 text-[13px] font-medium text-card shadow-[0_10px_30px_rgba(20,33,61,0.35)]">
          {toast}
        </div>
      )}
    </div>
  );
}

function Tile({ label, value, accent }: { label: string; value: string; accent: string }) {
  return (
    <div className="rounded-[12px] border border-line/90 bg-card/70 px-4 py-3">
      <p className="small-caps text-muted">{label}</p>
      <p
        className="mt-1 font-display text-[26px] font-black leading-none tracking-tight sm:text-[30px]"
        style={{ color: accent }}
      >
        {value}
      </p>
    </div>
  );
}

function MiniTile({ label, value, color }: { label: string; value: string; color: string }) {
  return (
    <div className="rounded-[12px] border border-line/80 bg-paper/40 px-3 py-2.5">
      <p className="text-[10px] uppercase tracking-[0.12em] text-muted">{label}</p>
      <p className="tnum mt-1 text-[16px] font-semibold" style={{ color }}>
        {value}
      </p>
    </div>
  );
}

function Key({ color, label }: { color: string; label: string }) {
  return (
    <span className="flex items-center gap-1.5">
      <span className="h-2.5 w-2.5 rounded-[2px]" style={{ background: color }} />
      {label}
    </span>
  );
}

function QuickChip({
  icon,
  label,
  value,
  onClick,
}: {
  icon: ReactNode;
  label: string;
  value: string;
  onClick: () => void;
}) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="flex shrink-0 items-center gap-2 rounded-[12px] border border-line bg-paper/60 px-3.5 py-2 text-left transition hover:border-ink/35 hover:bg-paper"
    >
      <span className="text-muted">{icon}</span>
      <span>
        <span className="block text-[9.5px] uppercase tracking-[0.14em] text-muted">{label}</span>
        <span className="tnum block text-[12.5px] font-semibold capitalize text-ink">{value}</span>
      </span>
    </button>
  );
}
