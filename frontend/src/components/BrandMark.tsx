export function BrandMark({ dark = false }: { dark?: boolean }) {
  return (
    <span className="inline-flex items-center gap-2.5">
      <svg viewBox="0 0 28 28" className="h-7 w-7 shrink-0" fill="none" aria-hidden="true">
        <rect width="28" height="28" rx="8" fill={dark ? '#0D9488' : '#0F766E'} />
        <path
          d="M8.5 7.5 V20.5 M8.5 14 L19 7.5 M12.8 11.4 L19.5 20.5"
          stroke="#FFFFFF"
          strokeWidth="2.4"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
      <span className={`text-[17px] font-bold tracking-tight ${dark ? 'text-white' : 'text-ink'}`}>
        kestrel<span className={dark ? 'text-teal-300' : 'text-brand-700'}>.</span>
      </span>
    </span>
  );
}
