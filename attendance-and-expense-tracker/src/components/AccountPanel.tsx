"use client";

import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import {
  CloudUpload,
  DatabaseBackup,
  Download,
  LogOut,
  Mail,
  RefreshCw,
  Sparkles,
  Trash2,
  X,
} from "lucide-react";
import { GoogleG } from "@/components/Brand";
import {
  createBackup,
  deleteBackup,
  getBackup,
  listBackups,
  restoreBackup,
  signOut,
  togglePro,
} from "@/app/actions";
import type { BackupPayload } from "@/db/schema";
import type { UserRecord } from "@/lib/core";

type BackupItem = {
  id: string;
  label: string;
  dayCount: number;
  entryCount: number;
  createdAt: string;
};

export default function AccountPanel({
  user,
  open,
  onClose,
  notify,
}: {
  user: UserRecord;
  open: boolean;
  onClose: () => void;
  notify: (msg: string) => void;
}) {
  const router = useRouter();
  const [items, setItems] = useState<BackupItem[]>([]);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const fileRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    if (!open) return;
    let alive = true;
    setLoading(true);
    listBackups()
      .then((res) => {
        if (alive && res.ok && Array.isArray(res.items)) setItems(res.items as BackupItem[]);
      })
      .finally(() => alive && setLoading(false));
    return () => {
      alive = false;
    };
  }, [open]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && onClose();
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose]);

  if (!open) return null;

  async function handleCreateBackup() {
    setBusy(true);
    const res = await createBackup();
    setBusy(false);
    if (res.ok) {
      notify("Backup aapke Gmail account par save ho gaya ✓");
      const list = await listBackups();
      if (list.ok && Array.isArray(list.items)) setItems(list.items as BackupItem[]);
    } else {
      notify(res.error ?? "Backup nahi bana.");
    }
  }

  async function handleDownload(id: string) {
    const res = await getBackup(id);
    if (!res.ok || !res.payload) {
      notify("Backup load nahi hua.");
      return;
    }
    const blob = new Blob([JSON.stringify(res.payload, null, 2)], {
      type: "application/json",
    });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `fvp-attendance-backup-${id.slice(0, 8)}.json`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    notify("Backup file download ho gayi.");
  }

  async function handleRestore(id: string) {
    const res = await getBackup(id);
    if (!res.ok || !res.payload) {
      notify("Backup load nahi hua.");
      return;
    }
    setBusy(true);
    const out = await restoreBackup(res.payload as BackupPayload);
    setBusy(false);
    if (out.ok) {
      router.refresh();
      notify(`Restore ho gaya — ${out.restoredDays} din, ${out.restoredEntries} entries ✓`);
      onClose();
    } else {
      notify(out.error ?? "Restore nahi hua.");
    }
  }

  async function handleDelete(id: string) {
    await deleteBackup(id);
    setItems((prev) => prev.filter((b) => b.id !== id));
    notify("Backup delete kar diya.");
  }

  async function handleFileRestore(file: File) {
    try {
      const text = await file.text();
      const parsed = JSON.parse(text) as BackupPayload;
      setBusy(true);
      const out = await restoreBackup(parsed);
      setBusy(false);
      if (out.ok) {
        router.refresh();
        notify(`Restore ho gaya — ${out.restoredDays} din, ${out.restoredEntries} entries ✓`);
        onClose();
      } else {
        notify(out.error ?? "File sahi nahi hai.");
      }
    } catch {
      notify("File padhi nahi ja saki.");
    }
  }

  const mailto = `mailto:${encodeURIComponent(user.email)}?subject=${encodeURIComponent(
    "FVP Attendance Planner — Backup",
  )}&body=${encodeURIComponent(
    `Namaste ${user.name || ""},\n\nYe aapke FVP Attendance Planner ka backup link hai.\nKisi bhi phone par apni Gmail se login karke poora attendance, task note aur kharch/income dekh sakte hain.\n\nBackup banane ka samay: ${new Date().toLocaleString("en-IN")}\n\n— FVP Attendance Planner`,
  )}`;

  return (
    <div className="fixed inset-0 z-50 flex justify-end">
      <div className="anim-fade absolute inset-0 bg-ink/50" onClick={onClose} aria-hidden="true" />
      <aside className="anim-slide scrollbar-thin relative flex h-full w-full max-w-[420px] flex-col overflow-y-auto border-l border-line bg-card">
        <header className="sticky top-0 z-10 flex items-start justify-between gap-3 bg-ink px-5 py-4 text-card">
          <div>
            <p className="small-caps text-card/60">Gmail account</p>
            <h2 className="mt-1 flex items-center gap-2 font-display text-[19px] font-bold leading-tight">
              <GoogleG size={19} />
              <span className="truncate">{user.email}</span>
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Panel band karein"
            className="rounded-full p-1.5 text-card/80 transition hover:bg-white/10"
          >
            <X size={20} />
          </button>
        </header>

        <div className="space-y-6 px-5 py-5">
          {/* PRO */}
          <section className="rounded-[14px] border border-line bg-paper/50 p-4">
            <div className="flex items-center justify-between gap-3">
              <div>
                <p className="flex items-center gap-2 font-display text-[16px] font-bold text-ink">
                  <Sparkles size={17} className="text-print" /> PRO Mode
                </p>
                <p className="mt-1 text-[12.5px] leading-relaxed text-muted">
                  Workplace tracking, task note history aur daily kharch / income register.
                </p>
              </div>
              <button
                type="button"
                role="switch"
                aria-checked={user.pro}
                onClick={async () => {
                  await togglePro(!user.pro);
                  router.refresh();
                  notify(user.pro ? "PRO mode off." : "PRO mode on ✓");
                }}
                className={`relative h-8 w-[58px] shrink-0 rounded-full transition ${
                  user.pro ? "bg-[#16A34A]" : "bg-line"
                }`}
              >
                <span
                  className={`absolute top-1 h-6 w-6 rounded-full bg-card shadow transition-all ${
                    user.pro ? "left-[29px]" : "left-1"
                  }`}
                />
              </button>
            </div>
          </section>

          {/* Backup */}
          <section>
            <h3 className="small-caps text-muted">Backup &amp; restore</h3>
            <p className="mt-2 text-[13px] leading-relaxed text-muted">
              Poora saal ka attendance, note aur paisa aapke Gmail account par surakshit rakhein —
              kisi bhi naye phone par wahi Gmail se login karte hi sab wapas mil jayega.
            </p>

            <div className="mt-3 grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={handleCreateBackup}
                disabled={busy}
                className="flex items-center justify-center gap-2 rounded-[12px] bg-ink px-4 py-3 text-[13.5px] font-semibold text-card transition hover:bg-ink-soft disabled:opacity-60"
              >
                <DatabaseBackup size={17} /> Backup banayein
              </button>
              <a
                href={mailto}
                className="flex items-center justify-center gap-2 rounded-[12px] border border-line bg-card px-4 py-3 text-[13.5px] font-semibold text-ink transition hover:border-ink/40 hover:bg-paper"
              >
                <Mail size={17} /> Gmail par bhejein
              </a>
            </div>

            <button
              type="button"
              onClick={() => fileRef.current?.click()}
              className="mt-2 flex w-full items-center justify-center gap-2 rounded-[12px] border border-dashed border-line px-4 py-3 text-[13px] font-semibold text-muted transition hover:border-ink/40 hover:text-ink"
            >
              <CloudUpload size={17} /> JSON backup file se restore karein
            </button>
            <input
              ref={fileRef}
              type="file"
              accept="application/json,.json"
              className="hidden"
              onChange={(e) => {
                const f = e.target.files?.[0];
                if (f) void handleFileRestore(f);
                e.target.value = "";
              }}
            />
          </section>

          {/* Backup history */}
          <section>
            <h3 className="small-caps text-muted">Backup history</h3>
            {loading ? (
              <p className="mt-3 text-[13px] text-muted">Load ho raha hai…</p>
            ) : items.length === 0 ? (
              <p className="mt-3 rounded-[12px] border border-dashed border-line px-4 py-6 text-center text-[13px] text-muted">
                Abhi tak koi backup nahi bana. Upar se abhi backup banayein.
              </p>
            ) : (
              <ul className="mt-2 divide-y divide-line/70">
                {items.map((b) => (
                  <li key={b.id} className="flex items-center gap-3 py-3">
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-[13.5px] font-semibold text-ink">{b.label}</p>
                      <p className="tnum text-[11px] text-muted">
                        {new Date(b.createdAt).toLocaleString("en-IN")} · {b.dayCount} din ·{" "}
                        {b.entryCount} entries
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => void handleDownload(b.id)}
                      aria-label="Download"
                      className="rounded-full p-2 text-muted transition hover:bg-paper hover:text-ink"
                    >
                      <Download size={16} />
                    </button>
                    <button
                      type="button"
                      onClick={() => void handleRestore(b.id)}
                      aria-label="Restore"
                      className="rounded-full p-2 text-muted transition hover:bg-paper hover:text-ink"
                    >
                      <RefreshCw size={16} />
                    </button>
                    <button
                      type="button"
                      onClick={() => void handleDelete(b.id)}
                      aria-label="Delete"
                      className="rounded-full p-2 text-muted transition hover:bg-print/10 hover:text-print"
                    >
                      <Trash2 size={16} />
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </section>

          <button
            type="button"
            onClick={async () => {
              await signOut();
              router.refresh();
            }}
            className="flex w-full items-center justify-center gap-2 rounded-[12px] border border-line px-4 py-3.5 text-[14px] font-semibold text-print transition hover:bg-print/5"
          >
            <LogOut size={17} /> Gmail se sign out
          </button>

          <p className="pb-4 text-center text-[11px] leading-relaxed text-muted">
            FVP Attendance Planner · Attendance, Task Note &amp; Money
            <br />
            Data sirf aapke Gmail account ke saath judta hai.
          </p>
        </div>
      </aside>
    </div>
  );
}
