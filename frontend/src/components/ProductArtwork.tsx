interface ProductArtworkProps {
  categorySlug: string;
  sku: string;
  name: string;
  imageUrl?: string;
  className?: string;
}

const PALETTES: Record<string, { bg: string; accent: string; secondary: string; ink: string }> = {
  'desk-workspace': { bg: '#F2EFEA', accent: '#0F766E', secondary: '#C9B9A6', ink: '#1E293B' },
  'audio-studio': { bg: '#EEF2F6', accent: '#1D4ED8', secondary: '#94A3B8', ink: '#0F172A' },
  'lighting-power': { bg: '#F7F3EA', accent: '#B45309', secondary: '#D6CFC2', ink: '#1E293B' },
  'carry-travel': { bg: '#EDF3F1', accent: '#115E59', secondary: '#8FA8A2', ink: '#0F172A' },
  'brew-kitchen': { bg: '#F5EFEA', accent: '#9A3412', secondary: '#CBB8AA', ink: '#1C1917' },
};

function hashCode(value: string): number {
  let hash = 0;
  for (let i = 0; i < value.length; i++) {
    hash = (hash << 5) - hash + value.charCodeAt(i);
    hash |= 0;
  }
  return Math.abs(hash);
}

/**
 * Displays an uploaded/external image URL when provided, otherwise renders
 * original geometric studio artwork keyed by product category and SKU.
 */
export function ProductArtwork({ categorySlug, sku, name, imageUrl, className = '' }: ProductArtworkProps) {
  if (imageUrl) {
    return (
      <img
        src={imageUrl}
        alt={name}
        className={`h-full w-full object-cover ${className}`}
        loading="lazy"
      />
    );
  }

  const palette = PALETTES[categorySlug] ?? {
    bg: '#F1F5F9',
    accent: '#0F766E',
    secondary: '#CBD5E1',
    ink: '#0F172A',
  };
  const variant = hashCode(sku) % 3;

  return (
    <div
      className={`relative flex h-full w-full items-center justify-center overflow-hidden ${className}`}
      style={{ backgroundColor: palette.bg }}
      aria-label={`${name} studio illustration`}
    >
      <svg viewBox="0 0 320 240" className="h-full w-full" fill="none">
        {/* Subtle studio grid */}
        <path
          d="M0 192 H320 M64 0 V240 M256 0 V240"
          stroke={palette.secondary}
          strokeOpacity="0.28"
          strokeWidth="1"
        />
        <ellipse cx="160" cy="196" rx="84" ry="12" fill={palette.ink} fillOpacity="0.08" />

        {categorySlug === 'desk-workspace' && (
          <>
            {variant === 0 && (
              <g>
                <rect x="64" y="108" width="192" height="16" rx="4" fill={palette.ink} />
                <rect x="82" y="124" width="14" height="62" rx="2" fill={palette.secondary} />
                <rect x="224" y="124" width="14" height="62" rx="2" fill={palette.secondary} />
                <rect x="112" y="84" width="96" height="24" rx="4" fill={palette.accent} />
                <line x1="128" y1="96" x2="192" y2="96" stroke="#FFFFFF" strokeWidth="3" strokeLinecap="round" />
              </g>
            )}
            {variant === 1 && (
              <g>
                <path d="M90 184 L214 184 L228 168 L108 168 Z" fill={palette.secondary} />
                <path d="M112 168 L168 86 L204 86 L154 168 Z" fill={palette.ink} />
                <rect x="96" y="72" width="124" height="14" rx="4" fill={palette.accent} />
              </g>
            )}
            {variant === 2 && (
              <g>
                <rect x="54" y="96" width="212" height="86" rx="10" fill={palette.ink} />
                <rect x="74" y="114" width="124" height="50" rx="6" fill={palette.secondary} fillOpacity="0.55" />
                <rect x="212" y="114" width="34" height="50" rx="6" fill={palette.accent} />
              </g>
            )}
          </>
        )}

        {categorySlug === 'audio-studio' && (
          <>
            {variant === 0 && (
              <g>
                <path d="M94 140 C94 78 226 78 226 140" stroke={palette.ink} strokeWidth="14" strokeLinecap="round" />
                <rect x="82" y="126" width="28" height="56" rx="12" fill={palette.accent} />
                <rect x="210" y="126" width="28" height="56" rx="12" fill={palette.accent} />
                <circle cx="160" cy="144" r="22" stroke={palette.secondary} strokeWidth="3" strokeDasharray="4 6" />
              </g>
            )}
            {variant === 1 && (
              <g>
                <rect x="134" y="56" width="52" height="88" rx="26" fill={palette.ink} />
                <line x1="146" y1="82" x2="174" y2="82" stroke={palette.secondary} strokeWidth="3" strokeLinecap="round" />
                <line x1="146" y1="98" x2="174" y2="98" stroke={palette.secondary} strokeWidth="3" strokeLinecap="round" />
                <circle cx="160" cy="122" r="6" fill={palette.accent} />
                <path d="M122 118 C122 162 198 162 198 118" stroke={palette.secondary} strokeWidth="6" strokeLinecap="round" />
                <rect x="155" y="152" width="10" height="28" fill={palette.ink} />
                <rect x="122" y="176" width="76" height="12" rx="6" fill={palette.accent} />
              </g>
            )}
            {variant === 2 && (
              <g>
                <rect x="108" y="100" width="104" height="84" rx="28" fill={palette.ink} />
                <line x1="112" y1="138" x2="208" y2="138" stroke={palette.secondary} strokeWidth="3" />
                <circle cx="160" cy="160" r="5" fill={palette.accent} />
                <circle cx="142" cy="78" r="14" fill={palette.accent} />
                <circle cx="178" cy="78" r="14" fill={palette.secondary} />
              </g>
            )}
          </>
        )}

        {categorySlug === 'lighting-power' && (
          <>
            {variant === 0 && (
              <g>
                <rect x="108" y="176" width="104" height="14" rx="7" fill={palette.ink} />
                <path d="M132 176 L154 78 L216 96" stroke={palette.ink} strokeWidth="10" strokeLinecap="round" strokeLinejoin="round" />
                <circle cx="216" cy="96" r="18" fill={palette.accent} />
                <path d="M198 114 L182 152 M218 116 L222 156" stroke={palette.accent} strokeWidth="3" strokeOpacity="0.45" strokeLinecap="round" />
              </g>
            )}
            {variant === 1 && (
              <g>
                <rect x="98" y="90" width="124" height="88" rx="16" fill={palette.ink} />
                <rect x="120" y="118" width="22" height="10" rx="5" fill={palette.accent} />
                <rect x="152" y="118" width="22" height="10" rx="5" fill={palette.secondary} />
                <rect x="184" y="118" width="18" height="10" rx="5" fill={palette.secondary} />
                <circle cx="131" cy="152" r="5" fill={palette.accent} />
              </g>
            )}
            {variant === 2 && (
              <g>
                <path d="M74 148 C108 66 212 198 246 106" stroke={palette.ink} strokeWidth="11" strokeLinecap="round" />
                <rect x="60" y="140" width="26" height="18" rx="4" fill={palette.accent} />
                <rect x="234" y="96" width="26" height="18" rx="4" fill={palette.accent} />
              </g>
            )}
          </>
        )}

        {categorySlug === 'carry-travel' && (
          <>
            {variant === 0 && (
              <g>
                <rect x="108" y="68" width="104" height="122" rx="22" fill={palette.ink} />
                <path d="M138 68 C138 46 182 46 182 68" stroke={palette.ink} strokeWidth="8" />
                <rect x="124" y="122" width="72" height="48" rx="10" fill={palette.accent} />
                <line x1="124" y1="100" x2="196" y2="100" stroke={palette.secondary} strokeWidth="4" strokeLinecap="round" />
              </g>
            )}
            {variant === 1 && (
              <g>
                <rect x="76" y="88" width="168" height="96" rx="14" fill={palette.ink} />
                <line x1="76" y1="126" x2="244" y2="126" stroke={palette.accent} strokeWidth="6" />
                <rect x="148" y="114" width="24" height="24" rx="5" fill={palette.secondary} />
              </g>
            )}
            {variant === 2 && (
              <g>
                <rect x="132" y="68" width="56" height="122" rx="18" fill={palette.ink} />
                <rect x="138" y="48" width="44" height="24" rx="8" fill={palette.accent} />
                <rect x="132" y="112" width="56" height="34" fill={palette.secondary} fillOpacity="0.45" />
              </g>
            )}
          </>
        )}

        {categorySlug === 'brew-kitchen' && (
          <>
            {variant === 0 && (
              <g>
                <rect x="108" y="176" width="104" height="14" rx="4" fill={palette.secondary} />
                <path d="M122 106 L196 106 L186 176 L132 176 Z" fill={palette.ink} />
                <rect x="138" y="86" width="42" height="20" rx="6" fill={palette.accent} />
                <path d="M124 150 C96 144 92 92 78 88" stroke={palette.ink} strokeWidth="7" strokeLinecap="round" />
                <path d="M192 116 C222 116 222 162 190 162" stroke={palette.ink} strokeWidth="7" strokeLinecap="round" />
              </g>
            )}
            {variant !== 0 && (
              <g>
                <path d="M114 70 L206 70 L176 122 L144 122 Z" fill={palette.accent} />
                <path d="M122 122 L198 122 L208 186 L112 186 Z" fill={palette.ink} />
                <ellipse cx="160" cy="156" rx="28" ry="6" fill={palette.secondary} fillOpacity="0.55" />
              </g>
            )}
          </>
        )}

        {!PALETTES[categorySlug] && (
          <g>
            <rect x="112" y="84" width="96" height="96" rx="18" fill={palette.ink} />
            <circle cx="160" cy="132" r="24" fill={palette.accent} />
          </g>
        )}
      </svg>

      <span className="absolute bottom-2.5 left-3 font-mono text-[10px] font-medium tracking-wider text-slate-500/80">
        {sku}
      </span>
    </div>
  );
}
