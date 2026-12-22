"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { CalendarDays, CloudUpload, NotebookPen, Wallet } from "lucide-react";
import { FvpMark, GoogleG } from "@/components/Brand";
import { signIn } from "@/app/actions";

export default function LoginCard() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [name, setName] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setError(null);
    const res = await signIn({ email, name });
    setBusy(false);
    if (res.ok) {
      router.push("/");
      router.refresh();
    } else {
      setError(res.error ?? "Login nahi hua.");
    }
  }

  return (
    <div className="paper-surface min-h-screen lg:flex">
      {/* left: the desk */}
      <div className="relative min-h-[240px] overflow-hidden bg-ink lg:min-h-screen lg:flex-1">
        <div
          className="absolute inset-0 bg-cover bg-center"
          style={{ backgroundImage: "url(/images/login-desk.jpg)" }}
          aria-hidden="true"
        />
        <div
          className="absolute inset-0 bg-gradient-to-t from-ink via-ink/45 to-transparent lg:bg-gradient-to-r lg:from-ink/85 lg:via-ink/35 lg:to-transparent"
          aria-hidden="true"
        />
        <div className="relative flex h-full flex-col justify-end p-7 lg:justify-center lg:p-14">
          <div className="flex items-center gap-3">
            <FvpMark size={42} ink="#fffdf2" paper="#14213d" accent="#f0a201" />
            <div>
              <p className="small-caps text-card/70">FVP</p>
              <p className="font-display text-[20px] font-black leading-none text-card">
                Attendance Planner
              </p>
            </div>
          </div>
          <h1 className="mt-6 max-w-[16ch] font-display text-[34px] font-black leading-[0.95] tracking-tight text-card sm:text-[52px]">
            Poore saal ka register, aapke Gmail ke saath.
          </h1>
          <p className="mt-4 max-w-[46ch] text-[14.5px] leading-relaxed text-card/80 sm:text-[16px]">
            Attendance, daily task note, kharch aur income — sab kuch ek hi register me. Gmail se
            login karte hi poora backup aapke account par surakshit rehta hai.
          </p>
        </div>
      </div>

      {/* right: the sign-in card */}
      <div className="flex flex-1 items-center justify-center px-4 py-10 sm:px-8">
        <div className="w-full max-w-[430px]">
          <div className="rounded-[20px] border border-line bg-card/85 p-6 shadow-[0_20px_60px_rgba(20,33,61,0.12)] sm:p-8">
            <p className="small-caps text-print">Gmail se login</p>
            <h2 className="mt-2 font-display text-[27px] font-black leading-tight text-ink">
              Apne attendance par wapas aane ke liye sign in karein
            </h2>
            <p className="mt-2.5 text-[13.5px] leading-relaxed text-muted">
              Aapki Gmail ID hi aapki register ki chaabi hai — kisi bhi phone par wahi Gmail se login
              karke saara data, note aur paisa wapas mil jayega.
            </p>

            <form onSubmit={handleSubmit} className="mt-6 space-y-3">
              <label className="block">
                <span className="small-caps text-muted">Aapka naam</span>
                <input
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Jaise — Rahul Sharma"
                  className="mt-2 w-full rounded-[12px] border border-line bg-card px-4 py-3.5 text-[15px] outline-none transition focus:border-ink"
                />
              </label>

              <label className="block">
                <span className="small-caps text-muted">Gmail address</span>
                <input
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="aapka.name@gmail.com"
                  className="mt-2 w-full rounded-[12px] border border-line bg-card px-4 py-3.5 text-[15px] outline-none transition focus:border-ink"
                />
              </label>

              {error && (
                <p className="rounded-[10px] border border-print/30 bg-print/5 px-3.5 py-2.5 text-[12.5px] text-print">
                  {error}
                </p>
              )}

              <button
                type="submit"
                disabled={busy}
                className="flex w-full items-center justify-center gap-2.5 rounded-[12px] bg-ink px-5 py-4 text-[15.5px] font-semibold text-card transition hover:bg-ink-soft disabled:opacity-60"
              >
                <GoogleG size={19} />
                {busy ? "Login ho raha hai…" : "Gmail se login karein"}
              </button>
            </form>

            <ul className="mt-6 space-y-2.5 border-t border-line pt-5">
              {[
                [<CalendarDays key="c" size={16} />, "Poore saal ka colour-coded attendance board"],
                [<NotebookPen key="n" size={16} />, "Har din ka task note — kaam ka poora vivran"],
                [<Wallet key="w" size={16} />, "Daily kharch / income aur mahine ka paisa graph"],
                [<CloudUpload key="b" size={16} />, "Gmail account par backup — kabhi bhi, kahin bhi"],
              ].map(([icon, text], i) => (
                <li key={i} className="flex items-start gap-2.5 text-[13px] text-ink-soft">
                  <span className="mt-[2px] text-print">{icon}</span>
                  {text}
                </li>
              ))}
            </ul>
          </div>

          <p className="mt-4 text-center text-[11.5px] leading-relaxed text-muted">
            Naye account par ek demo saal ka register milta hai — jise aap Clear Day karke apne
            sachhe data se badal sakte hain.
          </p>
        </div>
      </div>
    </div>
  );
}
