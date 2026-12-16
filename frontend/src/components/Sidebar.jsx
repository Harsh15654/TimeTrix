import { NavLink } from 'react-router-dom';

const NAV_GROUPS = [
  {
    label: 'Workspace',
    items: [
      { to: '/', label: 'Overview', icon: 'grid', end: true },
    ],
  },
  {
    label: 'Academic records',
    items: [
      { to: '/faculty', label: 'Faculty', icon: 'users' },
      { to: '/programs-classes', label: 'Programs & Classes', icon: 'layers' },
      { to: '/subjects', label: 'Subjects', icon: 'book' },
      { to: '/classrooms', label: 'Classrooms & Labs', icon: 'building' },
    ],
  },
  {
    label: 'Timetable operations',
    items: [
      { to: '/time-slots', label: 'Time Slots', icon: 'clock' },
      { to: '/availability', label: 'Faculty Availability', icon: 'calendar' },
      { to: '/teaching-assignments', label: 'Teaching Assignments', icon: 'clipboard' },
      { to: '/generate', label: 'Generate Timetable', icon: 'spark' },
      { to: '/timetable', label: 'View Timetable', icon: 'calendar-days' },
      { to: '/conflicts', label: 'Conflict Report', icon: 'alert' },
    ],
  },
];

// Keep this flat export: MainLayout uses it to resolve the current page title.
export const NAV_ITEMS = NAV_GROUPS.flatMap((group) => group.items);

function Icon({ name, size = 18 }) {
  const common = {
    width: size, height: size, viewBox: '0 0 24 24',
    fill: 'none', stroke: 'currentColor', strokeWidth: 1.7,
    strokeLinecap: 'round', strokeLinejoin: 'round',
    'aria-hidden': true,
  };
  const paths = {
    grid: <><rect x="3.5" y="3.5" width="7" height="7" rx="1.5"/><rect x="13.5" y="3.5" width="7" height="7" rx="1.5"/><rect x="3.5" y="13.5" width="7" height="7" rx="1.5"/><rect x="13.5" y="13.5" width="7" height="7" rx="1.5"/></>,
    users: <><path d="M16 20v-1.5a3.5 3.5 0 0 0-3.5-3.5h-5A3.5 3.5 0 0 0 4 18.5V20"/><circle cx="10" cy="7.5" r="3.5"/><path d="M17 4.5a3.5 3.5 0 0 1 0 6.8M20 20v-1.5a3.5 3.5 0 0 0-2.5-3.35"/></>,
    layers: <><rect x="3.5" y="4" width="17" height="6" rx="1.5"/><rect x="3.5" y="14" width="17" height="6" rx="1.5"/><path d="M7 7h.01M7 17h.01"/></>,
    book: <><path d="M5 4.5A2.5 2.5 0 0 1 7.5 2H20v18H7.5A2.5 2.5 0 0 0 5 22z"/><path d="M5 4.5v15A2.5 2.5 0 0 1 7.5 17H20"/></>,
    building: <><rect x="4" y="3" width="16" height="18" rx="1.5"/><path d="M8 7h2m4 0h2M8 11h2m4 0h2M9 21v-5h6v5"/></>,
    clock: <><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3.5 2"/></>,
    calendar: <><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M7 3v4m10-4v4M3 10h18m-13 4h3m-3 3h6"/></>,
    clipboard: <><rect x="5" y="4" width="14" height="17" rx="2"/><path d="M9 4.5h6V7H9zM8 11h8m-8 4h8m-8 3h5"/></>,
    spark: <><path d="m12 2 1.7 6.3L20 10l-6.3 1.7L12 18l-1.7-6.3L4 10l6.3-1.7z"/><path d="m19 16 .8 2.2L22 19l-2.2.8L19 22l-.8-2.2L16 19l2.2-.8z"/></>,
    'calendar-days': <><rect x="3" y="4" width="18" height="17" rx="2"/><path d="M7 2v4m10-4v4M3 9h18M7 13h2m4 0h2m-8 4h2m4 0h2"/></>,
    alert: <><path d="M12 3 2.8 19a1.4 1.4 0 0 0 1.2 2h16a1.4 1.4 0 0 0 1.2-2z"/><path d="M12 9v4m0 3h.01"/></>,
  };
  return <svg {...common}>{paths[name] || paths.grid}</svg>;
}

function BrandMark() {
  return (
    <div className="tt-brand-mark" aria-hidden="true">
      <svg viewBox="0 0 44 44" width="34" height="34" fill="none">
        <path d="M10 13h24M22 13v21M10 22h24M14 31h16" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round"/>
        <circle cx="33" cy="13" r="3.2" fill="#E6BD78"/>
        <circle cx="22" cy="22" r="2.4" fill="#E6BD78"/>
      </svg>
    </div>
  );
}

export default function Sidebar({ onNavigate }) {
  return (
    <aside className="tt-sidebar flex h-full w-64 flex-col text-[#EAF1F2]">
      <div className="px-5 pt-6 pb-5">
        <div className="flex items-center gap-3">
          <BrandMark />
          <div className="min-w-0">
            <p className="text-[21px] font-semibold tracking-[-0.045em] text-white">TimeTrix<span className="text-[#9CC9B9]">.</span></p>
            <p className="mt-0.5 text-[10px] font-semibold uppercase tracking-[0.19em] text-[#9FB4BE]">Academic scheduling</p>
          </div>
        </div>
        <div className="mt-5 flex items-center justify-between rounded-xl border border-white/[0.09] bg-white/[0.045] px-3 py-2.5">
          <span className="flex items-center gap-2 text-[12px] font-medium text-[#D7E2E4]"><span className="h-1.5 w-1.5 rounded-full bg-[#8EC8B3]"/>Workspace</span>
          <span className="text-[10px] tabular-nums text-[#8FA5B1]">2026–27</span>
        </div>
      </div>

      <nav aria-label="Main navigation" className="tt-sidebar-nav min-h-0 flex-1 overflow-y-auto border-t border-white/[0.08] px-3 py-5">
        {NAV_GROUPS.map((group) => (
          <section key={group.label} className="mb-5">
            <h2 className="mb-2.5 px-2.5 text-[11px] font-bold uppercase tracking-[0.2em] text-[#8299A8]">{group.label}</h2>
            <div className="space-y-1">
              {group.items.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.end}
                  onClick={onNavigate}
                  className={({ isActive }) => `tt-nav-link group flex min-h-11 items-center gap-3 rounded-lg px-2.5 py-2.5 text-[14px] font-medium transition-colors duration-150 ${isActive ? 'is-active' : 'text-[#B9C9D0] hover:bg-white/[0.055] hover:text-white'}`}
                >
                  <span className="tt-nav-icon flex h-7 w-7 shrink-0 items-center justify-center rounded-md"><Icon name={item.icon} size={18}/></span>
                  <span className="min-w-0 flex-1 leading-5">{item.label}</span>
                  <span className="tt-nav-indicator h-1.5 w-1.5 rounded-full opacity-0"/>
                </NavLink>
              ))}
            </div>
          </section>
        ))}
      </nav>

      <div className="border-t border-white/[0.08] p-3">
        <div className="flex items-center gap-3 rounded-xl border border-white/[0.08] bg-white/[0.045] p-3">
          <BrandMark />
          <div className="min-w-0">
            <p className="text-[12px] font-semibold text-white">TimeTrix Workspace</p>
            <p className="mt-0.5 text-[10px] text-[#9FB2BC]">Plan · Schedule · Coordinate</p>
          </div>
        </div>
      </div>
    </aside>
  );
}
