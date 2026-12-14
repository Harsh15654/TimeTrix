import { NavLink } from 'react-router-dom';

export const NAV_ITEMS = [
  { to: '/', label: 'Dashboard', icon: '◫', end: true },
  { to: '/faculty', label: 'Faculty', icon: '♙' },
  { to: '/programs-classes', label: 'Programs & Classes', icon: '▤' },
  { to: '/subjects', label: 'Subjects', icon: '▧' },
  { to: '/classrooms', label: 'Classrooms', icon: '⌂' },
  { to: '/time-slots', label: 'Time Slots', icon: '◷' },
  { to: '/availability', label: 'Faculty Availability', icon: '✓' },
  { to: '/teaching-assignments', label: 'Teaching Assignments', icon: '✎' },
  { to: '/generate', label: 'Generate Timetable', icon: '✳' },
  { to: '/timetable', label: 'View Timetable', icon: '▦' },
  { to: '/conflicts', label: 'Conflict Report', icon: '⚑' },
];

export default function Sidebar({ onNavigate }) {
  return (
    <aside className="flex h-full w-64 flex-col border-r border-white/10 bg-[#172B45] text-[#E9EFEF]">
      <div className="border-b border-white/10 px-6 py-7">
        <div className="mb-5 flex h-11 w-11 items-center justify-center rounded-xl bg-[#438C83] text-xl font-bold text-white shadow-lg shadow-black/10">
          T
        </div>
        <p className="text-lg font-bold tracking-tight text-white">
          TimeTrix
        </p>
        <p className="mt-1 text-[11px] font-medium uppercase tracking-[0.18em] text-[#A8BBB9]">
          Academic Management System
        </p>
      </div>

      <div className="px-5 pb-2 pt-7 text-[10px] font-bold uppercase tracking-[0.2em] text-[#91A6B1]">
        Workspace
      </div>

      <nav className="flex-1 space-y-1 overflow-y-auto px-3 pb-5">
        {NAV_ITEMS.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.end}
            onClick={onNavigate}
            className={({ isActive }) =>
              `group flex items-center gap-3 rounded-xl px-3 py-3 text-[13px] font-medium transition-all duration-200 ${
                isActive
                  ? 'bg-[#438C83] text-white shadow-md shadow-black/10'
                  : 'text-[#C1CFD2] hover:bg-white/10 hover:text-white'
              }`
            }
          >
            <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-white/5 text-base">
              {item.icon}
            </span>
            <span>{item.label}</span>
          </NavLink>
        ))}
      </nav>

      <div className="border-t border-white/10 p-4">
        <div className="rounded-xl bg-white/5 p-3">
          <p className="text-xs font-semibold text-white">TimeTrix Workspace</p>
          <p className="mt-1 text-[10px] text-[#A8BBB9]">
            Academic scheduling platform
          </p>
        </div>
      </div>
    </aside>
  );
}
