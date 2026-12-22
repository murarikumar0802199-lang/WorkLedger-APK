"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { ArrowLeft, ChevronRight, Lock, Sparkles } from "lucide-react";
import { BarChart, ChartLegend, DonutChart, MoneyChart } from "@/components/Charts";
import {
  MONTHS,
  MONEY_COLOR,
  STATUS,
  WORKPLACE,
  WORK_ORDER,
  formatHours,
  formatINR,
  formatMinutes,
  formatShortDate,
  parseDate,
  toISODate,
  daysInMonth,
  type DayRecord,
  type EntryRecord,
  type StatusKey,
  type UserRecord,
  type WorkKey,
} from "@/lib/core";
import { togglePro } from "@/app/actions";
import { useRouter } from "next/navigation";

type Tab = "attendance" | "money" | "log";

export default function ReportView({
  user,
  days,
  entries,
}: {
  user: UserRecord;
  days: DayRecord[];
  entries: EntryRecord[];
}) {
  const router = useRouter();
  const now = new Date();
  const y = now.getFullYear();
  const m = now.getMonth();

  const [tab, setTab] = useState<Tab>("attendance");
  const [from, setFrom] = useState(toISODate(y, m, 1));
  const [to, setTo] = useState(toISODate(y, m, daysInMonth(y, m)));
  const [showAllLedger, setShowAllLedger] = useState(false);

  const inRange = (d: string) => d >= from && d <= to;

  const dayData = useMemo(() => days.filter((d) => inRange(d.date)), [days, from, to]);
  const entryData = useMemo(() => entries.filter((e) => inRange(e.date)), [entries, from, to]);

  const stats = useMemo(() => {
    const count = (s: StatusKey) => dayData.filter((d) => d.status === s).length;
    return {
      vacation: count("vacation"),
      sick: count("sick"),
      emergency: count("emergency"),
      holiday: count("holiday"),
      clear: count("clear"),
      overtime: dayData.reduce((s, d) => s + d.overtime, 0),
      tardy: dayData.reduce((s, d) => s + d.tardy, 0),
      notes: dayData.filter((d) => d.note.trim().length > 0).length,
    };
  }, [dayData]);

  const money = useMemo(() => {
    const income = entryData.filter((e) => e.kind === "income").reduce((s, e) => s + e.amount, 0);
    const expense = entryData.filter((e) => e.kind === "expense").reduce((s, e) => s + e.amount, 0);
    const span = Math.max(1, Math.round((Date.parse(to) - Date.parse(from)) / 86400000) + 1);
    return {
      income,
      expense,
      net: income - expense,
      perDay: expense / span,
      span,
    };
  }, [entryData, from, to]);

  const categoryTotals = useMemo(() => {
    const map: Record<string, number> = {};
    for (const e of entryData) {
      if (e.kind !== "expense") continue;
      map[e.category] = (map[e.category] ?? 0) + e.amount;
    }
    return Object.entries(map)
      .map(([label, value]) => ({ label, value }))
      .sort((a, b) => b.value - a.value)
      .slice(0, 7);
  }, [entryData]);

  const monthBuckets = useMemo(() => {
    const start = parseDate(from);
    const end = parseDate(to);
    const buckets: { key: string; label: string; income: number; expense: number }[] = [];
    let yy = start.y;
    let mm = start.m;
    while (buckets.length < 14) {
      buckets.push({
        key: `${yy}-${mm}`,
        label: `${MONTHS[mm]}${start.y !== end.y ? ` '${String(yy).slice(2)}` : ""}`,
        income: 0,
        expense: 0,
      });
      if (yy === end.y && mm === end.m) break;
      mm += 1;
      if (mm > 11) {
        mm = 0;
        yy += 1;
      }
    }
    const byKey: Record<string, (typeof buckets)[number]> = {};
    for (const b of buckets) byKey[b.key] = b;
    for (const e of entryData) {
      const p = parseDate(e.date);
      const b = byKey[`${p.y}-${p.m}`];
      if (!b) continue;
      if (e.kind === "income") b.income += e.amount;
      else b.expense += e.amount;
    }
    return buckets;
  }, [entryData, from, to]);

  const workplaceSlices = useMemo(() => {
    return WORK_ORDER.map((key) => ({
      label: WORKPLACE[key].label,
      color: WORKPLACE[key].color,
      value: dayData.filter((d) => d.workplace === key).length,
    })).filter((s) => s.value > 0);
  }, [dayData]);

  const ledgerRows = useMemo(() => {
    return [...entryData].sort((a, b) => (a.date < b.date ? 1 : a.date > b.date ? -1 : 0));
  }, [entryData]);

  const noteDays = useMemo(
    () => dayData.filter((d) => d.note.trim().length > 0).sort((a, b) => (a.date < b.date ? 1 : -1)),
    [dayData],
  );

  function setRange(kind: "month" | "year" | "30") {
    const t = new Date();
    if (kind === "month") {
      setFrom(toISODate(t.getFullYear(), t.getMonth(), 1));
      setTo(toISODate(t.getFullYear(), t.getMonth(), daysInMonth(t.getFullYear(), t.getMonth())));
    } else if (kind === "year") {
      setFrom(toISODate(t.getFullYear(), 0, 1));
      setTo(toISODate(t.getFullYear(), 11, 31));
    } else {
      const s = new Date(t.getTime() - 29 * 86400000);
      setFrom(toISODate(s.getFullYear(), s.getMonth(), s.getDate()));
      setTo(toISODate(t.getFullYear(), t.getMonth(), t.getDate()));
    }
    setShowAllLedger(false);
  }

  return (
    <div className="paper-surface min-h-screen">
      {/* hero */}
      <header className="relative overflow-hidden border-b border-black/25 bg-ink">
        <div
          className="absolute inset-0 bg-cover bg-center opacity-[0.38]"
          style={{ backgroundImage: "url(/images/report-ledger.jpg)" }}
          aria-hidden="true"
        />
        <div className="absolute inset-0 bg-gradient-to-r from-ink via-ink/85 to-ink/35" aria-hidden="true" />
        <div className="relative mx-auto max-w-[1080px] px-5 pb-9 pt-5 sm:px-8">
          <div className="flex items-center justify-between gap-3">
            <Link
              href="/"
              className="flex items-center gap-2 rounded-full border border-white/20 bg-white/10 px-3.5 py-2 text-[12.5px] font-medium text-card transition hover:bg-white/20"
            >
              <ArrowLeft size={16} /> Board par wapas
            </Link>
            <span className="small-caps rounded-full border border-white/20 px-3.5 py-2 text-card/80">
              {user.email}
            </span>
          </div>

          <h1 className="mt-7 max-w-[15ch] font-display text-[38px] font-black leading-[0.95] tracking-tight text-card sm:text-[58px]">
            Full Attendance, Dinchara &amp; Money Report
          </h1>
          <p className="mt-4 max-w-[52ch] text-[14.5px] leading-relaxed text-card/75 sm:text-[16px]">
            Private view — sirf tab dikhta hai jab aap khud report kholte hain. Board par koi paisa ya
            detail nahi jhaankti.
          </p>
        </div>
      </header>

      <main className="mx-auto max-w-[1080px] px-4 pb-24 pt-6 sm:px-8">
        {/* tabs */}
        <div className="flex rounded-[16px] border border-line bg-card/70 p-1.5">
          {(
            [
              ["attendance", "Attendance"],
              ["money", "Money (₹)"],
              ["log", "Task & Log"],
            ] as const
          ).map(([key, label]) => (
            <button
              key={key}
              type="button"
              onClick={() => setTab(key)}
              className={`flex-1 rounded-[12px] px-3 py-3 text-[14.5px] font-semibold transition ${
                tab === key ? "bg-card text-ink shadow-[0_2px_10px_rgba(20,33,61,0.12)]" : "text-muted"
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        {/* range picker */}
        <section className="mt-5 rounded-[16px] border border-line bg-card/70 p-5">
          <div className="flex flex-wrap items-end gap-4">
            <label className="block">
              <span className="small-caps text-muted">From</span>
              <input
                type="date"
                value={from}
                onChange={(e) => {
                  setFrom(e.target.value);
                  setShowAllLedger(false);
                }}
                className="tnum mt-2 block w-[190px] rounded-[12px] border border-line bg-card px-4 py-3 text-[15px] outline-none transition focus:border-ink"
              />
            </label>
            <label className="block">
              <span className="small-caps text-muted">To</span>
              <input
                type="date"
                value={to}
                onChange={(e) => {
                  setTo(e.target.value);
                  setShowAllLedger(false);
                }}
                className="tnum mt-2 block w-[190px] rounded-[12px] border border-line bg-card px-4 py-3 text-[15px] outline-none transition focus:border-ink"
              />
            </label>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => setRange("month")}
                className="rounded-[12px] border border-line bg-card px-4 py-3 text-[13.5px] font-semibold text-ink transition hover:border-ink/40"
              >
                Current Month
              </button>
              <button
                type="button"
                onClick={() => setRange("year")}
                className="rounded-[12px] border border-line bg-card px-4 py-3 text-[13.5px] font-semibold text-ink transition hover:border-ink/40"
              >
                Full Year
              </button>
              <button
                type="button"
                onClick={() => setRange("30")}
                className="rounded-[12px] border border-line bg-card px-4 py-3 text-[13.5px] font-semibold text-ink transition hover:border-ink/40"
              >
                Last 30 Days
              </button>
            </div>
          </div>
        </section>

        {tab === "attendance" && (
          <div className="mt-5 space-y-5">
            <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
              <Stat label="Vacation" value={stats.vacation.toFixed(1)} color={STATUS.vacation.color} />
              <Stat
                label="Sick / Emerg."
                value={String(stats.sick + stats.emergency)}
                color={STATUS.sick.color}
              />
              <Stat label="Overtime" value={formatHours(stats.overtime)} color="#16A34A" />
              <Stat label="Tardy" value={formatMinutes(stats.tardy)} color="#14213d" />
            </div>

            <div className="grid gap-5 lg:grid-cols-2">
              <section className="rounded-[18px] border border-line bg-card/80 p-5">
                <h2 className="font-display text-[21px] font-bold text-ink">Leaves &amp; Attendance</h2>
                <p className="mt-1 text-[12.5px] text-muted">
                  {formatShortDate(from)} — {formatShortDate(to)}
                </p>
                <div className="mt-3">
                  <BarChart
                    unit=""
                    bars={[
                      { label: "Vacation", value: stats.vacation, color: "#2456E8" },
                      { label: "Sick", value: stats.sick, color: "#E11D48" },
                      { label: "Emergency", value: stats.emergency, color: "#F0A201" },
                      { label: "Holiday", value: stats.holiday, color: "#E0218A" },
                    ]}
                  />
                </div>
              </section>

              <section className="rounded-[18px] border border-line bg-card/80 p-5">
                <h2 className="font-display text-[21px] font-bold text-ink">Workplace (PRO)</h2>
                <p className="mt-1 text-[12.5px] text-muted">
                  Office / Home / Co-work / Field / Trip ka poora vibhajan.
                </p>
                {user.pro ? (
                  <div className="mt-4">
                    <DonutChart slices={workplaceSlices} />
                    <ChartLegend slices={workplaceSlices} />
                  </div>
                ) : (
                  <div className="mt-6 flex flex-col items-center rounded-[14px] border border-dashed border-line px-5 py-10 text-center">
                    <Lock size={26} className="text-muted" />
                    <p className="mt-3 max-w-[30ch] text-[13.5px] text-muted">
                      Workplace split PRO feature hai. PRO on karte hi ye chart turant dikhne lagega.
                    </p>
                    <button
                      type="button"
                      onClick={async () => {
                        await togglePro(true);
                        router.refresh();
                      }}
                      className="mt-4 flex items-center gap-2 rounded-full bg-ink px-5 py-2.5 text-[13px] font-semibold text-card transition hover:bg-ink-soft"
                    >
                      <Sparkles size={15} /> PRO on karein
                    </button>
                  </div>
                )}
              </section>
            </div>

            <section className="rounded-[18px] border border-line bg-card/80 p-5">
              <h2 className="font-display text-[21px] font-bold text-ink">Register summary</h2>
              <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
                <MiniStat label="Clear / normal din" value={String(stats.clear)} />
                <MiniStat label="Chhutti (holiday)" value={String(stats.holiday)} />
                <MiniStat label="Note likhe din" value={String(stats.notes)} />
                <MiniStat label="Kul record din" value={String(dayData.length)} />
              </div>
            </section>
          </div>
        )}

        {tab === "money" && (
          <div className="mt-5 space-y-5">
            <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
              <Stat label="Kul income" value={formatINR(money.income)} color={MONEY_COLOR.income} />
              <Stat label="Kul kharch" value={formatINR(money.expense)} color={MONEY_COLOR.expense} />
              <Stat
                label="Bachat / net"
                value={formatINR(money.net)}
                color={money.net >= 0 ? MONEY_COLOR.income : "#B3261E"}
              />
              <Stat label="Rozana kharch" value={formatINR(money.perDay)} color="#14213d" />
            </div>

            <section className="rounded-[18px] border border-line bg-card/80 p-5">
              <h2 className="font-display text-[21px] font-bold text-ink">Paisa graph</h2>
              <p className="mt-1 text-[12.5px] text-muted">
                Har mahine ki income, kharch aur net bachat — dashed line.
              </p>
              <div className="mt-3">
                <MoneyChart months={monthBuckets} />
              </div>
            </section>

            <div className="grid gap-5 lg:grid-cols-2">
              <section className="rounded-[18px] border border-line bg-card/80 p-5">
                <h2 className="font-display text-[21px] font-bold text-ink">Kharch ka vibhajan</h2>
                {categoryTotals.length === 0 ? (
                  <p className="mt-4 rounded-[12px] border border-dashed border-line px-4 py-8 text-center text-[13px] text-muted">
                    Is range me koi kharch nahi mila.
                  </p>
                ) : (
                  <ul className="mt-4 space-y-3">
                    {categoryTotals.map((c) => {
                      const max = categoryTotals[0].value || 1;
                      return (
                        <li key={c.label}>
                          <div className="flex items-baseline justify-between text-[13px]">
                            <span className="font-medium text-ink">{c.label}</span>
                            <span className="tnum text-muted">{formatINR(c.value)}</span>
                          </div>
                          <div className="mt-1.5 h-2.5 w-full rounded-full bg-paper-deep/70">
                            <div
                              className="h-2.5 rounded-full transition-all duration-500"
                              style={{
                                width: `${Math.max(4, (c.value / max) * 100)}%`,
                                background: MONEY_COLOR.expense,
                              }}
                            />
                          </div>
                        </li>
                      );
                    })}
                  </ul>
                )}
              </section>

              <section className="rounded-[18px] border border-line bg-card/80 p-5">
                <h2 className="font-display text-[21px] font-bold text-ink">Daily kharch / income</h2>
                <div className="scrollbar-thin mt-4 max-h-[420px] overflow-y-auto">
                  <table className="w-full border-collapse text-left">
                    <thead className="sticky top-0 bg-card">
                      <tr className="small-caps text-muted">
                        <th className="py-2 pr-2 font-semibold">Date</th>
                        <th className="py-2 pr-2 font-semibold">Vivran</th>
                        <th className="py-2 pr-2 text-right font-semibold">Kharch</th>
                        <th className="py-2 text-right font-semibold">Income</th>
                      </tr>
                    </thead>
                    <tbody>
                      {ledgerRows.length === 0 && (
                        <tr>
                          <td colSpan={4} className="py-8 text-center text-[13px] text-muted">
                            Is range me koi entry nahi hai.
                          </td>
                        </tr>
                      )}
                      {(showAllLedger ? ledgerRows : ledgerRows.slice(0, 40)).map((e, i) => (
                        <tr key={e.id + i} className="border-t border-line/70 align-top">
                          <td className="tnum whitespace-nowrap py-2 pr-2 text-[12px] text-muted">
                            {formatShortDate(e.date)}
                          </td>
                          <td className="py-2 pr-2 text-[12.5px] text-ink">
                            <span className="font-medium">{e.category}</span>
                            {e.note ? <span className="text-muted"> — {e.note}</span> : null}
                          </td>
                          <td className="tnum whitespace-nowrap py-2 pr-2 text-right text-[12.5px] font-semibold" style={{ color: MONEY_COLOR.expense }}>
                            {e.kind === "expense" ? formatINR(e.amount) : "—"}
                          </td>
                          <td className="tnum whitespace-nowrap py-2 text-right text-[12.5px] font-semibold" style={{ color: MONEY_COLOR.income }}>
                            {e.kind === "income" ? formatINR(e.amount) : "—"}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                {ledgerRows.length > 40 && (
                  <button
                    type="button"
                    onClick={() => setShowAllLedger((v) => !v)}
                    className="mt-3 flex items-center gap-1 text-[13px] font-semibold text-ink"
                  >
                    {showAllLedger ? "Kam dikhayein" : `Saari ${ledgerRows.length} entries dikhayein`}
                    <ChevronRight size={15} />
                  </button>
                )}
              </section>
            </div>
          </div>
        )}

        {tab === "log" && (
          <div className="mt-5 space-y-5">
            <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
              <Stat label="Note wale din" value={String(noteDays.length)} color="#14213d" />
              <Stat label="Kul shabd" value={String(
                noteDays.reduce((s, d) => s + d.note.trim().split(/\s+/).filter(Boolean).length, 0),
              )} color="#4F46E5" />
              <Stat label="Overtime" value={formatHours(stats.overtime)} color="#16A34A" />
              <Stat label="Tardy" value={formatMinutes(stats.tardy)} color="#B3261E" />
            </div>

            <section className="rounded-[18px] border border-line bg-card/80 p-5">
              <h2 className="font-display text-[21px] font-bold text-ink">Din ka poora vivran</h2>
              {noteDays.length === 0 ? (
                <p className="mt-4 rounded-[12px] border border-dashed border-line px-4 py-10 text-center text-[13px] text-muted">
                  Is range me kisi din ka note nahi likha gaya.
                </p>
              ) : (
                <ul className="mt-4 space-y-3">
                  {noteDays.map((d) => (
                    <li
                      key={d.date}
                      className="rounded-[14px] border border-line/80 bg-paper/40 px-4 py-3.5"
                    >
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="tnum text-[12px] text-muted">{formatShortDate(d.date)}</span>
                        <span
                          className="rounded-full px-2.5 py-1 text-[10.5px] font-semibold uppercase tracking-[0.12em]"
                          style={{
                            background: STATUS[d.status].tint,
                            color: STATUS[d.status].color,
                          }}
                        >
                          {STATUS[d.status].short}
                        </span>
                        <span
                          className="rounded-full px-2.5 py-1 text-[10.5px] font-semibold uppercase tracking-[0.12em]"
                          style={{
                            background: "rgba(79,70,229,0.10)",
                            color: WORKPLACE[d.workplace as WorkKey].color,
                          }}
                        >
                          {WORKPLACE[d.workplace as WorkKey].label}
                        </span>
                        {d.overtime > 0 && (
                          <span className="tnum text-[11px] font-semibold text-[#16A34A]">
                            OT {formatHours(d.overtime)}
                          </span>
                        )}
                        {d.tardy > 0 && (
                          <span className="tnum text-[11px] font-semibold text-[#B3261E]">
                            Late {formatMinutes(d.tardy)}
                          </span>
                        )}
                      </div>
                      <p className="mt-2 whitespace-pre-line text-[13.5px] leading-relaxed text-ink">
                        {d.note}
                      </p>
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </div>
        )}
      </main>
    </div>
  );
}

function Stat({ label, value, color }: { label: string; value: string; color: string }) {
  return (
    <div className="rounded-[16px] border border-line bg-card/80 px-5 py-4">
      <p className="text-[13px] font-medium text-muted">{label}</p>
      <p
        className="mt-1.5 font-display text-[34px] font-black leading-none tracking-tight sm:text-[40px]"
        style={{ color }}
      >
        {value}
      </p>
    </div>
  );
}

function MiniStat({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-[12px] border border-line/80 bg-paper/40 px-4 py-3">
      <p className="text-[11.5px] uppercase tracking-[0.12em] text-muted">{label}</p>
      <p className="tnum mt-1 text-[22px] font-semibold text-ink">{value}</p>
    </div>
  );
}
