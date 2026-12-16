import { useState } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import Sidebar, { NAV_ITEMS } from '../components/Sidebar.jsx';

export default function MainLayout() {
  const [menuOpen, setMenuOpen] = useState(false);
  const location = useLocation();

  const currentPage =
    NAV_ITEMS.find((item) =>
      item.end
        ? location.pathname === item.to
        : location.pathname.startsWith(item.to)
    )?.label ?? 'Dashboard';

  return (
    <div className="min-h-screen bg-[#F5F2EA]">
      <div className="fixed inset-y-0 left-0 z-30 hidden w-[280px] md:block">
        <Sidebar />
      </div>

      {menuOpen && (
        <div className="fixed inset-0 z-50 md:hidden">
          <button
            type="button"
            aria-label="Close navigation"
            className="absolute inset-0 bg-[#101D2B]/60 backdrop-blur-sm"
            onClick={() => setMenuOpen(false)}
          />
          <div className="absolute inset-y-0 left-0 w-[280px] shadow-2xl">
            <Sidebar onNavigate={() => setMenuOpen(false)} />
          </div>
        </div>
      )}

      <div className="min-h-screen md:ml-[280px]">
        <header className="sticky top-0 z-20 flex h-[72px] items-center justify-between border-b border-[#E7E2D7] bg-[#F9F7F1]/95 px-5 backdrop-blur-md md:px-9">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMenuOpen(true)}
              className="rounded-lg border border-[#DCD8CE] px-3 py-2 text-sm text-[#172B45] md:hidden"
            >
              ☰
            </button>

            <div>
              <p className="text-[10px] font-semibold uppercase tracking-[0.18em] text-[#438C83]">
                TimeTrix / Workspace
              </p>
              <h2 className="mt-0.5 text-sm font-bold text-[#172B45]">
                {currentPage}
              </h2>
            </div>
          </div>

          <div className="hidden items-center gap-3 sm:flex">
            <span className="h-2 w-2 rounded-full bg-[#438C83]" />
            <span className="text-xs font-medium text-[#657783]">
              Academic Management System
            </span>
            <div className="flex h-9 w-9 items-center justify-center rounded-full bg-[#DCE9E3] text-xs font-bold text-[#285D57]">
              TT
            </div>
          </div>
        </header>

        <main className="mx-auto w-full max-w-[1600px] p-5 md:p-9">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
