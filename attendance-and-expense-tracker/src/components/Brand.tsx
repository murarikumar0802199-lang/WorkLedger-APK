/** Hand-drawn FVP stamp mark: a ledger page, a check stamp and a coin. */
export function FvpMark({
  size = 40,
  className = "",
  ink = "#14213d",
  accent = "#d62828",
  paper = "#fffdf2",
}: {
  size?: number;
  className?: string;
  ink?: string;
  accent?: string;
  paper?: string;
}) {
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 64 64"
      fill="none"
      role="img"
      aria-label="FVP"
      className={className}
    >
      {/* register page with a folded corner */}
      <path
        d="M10 6 h30 l14 14 v38 a4 4 0 0 1 -4 4 H10 a4 4 0 0 1 -4 -4 V10 a4 4 0 0 1 4 -4 Z"
        fill={ink}
      />
      <path d="M40 6 l14 14 h-9 a5 5 0 0 1 -5 -5 Z" fill={paper} opacity="0.85" />
      {/* ruled lines */}
      <rect x="14" y="25" width="24" height="3.4" rx="1.7" fill={paper} opacity="0.9" />
      <rect x="14" y="32" width="18" height="3.4" rx="1.7" fill={paper} opacity="0.65" />
      <rect x="14" y="39" width="21" height="3.4" rx="1.7" fill={paper} opacity="0.45" />
      {/* check stamp */}
      <path
        d="M13.5 50.5 l6.8 6.8 L38.5 39.4"
        stroke={accent}
        strokeWidth="5.6"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      {/* coin with a rupee stroke */}
      <circle cx="47.5" cy="47.5" r="14" fill={accent} />
      <circle cx="47.5" cy="47.5" r="14" stroke={paper} strokeWidth="1.6" opacity="0.55" />
      <g stroke={paper} strokeWidth="2.1" strokeLinecap="round" strokeLinejoin="round" fill="none">
        <path d="M41.8 41.6 h11.2" />
        <path d="M41.8 46.1 h11.2" />
        <path d="M44.2 41.6 v5.1 a4.4 4.4 0 0 1 -4.4 4.4 h7.2" />
        <path d="M47.2 51.1 l4.6 4.6" />
      </g>
    </svg>
  );
}

/** Google "G" for the Gmail sign-in button (four-colour, standard geometry). */
export function GoogleG({ size = 20, className = "" }: { size?: number; className?: string }) {
  return (
    <svg width={size} height={size} viewBox="0 0 48 48" className={className} aria-hidden="true">
      <path
        fill="#4285F4"
        d="M45.12 24.5c0-1.56-.14-3.06-.4-4.5H24v8.51h11.84c-.51 2.75-2.06 5.08-4.39 6.64v5.52h7.11c4.16-3.83 6.56-9.47 6.56-16.17z"
      />
      <path
        fill="#34A853"
        d="M24 46c5.94 0 10.92-1.97 14.56-5.33l-7.11-5.52c-1.97 1.32-4.49 2.1-7.45 2.1-5.73 0-10.58-3.87-12.31-9.07H4.34v5.7A21.99 21.99 0 0 0 24 46z"
      />
      <path
        fill="#FBBC05"
        d="M11.69 28.18A13.2 13.2 0 0 1 11 24c0-1.45.25-2.86.69-4.18v-5.7H4.34A21.99 21.99 0 0 0 2 24c0 3.55.85 6.91 2.34 9.88l7.35-5.7z"
      />
      <path
        fill="#EA4335"
        d="M24 10.75c3.23 0 6.13 1.11 8.41 3.29l6.31-6.31C34.91 4.18 29.93 2 24 2 15.4 2 7.96 6.93 4.34 14.12l7.35 5.7c1.73-5.2 6.58-9.07 12.31-9.07z"
      />
    </svg>
  );
}
