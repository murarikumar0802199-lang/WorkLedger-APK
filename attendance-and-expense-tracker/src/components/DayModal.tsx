"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import {
  Building2,
  Check,
  Lock,
  NotebookPen,
  Pin,
  Plus,
  Trash2,
  Wallet,
  X,
} from "lucide-react";
import {
  EXPENSE_CATEGORIES,
  INCOME_CATEGORIES,
  MONEY_COLOR,
  STATUS,
  STATUS_ORDER,
  WORKPLACE,
  WORK_ORDER,
  formatINR,
  formatLongDate,
  type DayRecord,
  type EntryRecord,
  type MoneyKind,
  type StatusKey,
  type WorkKey,
} from "@/lib/core";
import { addEntry, clearDay, deleteEntry, saveDay, togglePro } from "@/app/actions";

const QUICK_NOTES = [
  "Subah ki meeting — target review.",
  "Client call hui, follow-up karna hai.",
  "Site visit / field kaam kiya.",
  "Pending kaam agle din ke liye.",
];

export default function DayModal({
  date,
  rec,
  entries,
  pro,
  onClose,
  notify,
  initialTab = "attendance",
}: {
  date: string;
  rec: DayRecord | undefined;
  entries: EntryRecord[];
  pro: boolean;
  onClose: () => void;
  notify: (msg: string) => void;
  initialTab?: "attendance" | "note" | "money";
}) {
  const router = useRouter();
  const [tab, setTab] = useState<"attendance" | "note" | "money">(initialTab);
  const [status, setStatus] = useState<StatusKey>(rec?.status ?? "clear");
  const [workplace, setWorkplace] = useState<WorkKey>(rec?.workplace ?? "office");
  const [overtime, setOvertime] = useState(String(rec?.overtime ?? 0));
  const [tardy, setTardy] = useState(String(rec?.tardy ?? 0));
  const [note, setNote] = useState(rec?.note ?? "");
  const [busy, setBusy] = useState(false);

  const [kind, setKind] = useState<MoneyKind>("expense");
  const [amount, setAmount] = useState("");
  const [category, setCategory] = useState("Khana");
  const [entryNote, setEntryNote] = useState("");

  useEffect(() => {
    setStatus(rec?.status ?? "clear");
    setWorkplace(rec?.workplace ?? "office");
    setOvertime(String(rec?.overtime ?? 0));
    setTardy(String(rec?.tardy ?? 0));
    setNote(rec?.note ?? "");
    setTab(initialTab);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [date]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") onClose();
    };
    window.addEventListener("keydown", onKey);
    const prev = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      window.removeEventListener("keydown", onKey);
      document.body.style.overflow = prev;
    };
  }, [onClose]);

  const dayIncome = entries.filter((e) => e.kind === "income").reduce((s, e) => s + e.amount, 0);
  const dayExpense = entries.filter((e) => e.kind === "expense").reduce((s, e) => s + e.amount, 0);

  async function handleSave() {
    setBusy(true);
    const res = await saveDay({
      date,
      status,
      workplace,
      overtime: Number(overtime) || 0,
      tardy: Number(tardy) || 0,
      note,
    });
    setBusy(false);
    if (res.ok) {
      router.refresh();
      notify("Din ka record save ho gaya ✓");
      onClose();
    } else {
      notify(res.error ?? "Save nahi hua.");
    }
  }

  async function handleClear() {
    setBusy(true);
    await clearDay(date);
    setBusy(false);
    router.refresh();
    notify("Din clear kar diya gaya.");
    onClose();
  }

  async function handleAddEntry() {
    const value = Number(amount) || 0;
    if (value <= 0) {
      notify("Amount daalein.");
      return;
    }
    setBusy(true);
    const res = await addEntry({
      date,
      kind,
      category,
      amount: value,
      note: entryNote,
    });
    setBusy(false);
    if (res.ok) {
      setAmount("");
      setEntryNote("");
      router.refresh();
      notify(kind === "income" ? "Income add ho gayi ✓" : "Kharch add ho gaya ✓");
    } else {
      notify(res.error ?? "Add nahi hua.");
    }
  }

  async function handleDeleteEntry(id: string) {
    await deleteEntry(id);
    router.refresh();
    notify("Entry hata di gayi.");
  }

  const summaryStatus = STATUS[status];

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center sm:items-center">
      <div
        className="anim-fade absolute inset-0 bg-ink/55 backdrop-blur-[2px]"
        onClick={onClose}
        aria-hidden="true"
      />
      <div
        role="dialog"
        aria-modal="true"
        aria-label={formatLongDate(date)}
        className="anim-sheet relative flex max-h-[93vh] w-full max-w-[460px] flex-col overflow-hidden rounded-t-[20px] border border-line bg-card shadow-[0_-10px_50px_rgba(20,33,61,0.35)] sm:rounded-[20px]"
      >
        {/* header */}
        <div className="flex items-start justify-between gap-3 bg-ink px-5 pb-4 pt-4 text-card">
          <div>
            <h2 className="font-display text-[22px] font-black leading-tight tracking-tight">
              {formatLongDate(date)}
            </h2>
            <p className="mt-0.5 text-[12.5px] text-card/70">
              Attendance, Task Note &amp; Daily Kharch/Income
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Band karein"
            className="mt-1 rounded-full p-1.5 text-card/80 transition hover:bg-white/10 hover:text-card"
          >
            <X size={22} />
          </button>
        </div>

        {/* live summary strip */}
        <div className="border-b border-line bg-paper-deep/60 px-5 py-2.5">
          <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-[13px] text-ink">
            <span className="flex items-center gap-1.5 font-semibold">
              <Pin size={15} style={{ color: summaryStatus.color }} />
              {summaryStatus.label}
            </span>
            <span className="flex items-center gap-1.5">
              <Building2 size={15} style={{ color: WORKPLACE[workplace].color }} />
              {WORKPLACE[workplace].label}
            </span>
          </div>
          <p className="mt-1 flex items-start gap-1.5 text-[12px] text-muted">
            <NotebookPen size={13} className="mt-[2px] shrink-0" />
            <span className="line-clamp-2">{note ? note : "No note"}</span>
          </p>
        </div>

        {/* tabs */}
        <div className="flex shrink-0 border-b border-line bg-card">
          {(
            [
              ["attendance", "Attendance", <Check key="a" size={15} />],
              ["note", "Task Note", <NotebookPen key="n" size={15} />],
              ["money", "Kharch / Cash", <Wallet key="m" size={15} />],
            ] as const
          ).map(([key, label, icon]) => (
            <button
              key={key}
              type="button"
              onClick={() => setTab(key)}
              className={`flex flex-1 items-center justify-center gap-1.5 border-b-[3px] px-2 py-3 text-[13.5px] font-semibold transition ${
                tab === key
                  ? "border-ink text-ink"
                  : "border-transparent text-muted hover:text-ink"
              }`}
            >
              {icon}
              {label}
            </button>
          ))}
        </div>

        {/* body */}
        <div className="scrollbar-thin flex-1 overflow-y-auto px-5 py-5">
          {tab === "attendance" && (
            <div className="space-y-6">
              <div>
                <p className="small-caps text-muted">Status</p>
                <div className="mt-3 flex flex-wrap gap-2.5">
                  {STATUS_ORDER.map((key) => {
                    const active = status === key;
                    return (
                      <button
                        key={key}
                        type="button"
                        onClick={() => setStatus(key)}
                        className={`flex items-center gap-2 rounded-full border px-4 py-2.5 text-[14px] font-semibold transition ${
                          active
                            ? "border-ink bg-paper shadow-[0_2px_0_rgba(20,33,61,0.18)]"
                            : "border-line bg-card text-ink-soft hover:border-ink/40"
                        }`}
                        style={active ? { boxShadow: `inset 0 0 0 2px ${STATUS[key].color}` } : undefined}
                      >
                        <span
                          className="h-2.5 w-2.5 rounded-full"
                          style={{ background: STATUS[key].color }}
                        />
                        {STATUS[key].label}
                      </button>
                    );
                  })}
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <label className="block">
                  <span className="text-[13.5px] font-semibold text-ink-soft">Overtime (Hours)</span>
                  <input
                    type="number"
                    inputMode="decimal"
                    min={0}
                    max={24}
                    step={0.5}
                    value={overtime}
                    onChange={(e) => setOvertime(e.target.value)}
                    className="tnum mt-2 w-full rounded-[12px] border border-line bg-card px-4 py-3 text-[17px] text-ink outline-none transition focus:border-ink"
                  />
                </label>
                <label className="block">
                  <span className="text-[13.5px] font-semibold text-ink-soft">Tardy (Minutes)</span>
                  <input
                    type="number"
                    inputMode="numeric"
                    min={0}
                    max={1440}
                    value={tardy}
                    onChange={(e) => setTardy(e.target.value)}
                    className="tnum mt-2 w-full rounded-[12px] border border-line bg-card px-4 py-3 text-[17px] text-ink outline-none transition focus:border-ink"
                  />
                </label>
              </div>

              <div>
                <p className="small-caps text-muted">PRO Workplace</p>
                {pro ? (
                  <select
                    value={workplace}
                    onChange={(e) => setWorkplace(e.target.value as WorkKey)}
                    className="mt-2.5 w-full appearance-none rounded-[12px] border border-line bg-card px-4 py-3.5 text-[15.5px] text-ink outline-none transition focus:border-ink"
                  >
                    {WORK_ORDER.map((key) => (
                      <option key={key} value={key}>
                        {WORKPLACE[key].label}
                      </option>
                    ))}
                  </select>
                ) : (
                  <ProLock
                    text="Workplace tracking PRO me hai."
                    onUnlock={async () => {
                      await togglePro(true);
                      router.refresh();
                      notify("PRO mode on ho gaya ✓");
                    }}
                  />
                )}
              </div>
            </div>
          )}

          {tab === "note" && (
            <div>
              <p className="small-caps text-muted">Aaj ka poora kaam ka vivran</p>
              <textarea
                value={note}
                onChange={(e) => setNote(e.target.value)}
                rows={8}
                placeholder="Din bhar kya kaam hua, kisse mili, kya pending hai — sab yahan likhein…"
                className="mt-3 w-full resize-y rounded-[14px] border border-line bg-paper/60 px-4 py-3.5 text-[15px] leading-relaxed text-ink outline-none transition focus:border-ink"
              />
              <div className="mt-2 flex items-center justify-between text-[11.5px] text-muted">
                <span>Ye note sirf aapke register me save hoga.</span>
                <span className="tnum">{note.length}/8000</span>
              </div>

              <div className="mt-4 flex flex-wrap gap-2">
                {QUICK_NOTES.map((q) => (
                  <button
                    key={q}
                    type="button"
                    onClick={() => setNote((n) => (n ? `${n}\n• ${q}` : `• ${q}`))}
                    className="rounded-full border border-line bg-card px-3.5 py-2 text-[12.5px] text-ink-soft transition hover:border-ink/40 hover:bg-paper"
                  >
                    + {q}
                  </button>
                ))}
              </div>

              {pro ? null : (
                <div className="mt-5">
                  <ProLock
                    text="Task Note history report me PRO me milti hai."
                    onUnlock={async () => {
                      await togglePro(true);
                      router.refresh();
                      notify("PRO mode on ho gaya ✓");
                    }}
                  />
                </div>
              )}
            </div>
          )}

          {tab === "money" && (
            <div>
              {pro ? (
                <div>
                  <div className="flex gap-2">
                    {(
                      [
                        ["expense", "Kharch", MONEY_COLOR.expense],
                        ["income", "Income / Cash", MONEY_COLOR.income],
                      ] as const
                    ).map(([key, label, color]) => (
                      <button
                        key={key}
                        type="button"
                        onClick={() => {
                          setKind(key);
                          setCategory(key === "income" ? "Salary" : "Khana");
                        }}
                        className={`flex-1 rounded-[12px] border px-3 py-2.5 text-[13.5px] font-semibold transition ${
                          kind === key ? "text-white" : "border-line bg-card text-ink-soft"
                        }`}
                        style={
                          kind === key
                            ? { background: color, borderColor: color }
                            : undefined
                        }
                      >
                        {label}
                      </button>
                    ))}
                  </div>

                  <div className="mt-4 grid grid-cols-2 gap-3">
                    <label className="block">
                      <span className="small-caps text-muted">Amount (₹)</span>
                      <input
                        type="number"
                        inputMode="decimal"
                        min={0}
                        value={amount}
                        onChange={(e) => setAmount(e.target.value)}
                        placeholder="0"
                        className="tnum mt-2 w-full rounded-[12px] border border-line bg-card px-4 py-3 text-[17px] outline-none transition focus:border-ink"
                      />
                    </label>
                    <label className="block">
                      <span className="small-caps text-muted">Category</span>
                      <select
                        value={category}
                        onChange={(e) => setCategory(e.target.value)}
                        className="mt-2 w-full appearance-none rounded-[12px] border border-line bg-card px-3 py-3 text-[15px] outline-none transition focus:border-ink"
                      >
                        {(kind === "income" ? INCOME_CATEGORIES : EXPENSE_CATEGORIES).map((c) => (
                          <option key={c} value={c}>
                            {c}
                          </option>
                        ))}
                      </select>
                    </label>
                  </div>

                  <label className="mt-3 block">
                    <span className="small-caps text-muted">Vivran</span>
                    <input
                      value={entryNote}
                      onChange={(e) => setEntryNote(e.target.value)}
                      placeholder="Jaise — office lunch, auto kiraya, salary credit"
                      className="mt-2 w-full rounded-[12px] border border-line bg-card px-4 py-3 text-[14.5px] outline-none transition focus:border-ink"
                    />
                  </label>

                  <button
                    type="button"
                    onClick={handleAddEntry}
                    disabled={busy}
                    className="mt-4 flex w-full items-center justify-center gap-2 rounded-[12px] bg-ink px-4 py-3.5 text-[15px] font-semibold text-card transition hover:bg-ink-soft disabled:opacity-60"
                  >
                    <Plus size={18} /> {kind === "income" ? "Income jodein" : "Kharch jodein"}
                  </button>

                  <div className="mt-5 grid grid-cols-3 gap-2">
                    <MoneyTile label="Aaj kharch" value={dayExpense} color={MONEY_COLOR.expense} />
                    <MoneyTile label="Aaj income" value={dayIncome} color={MONEY_COLOR.income} />
                    <MoneyTile
                      label="Net"
                      value={dayIncome - dayExpense}
                      color={dayIncome - dayExpense >= 0 ? MONEY_COLOR.income : "#B3261E"}
                    />
                  </div>

                  <div className="mt-5">
                    <p className="small-caps text-muted">Aaj ki entries</p>
                    {entries.length === 0 ? (
                      <p className="mt-3 rounded-[12px] border border-dashed border-line px-4 py-6 text-center text-[13px] text-muted">
                        Aaj koi kharch / income add nahi hua.
                      </p>
                    ) : (
                      <ul className="mt-2 divide-y divide-line/70">
                        {entries.map((e) => (
                          <li key={e.id} className="flex items-center gap-3 py-2.5">
                            <span
                              className="h-2 w-2 shrink-0 rounded-full"
                              style={{ background: MONEY_COLOR[e.kind] }}
                            />
                            <div className="min-w-0 flex-1">
                              <p className="truncate text-[14px] font-medium text-ink">
                                {e.category}
                                {e.note ? <span className="text-muted"> — {e.note}</span> : null}
                              </p>
                              <p className="text-[11px] uppercase tracking-wider text-muted">
                                {e.kind === "income" ? "Income" : "Kharch"}
                              </p>
                            </div>
                            <span
                              className="tnum text-[14.5px] font-semibold"
                              style={{ color: MONEY_COLOR[e.kind] }}
                            >
                              {e.kind === "income" ? "+" : "−"}
                              {formatINR(e.amount)}
                            </span>
                            <button
                              type="button"
                              onClick={() => handleDeleteEntry(e.id)}
                              aria-label="Entry delete karein"
                              className="rounded-full p-1.5 text-muted transition hover:bg-print/10 hover:text-print"
                            >
                              <Trash2 size={15} />
                            </button>
                          </li>
                        ))}
                      </ul>
                    )}
                  </div>
                </div>
              ) : (
                <ProLock
                  text="Daily kharch / income register PRO feature hai."
                  onUnlock={async () => {
                    await togglePro(true);
                    router.refresh();
                    notify("PRO mode on ho gaya ✓");
                  }}
                />
              )}
            </div>
          )}
        </div>

        {/* footer */}
        <div className="flex items-center justify-between gap-2 border-t border-line bg-paper-deep/50 px-5 py-3.5">
          <button
            type="button"
            onClick={handleClear}
            disabled={busy}
            className="text-[14px] font-semibold text-print transition hover:opacity-75"
          >
            Clear Day
          </button>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onClose}
              className="px-3 py-2.5 text-[14.5px] font-semibold text-muted transition hover:text-ink"
            >
              Cancel
            </button>
            <button
              type="button"
              onClick={handleSave}
              disabled={busy}
              className="rounded-[12px] bg-ink px-7 py-3 text-[15px] font-semibold text-card transition hover:bg-ink-soft disabled:opacity-60"
            >
              {busy ? "…" : "Save"}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}

function MoneyTile({ label, value, color }: { label: string; value: number; color: string }) {
  return (
    <div className="rounded-[12px] border border-line bg-card px-3 py-2.5">
      <p className="text-[10.5px] uppercase tracking-[0.12em] text-muted">{label}</p>
      <p className="tnum mt-1 text-[15px] font-semibold" style={{ color }}>
        {value < 0 ? "−" : ""}
        {formatINR(Math.abs(value))}
      </p>
    </div>
  );
}

function ProLock({ text, onUnlock }: { text: string; onUnlock: () => void }) {
  return (
    <div className="mt-2.5 flex items-center gap-3 rounded-[12px] border border-dashed border-line bg-paper/50 px-4 py-3.5">
      <Lock size={18} className="shrink-0 text-muted" />
      <p className="flex-1 text-[13px] text-muted">{text}</p>
      <button
        type="button"
        onClick={onUnlock}
        className="rounded-full bg-ink px-3.5 py-2 text-[12.5px] font-semibold text-card transition hover:bg-ink-soft"
      >
        PRO On
      </button>
    </div>
  );
}
