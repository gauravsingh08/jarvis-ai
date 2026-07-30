/** Edge tab to slide a left panel open/closed. */
export default function PanelEdgeToggle({
  open,
  onToggle,
  panelWidth = 240,
  labelOpen = 'Close panel',
  labelClosed = 'Open panel',
  position = 'fixed',
  top = '50%',
  className = '',
}) {
  return (
    <button
      type="button"
      onClick={onToggle}
      aria-label={open ? labelOpen : labelClosed}
      title={open ? labelOpen : labelClosed}
      className={`${position} z-[60] flex h-12 w-5 -translate-y-1/2 items-center justify-center rounded-r-md border border-l-0 border-[var(--border)] bg-[var(--surface)] text-[var(--text-muted)] shadow-sm transition-[left,colors] duration-200 hover:bg-[var(--bg)] hover:text-[var(--text)] ${className}`}
      style={{ left: open ? panelWidth : 0, top }}
    >
      <svg
        xmlns="http://www.w3.org/2000/svg"
        viewBox="0 0 20 20"
        fill="currentColor"
        className={`h-3.5 w-3.5 transition-transform ${open ? '' : 'rotate-180'}`}
      >
        <path fillRule="evenodd" d="M12.79 5.23a.75.75 0 01-.02 1.06L8.832 10l3.938 3.71a.75.75 0 11-1.04 1.08l-4.5-4.25a.75.75 0 010-1.08l4.5-4.25a.75.75 0 011.06.02z" clipRule="evenodd" />
      </svg>
    </button>
  );
}
