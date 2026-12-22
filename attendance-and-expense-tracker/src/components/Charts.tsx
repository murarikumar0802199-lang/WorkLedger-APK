import { alpha, formatINRShort } from "@/lib/core";

export type Bar = { label: string; value: number; color: string };

/** Printed register bar chart: hairline grid, rotated labels, growing bars. */
export function BarChart({
  bars,
  height = 240,
  unit = "",
}: {
  bars: Bar[];
  height?: number;
  unit?: string;
}) {
  const W = 360;
  const H = height;
  const padL = 36;
  const padR = 10;
  const padT = 16;
  const padB = 58;
  const plotW = W - padL - padR;
  const plotH = H - padT - padB;
  const max = Math.max(1, ...bars.map((b) => b.value));
  const niceMax = Math.ceil(max * 1.15 * 2) / 2 || 1;
  const ticks = 4;
  const step = plotW / Math.max(1, bars.length);
  const barW = Math.min(52, step * 0.52);

  return (
    <svg viewBox={`0 0 ${W} ${H}`} className="w-full" role="img" aria-label="chart">
      {Array.from({ length: ticks + 1 }).map((_, i) => {
        const y = padT + (plotH * i) / ticks;
        const value = niceMax - (niceMax * i) / ticks;
        return (
          <g key={i}>
            <line x1={padL} x2={W - padR} y1={y} y2={y} stroke="#d9cfa2" strokeWidth={i === ticks ? 1.4 : 1} />
            <text
              x={padL - 8}
              y={y + 3.5}
              textAnchor="end"
              fontSize="10"
              fontFamily="IBM Plex Mono, monospace"
              fill="#6b6a5c"
            >
              {value % 1 === 0 ? value : value.toFixed(1)}
            </text>
          </g>
        );
      })}

      {bars.map((b, i) => {
        const h = (b.value / niceMax) * plotH;
        const x = padL + step * i + (step - barW) / 2;
        const y = padT + plotH - h;
        return (
          <g key={b.label + i}>
            <rect
              x={x}
              y={y}
              width={barW}
              height={Math.max(h, b.value > 0 ? 2 : 0)}
              rx={4}
              fill={b.color}
              className="anim-bar"
              style={{ animationDelay: `${i * 70}ms` }}
            />
            <text
              x={x + barW / 2}
              y={y - 7}
              textAnchor="middle"
              fontSize="12"
              fontWeight="600"
              fontFamily="IBM Plex Mono, monospace"
              fill="#14213d"
            >
              {b.value % 1 === 0 ? b.value : b.value.toFixed(1)}
              {unit}
            </text>
            <text
              transform={`rotate(-32 ${x + barW / 2} ${padT + plotH + 16})`}
              x={x + barW / 2}
              y={padT + plotH + 16}
              textAnchor="end"
              fontSize="12"
              fontWeight="500"
              fill="#4a4a3f"
            >
              {b.label}
            </text>
          </g>
        );
      })}
    </svg>
  );
}

/** Workplace donut — exactly the PRO chart from the report screen. */
export function DonutChart({
  slices,
  size = 210,
}: {
  slices: Bar[];
  size?: number;
}) {
  const total = slices.reduce((s, x) => s + x.value, 0);
  const cx = 110;
  const cy = 110;
  const r = 66;
  const strokeW = 52;
  const C = 2 * Math.PI * r;
  let acc = 0;

  return (
    <div className="flex flex-col items-center">
      <svg viewBox="0 0 220 220" width={size} height={size} role="img" aria-label="workplace split">
        <circle cx={cx} cy={cy} r={r} fill="none" stroke="#f0ead2" strokeWidth={strokeW} />
        {total > 0 &&
          slices.map((s, i) => {
            const frac = s.value / total;
            const len = Math.max(0, frac * C - 3);
            const dash = `${len} ${C - len}`;
            const offset = -acc;
            acc += frac * C;
            return (
              <circle
                key={s.label + i}
                cx={cx}
                cy={cy}
                r={r}
                fill="none"
                stroke={s.color}
                strokeWidth={strokeW}
                strokeDasharray={dash}
                strokeDashoffset={offset}
                transform={`rotate(-90 ${cx} ${cy})`}
                strokeLinecap="butt"
                className="anim-fade"
              />
            );
          })}
        <circle cx={cx} cy={cy} r={r - strokeW / 2 - 2} fill="#fffdf2" />
        <text
          x={cx}
          y={cy - 2}
          textAnchor="middle"
          fontFamily="Fraunces, serif"
          fontWeight="900"
          fontSize="30"
          fill="#14213d"
        >
          {total}
        </text>
        <text
          x={cx}
          y={cy + 18}
          textAnchor="middle"
          fontFamily="IBM Plex Mono, monospace"
          fontSize="10"
          letterSpacing="2"
          fill="#6b6a5c"
        >
          DAYS
        </text>
      </svg>
    </div>
  );
}

export function ChartLegend({ slices }: { slices: Bar[] }) {
  return (
    <div className="mt-3 flex flex-wrap items-center justify-center gap-x-4 gap-y-2">
      {slices.map((s, i) => (
        <span key={s.label + i} className="flex items-center gap-1.5 text-[13px] text-ink-soft">
          <span className="h-2.5 w-2.5 rounded-[2px]" style={{ background: s.color }} />
          {s.label}
          <span className="tnum text-[11px] text-muted">{s.value}</span>
        </span>
      ))}
    </div>
  );
}

/** Income vs expense per month with a dashed net line — the money graph. */
export function MoneyChart({
  months,
}: {
  months: { label: string; income: number; expense: number }[];
}) {
  const W = 360;
  const H = 260;
  const padL = 42;
  const padR = 10;
  const padT = 18;
  const padB = 56;
  const plotW = W - padL - padR;
  const plotH = H - padT - padB;
  const max = Math.max(1, ...months.map((m) => Math.max(m.income, m.expense)));
  const niceMax = Math.ceil((max * 1.12) / 500) * 500 || 1;
  const step = plotW / Math.max(1, months.length);
  const barW = Math.min(11, step * 0.28);
  const netMax = Math.max(1, ...months.map((m) => Math.abs(m.income - m.expense)));

  const yOf = (v: number) => padT + plotH - (v / niceMax) * plotH;
  const netPoints = months
    .map((m, i) => {
      const x = padL + step * i + step / 2;
      const y = padT + plotH / 2 - ((m.income - m.expense) / netMax) * (plotH / 2 - 8);
      return `${x},${y}`;
    })
    .join(" ");

  return (
    <svg viewBox={`0 0 ${W} ${H}`} className="w-full" role="img" aria-label="money chart">
      {Array.from({ length: 5 }).map((_, i) => {
        const y = padT + (plotH * i) / 4;
        const value = niceMax - (niceMax * i) / 4;
        return (
          <g key={i}>
            <line x1={padL} x2={W - padR} y1={y} y2={y} stroke="#d9cfa2" strokeWidth={i === 4 ? 1.4 : 1} />
            <text
              x={padL - 8}
              y={y + 3.5}
              textAnchor="end"
              fontSize="9.5"
              fontFamily="IBM Plex Mono, monospace"
              fill="#6b6a5c"
            >
              {formatINRShort(value)}
            </text>
          </g>
        );
      })}

      {months.map((m, i) => {
        const cx = padL + step * i + step / 2;
        return (
          <g key={m.label + i}>
            <rect
              x={cx - barW - 1.5}
              y={yOf(m.income)}
              width={barW}
              height={Math.max(1.5, padT + plotH - yOf(m.income))}
              rx={2}
              fill="#0F766E"
              className="anim-bar"
              style={{ animationDelay: `${i * 45}ms` }}
            />
            <rect
              x={cx + 1.5}
              y={yOf(m.expense)}
              width={barW}
              height={Math.max(1.5, padT + plotH - yOf(m.expense))}
              rx={2}
              fill="#B45309"
              className="anim-bar"
              style={{ animationDelay: `${i * 45 + 60}ms` }}
            />
            <text
              x={cx}
              y={padT + plotH + 15}
              textAnchor="middle"
              fontSize="10"
              fontFamily="IBM Plex Mono, monospace"
              fill="#4a4a3f"
            >
              {m.label}
            </text>
          </g>
        );
      })}

      <polyline points={netPoints} fill="none" stroke="#14213d" strokeWidth="1.6" strokeDasharray="4 3" />
      {months.map((m, i) => {
        const x = padL + step * i + step / 2;
        const y = padT + plotH / 2 - ((m.income - m.expense) / netMax) * (plotH / 2 - 8);
        return <circle key={"d" + i} cx={x} cy={y} r={2.6} fill="#14213d" />;
      })}

      <g transform={`translate(${padL}, ${H - 14})`}>
        <rect x={0} y={-9} width={10} height={10} rx={2} fill="#0F766E" />
        <text x={15} y={0} fontSize="11" fill="#4a4a3f">
          Income
        </text>
        <rect x={72} y={-9} width={10} height={10} rx={2} fill="#B45309" />
        <text x={87} y={0} fontSize="11" fill="#4a4a3f">
          Kharch
        </text>
        <line x1={150} x2={170} y1={-4} y2={-4} stroke="#14213d" strokeWidth="1.6" strokeDasharray="4 3" />
        <text x={175} y={0} fontSize="11" fill="#4a4a3f">
          Net (bachat)
        </text>
      </g>
    </svg>
  );
}

export function Sparkline({ points, color = "#0F766E" }: { points: number[]; color?: string }) {
  const W = 120;
  const H = 30;
  const max = Math.max(1, ...points);
  const step = points.length > 1 ? W / (points.length - 1) : W;
  const path = points
    .map((p, i) => `${i === 0 ? "M" : "L"} ${i * step} ${H - (p / max) * (H - 4) - 2}`)
    .join(" ");
  return (
    <svg viewBox={`0 0 ${W} ${H}`} className="h-[30px] w-[120px]" aria-hidden="true">
      <path d={path} fill="none" stroke={color} strokeWidth="2" strokeLinejoin="round" strokeLinecap="round" />
      <path d={`${path} L ${W} ${H} L 0 ${H} Z`} fill={alpha(color, 0.12)} stroke="none" />
    </svg>
  );
}
