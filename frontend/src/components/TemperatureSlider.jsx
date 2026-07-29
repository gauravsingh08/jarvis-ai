export default function TemperatureSlider({ temperature, onChange, disabled }) {
  return (
    <label className="flex items-center gap-2 text-xs text-[var(--text-muted)]">
      <span className="hidden whitespace-nowrap sm:inline">
        Temperature: <span className="font-medium text-[var(--text)]">{temperature.toFixed(1)}</span>
      </span>
      <span className="whitespace-nowrap sm:hidden">{temperature.toFixed(1)}</span>
      <input
        type="range"
        min="0"
        max="2"
        step="0.1"
        value={temperature}
        disabled={disabled}
        onChange={(e) => onChange(parseFloat(e.target.value))}
        className="h-1.5 w-24 cursor-pointer appearance-none rounded-full bg-[var(--border)] accent-[var(--accent)] disabled:cursor-not-allowed disabled:opacity-50 sm:w-28"
        aria-label="Temperature"
      />
    </label>
  );
}
