"use client";

import {
  MONTHS,
  MONEY_COLOR,
  STATUS,
  WEEKDAY_HEADER,
  dayCellStyle,
  daysInMonth,
  toISODate,
  weekdayIndex,
  type DayRecord,
  type EntryRecord,
  type FilterKey,
} from "@/lib/core";

function matches(rec: DayRecord | undefined, filter: FilterKey): boolean {
  if (filter === "all") return true;
  if (filter === "overtime") return (rec?.overtime ?? 0) > 0;
  if (filter === "tardy") return (rec?.tardy ?? 0) > 0;
  return (rec?.status ?? "clear") === filter;
}

function DayCell({
  date,
  day,
  isSunday,
  rec,
  dayEntries,
  filter,
  isToday,
  big,
  onPick,
}: {
  date: string;
  day: number;
  isSunday: boolean;
  rec: DayRecord | undefined;
  dayEntries: EntryRecord[];
  filter: FilterKey;
  isToday: boolean;
  big?: boolean;
  onPick: (date: string) => void;
}) {
  const dim = !matches(rec, filter);
  const income = dayEntries.filter((e) => e.kind === "income").reduce((s, e) => s + e.amount, 0);
  const expense = dayEntries.filter((e) => e.kind === "expense").reduce((s, e) => s + e.amount, 0);
  const hasMoney = dayEntries.length > 0;
  const hasNote = !!rec?.note;

  return (
    <button
      type="button"
      onClick={() => onPick(date)}
      aria-label={`Day ${day}`}
      style={{ ...dayCellStyle(rec, isSunday), opacity: dim ? 0.22 : 1 }}
      className="group relative aspect-square rounded-[4px] border border-black/[0.07] text-left transition-[opacity,transform] duration-200 hover:z-10 hover:scale-[1.12] hover:shadow-[0_6px_16px_rgba(20,33,61,0.22)] focus:outline-none focus-visible:ring-2 focus-visible:ring-ink"
    >
      <span
        className={`tnum absolute left-[3px] top-[1px] leading-none ${
          big ? "text-[15px]" : "text-[9.5px]"
        } ${isSunday ? "text-print" : "text-ink/75"}`}
      >
        {day}
      </span>

      {rec && rec.status !== "clear" && (
        <span
          className={`absolute right-[2px] top-[2px] rounded-full ${
            big ? "h-[8px] w-[8px]" : "h-[5px] w-[5px]"
          }`}
          style={{ background: STATUS[rec.status].color }}
        />
      )}

      {hasNote && (
        <span
          className={`absolute bottom-[3px] left-[3px] rounded-full bg-ink/55 ${
            big ? "h-[6px] w-[6px]" : "h-[3.5px] w-[3.5px]"
          }`}
        />
      )}

      {hasMoney && (
        <span
          className={`absolute bottom-[3px] rounded-full ${
            big ? "left-[13px] h-[6px] w-[6px]" : "left-[9px] h-[3.5px] w-[3.5px]"
          }`}
          style={{ background: income >= expense ? MONEY_COLOR.income : MONEY_COLOR.expense }}
        />
      )}

      {rec && rec.tardy > 0 && (
        <span
          className={`pointer-events-none absolute inset-0 rounded-[4px] border-[#B3261E] ${
            big ? "border-[2.5px]" : "border-[1.5px]"
          }`}
        />
      )}

      {rec && rec.overtime > 0 && (
        <span
          className={`tnum absolute bottom-0 right-0 flex items-center justify-center rounded-tl-[4px] bg-[#16A34A] px-[2px] font-semibold leading-none text-white ${
            big ? "h-[17px] min-w-[17px] text-[10px]" : "h-[11px] min-w-[11px] text-[7px]"
          }`}
        >
          {rec.overtime % 1 === 0 ? rec.overtime : rec.overtime.toFixed(1)}
        </span>
      )}

      {isToday && (
        <span className="pointer-events-none absolute inset-0 rounded-[4px] ring-[1.5px] ring-inset ring-ink" />
      )}
    </button>
  );
}

export function MonthCard({
  year,
  month,
  daysByDate,
  entriesByDate,
  filter,
  today,
  onPick,
  onMonthClick,
  big = false,
}: {
  year: number;
  month: number;
  daysByDate: Record<string, DayRecord>;
  entriesByDate: Record<string, EntryRecord[]>;
  filter: FilterKey;
  today: string;
  onPick: (date: string) => void;
  onMonthClick?: (month: number) => void;
  big?: boolean;
}) {
  const total = daysInMonth(year, month);
  const lead = weekdayIndex(year, month, 1);
  const cells: Array<{ day: number; date: string } | null> = [];
  for (let i = 0; i < lead; i++) cells.push(null);
  for (let d = 1; d <= total; d++) cells.push({ day: d, date: toISODate(year, month, d) });
  while (cells.length % 7 !== 0) cells.push(null);

  return (
    <section
      className={`rounded-[12px] border border-line/90 bg-card/75 shadow-[0_1px_0_rgba(120,105,60,0.12)] ${
        big ? "p-4" : "p-2.5 sm:p-3"
      }`}
    >
      {onMonthClick ? (
        <button
          type="button"
          onClick={() => onMonthClick(month)}
          title={`${MONTHS[month]} ${year} — poora mahina kholein`}
          className="block w-full rounded-[8px] px-2 py-1 text-center transition hover:bg-paper-deep/50"
        >
          <h3
            className={`font-display font-black uppercase tracking-[0.18em] text-print ${
              big ? "text-[24px]" : "text-[16px] sm:text-[18px]"
            }`}
          >
            {MONTHS[month]}
          </h3>
        </button>
      ) : (
        <h3
          className={`text-center font-display font-black uppercase tracking-[0.18em] text-print ${
            big ? "text-[24px]" : "text-[16px] sm:text-[18px]"
          }`}
        >
          {MONTHS[month]}
        </h3>
      )}

      <div className={`grid grid-cols-7 gap-[3px] ${big ? "mt-3" : "mt-1.5"}`}>
        {WEEKDAY_HEADER.map((w, i) => (
          <span
            key={i}
            className={`text-center font-semibold uppercase tracking-wider ${
              big ? "text-[11px]" : "text-[9px]"
            } ${i === 0 ? "text-print/85" : "text-muted/70"}`}
          >
            {w}
          </span>
        ))}
      </div>
      <div className={`grid grid-cols-7 gap-[3px] ${big ? "mt-2" : "mt-[3px]"}`}>
        {cells.map((c, i) =>
          c ? (
            <DayCell
              key={c.date}
              date={c.date}
              day={c.day}
              isSunday={i % 7 === 0}
              rec={daysByDate[c.date]}
              dayEntries={entriesByDate[c.date] ?? []}
              filter={filter}
              isToday={c.date === today}
              big={big}
              onPick={onPick}
            />
          ) : (
            <span key={`blank-${i}`} className="aspect-square rounded-[4px] bg-black/[0.03]" />
          ),
        )}
      </div>
    </section>
  );
}

export default function YearGrid({
  year,
  daysByDate,
  entriesByDate,
  filter,
  today,
  onPick,
  onMonthClick,
}: {
  year: number;
  daysByDate: Record<string, DayRecord>;
  entriesByDate: Record<string, EntryRecord[]>;
  filter: FilterKey;
  today: string;
  onPick: (date: string) => void;
  onMonthClick?: (month: number) => void;
}) {
  return (
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-3">
      {Array.from({ length: 12 }).map((_, m) => (
        <MonthCard
          key={m}
          year={year}
          month={m}
          daysByDate={daysByDate}
          entriesByDate={entriesByDate}
          filter={filter}
          today={today}
          onPick={onPick}
          onMonthClick={onMonthClick}
        />
      ))}
    </div>
  );
}
