import React, { useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import { CheckCircle2, KeyRound, UserCog } from 'lucide-react';
import { ErrorBanner } from '../components/StateViews';
import { StatusBadge } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';
import { emsApi } from '../services/emsApi';
import { extractErrorMessage } from '../utils/formatters';

export const SettingsPage: React.FC = () => {
  const { user, updateUserLocal } = useAuth();

  const [fullName, setFullName] = useState(user?.fullName || '');
  const [phone, setPhone] = useState(user?.phone || '');
  const [preferredLanguage, setPreferredLanguage] = useState(user?.preferredLanguage || 'en');
  const [profileMsg, setProfileMsg] = useState<string | null>(null);
  const [profileErr, setProfileErr] = useState<string | null>(null);

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [passMsg, setPassMsg] = useState<string | null>(null);
  const [passErr, setPassErr] = useState<string | null>(null);

  const profileMutation = useMutation({
    mutationFn: () =>
      emsApi.updateSettings({
        fullName: fullName.trim(),
        phone: phone.trim() || undefined,
        preferredLanguage,
      }),
    onSuccess: (updated) => {
      updateUserLocal(updated);
      setProfileErr(null);
      setProfileMsg('Profile preferences updated.');
    },
    onError: (err) => {
      setProfileMsg(null);
      setProfileErr(extractErrorMessage(err));
    },
  });

  const passwordMutation = useMutation({
    mutationFn: () => emsApi.changePassword({ currentPassword, newPassword }),
    onSuccess: () => {
      setPassErr(null);
      setPassMsg('Password changed successfully.');
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
    },
    onError: (err) => {
      setPassMsg(null);
      setPassErr(extractErrorMessage(err));
    },
  });

  if (!user) return null;

  return (
    <div className="space-y-6 max-w-3xl">
      <div>
        <h1 className="text-xl font-bold text-navy-900">Account Settings</h1>
        <p className="text-sm text-slate-500">Manage your profile details, language preference, and security.</p>
      </div>

      <div className="card p-6 space-y-5">
        <div className="flex items-center justify-between border-b border-slate-100 pb-4">
          <div className="flex items-center gap-2.5">
            <UserCog className="h-5 w-5 text-teal-600" />
            <div>
              <h2 className="text-sm font-semibold text-navy-900">Profile Information</h2>
              <p className="text-xs text-slate-500">{user.email}</p>
            </div>
          </div>
          <StatusBadge value={user.role} />
        </div>

        {profileMsg && (
          <div className="rounded-lg bg-emerald-50 border border-emerald-200 px-3.5 py-2.5 text-sm text-emerald-800 flex items-center gap-2">
            <CheckCircle2 className="h-4 w-4 text-emerald-600" />
            <span>{profileMsg}</span>
          </div>
        )}
        {profileErr && <ErrorBanner message={profileErr} />}

        <form
          onSubmit={(e) => {
            e.preventDefault();
            profileMutation.mutate();
          }}
          className="grid grid-cols-1 gap-4 sm:grid-cols-2"
        >
          <div>
            <label className="label-text">Full Name</label>
            <input
              type="text"
              required
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              className="input-field"
            />
          </div>
          <div>
            <label className="label-text">Phone</label>
            <input
              type="text"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              className="input-field"
            />
          </div>
          <div>
            <label className="label-text">Preferred Language</label>
            <select
              value={preferredLanguage}
              onChange={(e) => setPreferredLanguage(e.target.value)}
              className="input-field"
            >
              <option value="en">English</option>
              <option value="ta">Tamil (தமிழ்)</option>
            </select>
          </div>
          <div className="sm:col-span-2 flex justify-end">
            <button type="submit" disabled={profileMutation.isPending} className="btn-primary">
              {profileMutation.isPending ? 'Saving...' : 'Save Preferences'}
            </button>
          </div>
        </form>
      </div>

      <div className="card p-6 space-y-5">
        <div className="flex items-center gap-2.5 border-b border-slate-100 pb-4">
          <KeyRound className="h-5 w-5 text-navy-800" />
          <div>
            <h2 className="text-sm font-semibold text-navy-900">Change Password</h2>
            <p className="text-xs text-slate-500">Use at least 8 characters with letters and numbers.</p>
          </div>
        </div>

        {passMsg && (
          <div className="rounded-lg bg-emerald-50 border border-emerald-200 px-3.5 py-2.5 text-sm text-emerald-800 flex items-center gap-2">
            <CheckCircle2 className="h-4 w-4 text-emerald-600" />
            <span>{passMsg}</span>
          </div>
        )}
        {passErr && <ErrorBanner message={passErr} />}

        <form
          onSubmit={(e) => {
            e.preventDefault();
            setPassErr(null);
            if (newPassword !== confirmPassword) {
              setPassErr('New password and confirmation do not match.');
              return;
            }
            passwordMutation.mutate();
          }}
          className="space-y-4 max-w-md"
        >
          <div>
            <label className="label-text">Current Password</label>
            <input
              type="password"
              required
              value={currentPassword}
              onChange={(e) => setCurrentPassword(e.target.value)}
              className="input-field"
            />
          </div>
          <div>
            <label className="label-text">New Password</label>
            <input
              type="password"
              required
              minLength={8}
              value={newPassword}
              onChange={(e) => setNewPassword(e.target.value)}
              className="input-field"
            />
          </div>
          <div>
            <label className="label-text">Confirm New Password</label>
            <input
              type="password"
              required
              minLength={8}
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              className="input-field"
            />
          </div>
          <button type="submit" disabled={passwordMutation.isPending} className="btn-teal">
            {passwordMutation.isPending ? 'Updating...' : 'Update Password'}
          </button>
        </form>
      </div>
    </div>
  );
};
