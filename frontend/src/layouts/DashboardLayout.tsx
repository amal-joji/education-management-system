import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  BarChart3,
  Bell,
  Building2,
  CalendarCheck2,
  ChevronDown,
  FileDown,
  GraduationCap,
  LayoutDashboard,
  LogOut,
  Menu,
  Settings,
  TrendingUp,
  UserCheck,
  Users,
  WifiOff,
  X,
} from 'lucide-react';
import { VisionsLogo } from '../assets/VisionsLogo';
import { roleHomePath, useAuth } from '../context/AuthContext';
import { useOnlineStatus } from '../hooks/useOnlineStatus';
import { emsApi } from '../services/emsApi';
import { formatDateTime } from '../utils/formatters';
import { Role } from '../utils/types';
import { StatusBadge } from '../components/StatusBadge';

interface NavItem {
  to: string;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
  roles: Role[];
}

const NAV_ITEMS: NavItem[] = [
  { to: '/admin', label: 'Dashboard', icon: LayoutDashboard, roles: ['ADMIN'] },
  { to: '/volunteer', label: 'Dashboard', icon: LayoutDashboard, roles: ['VOLUNTEER'] },
  { to: '/student', label: 'My Dashboard', icon: LayoutDashboard, roles: ['STUDENT'] },
  { to: '/students', label: 'Students', icon: GraduationCap, roles: ['ADMIN', 'VOLUNTEER'] },
  { to: '/attendance', label: 'Attendance', icon: CalendarCheck2, roles: ['ADMIN', 'VOLUNTEER', 'STUDENT'] },
  { to: '/progress', label: 'Progress', icon: TrendingUp, roles: ['ADMIN', 'VOLUNTEER', 'STUDENT'] },
  { to: '/volunteers', label: 'Volunteers', icon: UserCheck, roles: ['ADMIN'] },
  { to: '/centres', label: 'Centres & Classes', icon: Building2, roles: ['ADMIN', 'VOLUNTEER'] },
  { to: '/analytics', label: 'Analytics', icon: BarChart3, roles: ['ADMIN', 'VOLUNTEER'] },
  { to: '/reports', label: 'Reports & CSV', icon: FileDown, roles: ['ADMIN', 'VOLUNTEER'] },
  { to: '/settings', label: 'Settings', icon: Settings, roles: ['ADMIN', 'VOLUNTEER', 'STUDENT'] },
];

export const DashboardLayout: React.FC = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const isOnline = useOnlineStatus();

  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);

  const { data: notifPage } = useQuery({
    queryKey: ['notifications'],
    queryFn: () => emsApi.listNotifications(0, 10),
    enabled: Boolean(user),
    staleTime: 60_000,
  });

  const markReadMutation = useMutation({
    mutationFn: (id: string) => emsApi.markNotificationRead(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  });

  const markAllMutation = useMutation({
    mutationFn: () => emsApi.markAllNotificationsRead(),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  });

  if (!user) return null;

  const visibleNav = NAV_ITEMS.filter((item) => item.roles.includes(user.role));
  const notifications = notifPage?.content || [];
  const unreadCount = notifications.filter((n) => !n.read).length;

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const navLinks = (
    <nav className="mt-6 space-y-1 px-3" aria-label="Primary navigation">
      {visibleNav.map((item) => {
        const Icon = item.icon;
        return (
          <NavLink
            key={item.to}
            to={item.to}
            onClick={() => setSidebarOpen(false)}
            className={({ isActive }) =>
              `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors ${
                isActive
                  ? 'bg-navy-800 text-white shadow-sm'
                  : 'text-slate-600 hover:bg-slate-100 hover:text-navy-900'
              }`
            }
          >
            <Icon className="h-4 w-4 shrink-0" />
            <span>{item.label}</span>
          </NavLink>
        );
      })}
      {user.role === 'STUDENT' && user.profileId && (
        <NavLink
          to={`/students/${user.profileId}`}
          onClick={() => setSidebarOpen(false)}
          className={({ isActive }) =>
            `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors ${
              isActive
                ? 'bg-navy-800 text-white shadow-sm'
                : 'text-slate-600 hover:bg-slate-100 hover:text-navy-900'
            }`
          }
        >
          <Users className="h-4 w-4 shrink-0" />
          <span>My Profile</span>
        </NavLink>
      )}
    </nav>
  );

  return (
    <div className="min-h-screen bg-slate-50 flex">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:flex lg:w-64 lg:flex-col lg:fixed lg:inset-y-0 bg-white border-r border-slate-200/80">
        <div className="flex h-16 items-center px-5 border-b border-slate-100">
          <button type="button" onClick={() => navigate(roleHomePath(user.role))}>
            <VisionsLogo />
          </button>
        </div>
        <div className="flex-1 overflow-y-auto pb-6">{navLinks}</div>
        <div className="border-t border-slate-100 p-4">
          <div className="rounded-xl bg-slate-50 p-3 border border-slate-200/60">
            <p className="text-xs font-semibold text-navy-900 truncate">Visions Global Empowerment</p>
            <p className="mt-0.5 text-[11px] text-slate-500">After-School Learning Network</p>
          </div>
        </div>
      </aside>

      {/* Mobile Sidebar Drawer */}
      {sidebarOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div className="fixed inset-0 bg-navy-900/40" onClick={() => setSidebarOpen(false)} />
          <aside className="relative z-10 w-68 max-w-[80vw] bg-white h-full flex flex-col shadow-elevated">
            <div className="flex h-16 items-center justify-between px-5 border-b border-slate-100">
              <VisionsLogo />
              <button
                type="button"
                onClick={() => setSidebarOpen(false)}
                className="p-1.5 rounded-lg text-slate-500 hover:bg-slate-100"
                aria-label="Close menu"
              >
                <X className="h-5 w-5" />
              </button>
            </div>
            <div className="flex-1 overflow-y-auto pb-6">{navLinks}</div>
          </aside>
        </div>
      )}

      {/* Main Content Shell */}
      <div className="flex-1 lg:pl-64 flex flex-col min-w-0">
        {!isOnline && (
          <div className="bg-amber-50 border-b border-amber-200 px-4 py-2 text-xs text-amber-800 flex items-center justify-center gap-2">
            <WifiOff className="h-3.5 w-3.5" />
            <span>You appear to be offline. Cached views remain visible; changes require an active connection.</span>
          </div>
        )}

        {/* Top Bar */}
        <header className="sticky top-0 z-30 h-16 bg-white/95 backdrop-blur border-b border-slate-200/80 px-4 sm:px-6 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden rounded-lg p-2 text-slate-600 hover:bg-slate-100"
              aria-label="Open navigation menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="hidden sm:flex items-center gap-2">
              <span className="text-xs font-medium text-slate-400">Workspace</span>
              <span className="text-slate-300">/</span>
              <StatusBadge value={user.role} />
            </div>
          </div>

          <div className="flex items-center gap-3">
            {/* Notifications */}
            <div className="relative">
              <button
                type="button"
                onClick={() => {
                  setNotifOpen((v) => !v);
                  setProfileOpen(false);
                }}
                className="relative rounded-lg p-2 text-slate-600 hover:bg-slate-100"
                aria-label="Notifications"
              >
                <Bell className="h-5 w-5" />
                {unreadCount > 0 && (
                  <span className="absolute right-1.5 top-1.5 flex h-4 min-w-[16px] items-center justify-center rounded-full bg-teal-600 px-1 text-[10px] font-bold text-white">
                    {unreadCount}
                  </span>
                )}
              </button>

              {notifOpen && (
                <div className="absolute right-0 mt-2 w-80 max-w-[90vw] rounded-xl bg-white border border-slate-200 shadow-elevated z-40 overflow-hidden">
                  <div className="flex items-center justify-between px-4 py-3 border-b border-slate-100">
                    <span className="text-xs font-semibold uppercase tracking-wide text-navy-900">Notifications</span>
                    {unreadCount > 0 && (
                      <button
                        type="button"
                        onClick={() => markAllMutation.mutate()}
                        className="text-xs font-medium text-teal-700 hover:underline"
                      >
                        Mark all read
                      </button>
                    )}
                  </div>
                  <div className="max-h-72 overflow-y-auto divide-y divide-slate-100">
                    {notifications.length === 0 ? (
                      <p className="p-4 text-xs text-slate-500 text-center">No notifications yet.</p>
                    ) : (
                      notifications.map((n) => (
                        <button
                          key={n.id}
                          type="button"
                          onClick={() => !n.read && markReadMutation.mutate(n.id)}
                          className={`w-full text-left px-4 py-3 hover:bg-slate-50 transition-colors ${
                            n.read ? 'opacity-70' : 'bg-teal-50/40'
                          }`}
                        >
                          <div className="flex items-center justify-between gap-2">
                            <span className="text-xs font-semibold text-navy-900">{n.title}</span>
                            {!n.read && <span className="h-2 w-2 rounded-full bg-teal-600 shrink-0" />}
                          </div>
                          <p className="mt-0.5 text-xs text-slate-600 line-clamp-2">{n.message}</p>
                          <p className="mt-1 text-[11px] text-slate-400">{formatDateTime(n.createdAt)}</p>
                        </button>
                      ))
                    )}
                  </div>
                </div>
              )}
            </div>

            {/* Profile Dropdown */}
            <div className="relative">
              <button
                type="button"
                onClick={() => {
                  setProfileOpen((v) => !v);
                  setNotifOpen(false);
                }}
                className="flex items-center gap-2.5 rounded-lg border border-slate-200/80 bg-white px-2.5 py-1.5 hover:bg-slate-50"
              >
                <div className="flex h-7 w-7 items-center justify-center rounded-full bg-navy-800 text-xs font-semibold text-white">
                  {user.fullName.charAt(0).toUpperCase()}
                </div>
                <div className="hidden sm:block text-left">
                  <div className="text-xs font-semibold text-navy-900 leading-tight">{user.fullName}</div>
                  <div className="text-[11px] text-slate-500 leading-tight">{user.email}</div>
                </div>
                <ChevronDown className="h-4 w-4 text-slate-400" />
              </button>

              {profileOpen && (
                <div className="absolute right-0 mt-2 w-56 rounded-xl bg-white border border-slate-200 shadow-elevated z-40 py-1.5">
                  <div className="px-4 py-2 border-b border-slate-100 sm:hidden">
                    <p className="text-xs font-semibold text-navy-900">{user.fullName}</p>
                    <p className="text-[11px] text-slate-500 truncate">{user.email}</p>
                  </div>
                  <button
                    type="button"
                    onClick={() => {
                      setProfileOpen(false);
                      navigate('/settings');
                    }}
                    className="w-full flex items-center gap-2.5 px-4 py-2 text-sm text-slate-700 hover:bg-slate-50"
                  >
                    <Settings className="h-4 w-4 text-slate-400" />
                    Account Settings
                  </button>
                  <button
                    type="button"
                    onClick={handleLogout}
                    className="w-full flex items-center gap-2.5 px-4 py-2 text-sm text-rose-600 hover:bg-rose-50"
                  >
                    <LogOut className="h-4 w-4" />
                    Sign out
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
