import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { QueryClientProvider } from '@tanstack/react-query';
import { AppRoutes, createAppQueryClient } from '../App';
import { AuthProvider } from '../context/AuthContext';
import { emsApi } from '../services/emsApi';
import { USER_STORAGE_KEY, ACCESS_TOKEN_KEY } from '../services/apiClient';
import { Role } from '../utils/types';

vi.mock('../services/emsApi', () => ({
  emsApi: {
    login: vi.fn(),
    logout: vi.fn(),
    getMe: vi.fn(),
    listNotifications: vi.fn().mockResolvedValue({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 1, last: true }),
    markNotificationRead: vi.fn(),
    markAllNotificationsRead: vi.fn(),
    listCentres: vi.fn().mockResolvedValue({
      content: [{ id: 'c1', code: 'VGE-TN-01', name: 'Tiruvannamalai Hub', district: 'Tiruvannamalai', villageOrTown: 'Kilpennathur', state: 'Tamil Nadu', capacity: 60, active: true, studentCount: 1, classCount: 1, createdAt: '' }],
      page: 0, size: 50, totalElements: 1, totalPages: 1, last: true,
    }),
    listClasses: vi.fn().mockResolvedValue([
      { id: 'cls1', code: 'CLS-1', name: 'Grade 6 Batch', gradeLevel: 'Grade 6', centreId: 'c1', centreName: 'Tiruvannamalai Hub', subjects: ['Mathematics'], active: true, createdAt: '' },
    ]),
    listStudents: vi.fn().mockResolvedValue({
      content: [
        { id: 's1', studentCode: 'VGE-2026-0001', fullName: 'Divya Subramanian', centreId: 'c1', centreName: 'Tiruvannamalai Hub', classId: 'cls1', className: 'Grade 6 Batch', enrollmentStatus: 'ACTIVE', createdAt: '' },
      ],
      page: 0, size: 12, totalElements: 1, totalPages: 1, last: true,
    }),
    createStudent: vi.fn().mockResolvedValue({ id: 's2', studentCode: 'VGE-2026-0002', fullName: 'Arun K', centreId: 'c1', centreName: 'Tiruvannamalai Hub', classId: 'cls1', className: 'Grade 6 Batch', enrollmentStatus: 'ACTIVE', createdAt: '' }),
    listAttendance: vi.fn().mockResolvedValue({ content: [], page: 0, size: 30, totalElements: 0, totalPages: 1, last: true }),
    markBulkAttendance: vi.fn().mockResolvedValue([{ id: 'att1', studentId: 's1', status: 'PRESENT' }]),
    getMonthlyAttendanceSummary: vi.fn().mockResolvedValue({ year: 2026, month: 12, totalRecords: 10, presentCount: 9, lateCount: 0, absentCount: 1, attendancePercentage: 90 }),
    listProgress: vi.fn().mockResolvedValue({ content: [], page: 0, size: 15, totalElements: 0, totalPages: 1, last: true }),
    listAssessments: vi.fn().mockResolvedValue({ content: [], page: 0, size: 30, totalElements: 0, totalPages: 1, last: true }),
    recordProgress: vi.fn().mockResolvedValue({ id: 'p1', studentId: 's1', subject: 'Mathematics', assessmentTitle: 'Quiz 1', score: 90, maxScore: 100, percentage: 90, proficiencyLevel: 'ADVANCED', recordedDate: '2026-12-12' }),
    getDashboardAnalytics: vi.fn().mockResolvedValue({
      overview: { totalStudents: 16, activeStudents: 15, activeVolunteers: 3, educationCentres: 4, todayAttendancePercentage: 90, monthlyAttendancePercentage: 88.5, averageAcademicPercentage: 76.2 },
      attendanceTrends: [], centreAttendance: [], subjectPerformance: [], enrollmentTrends: [],
    }),
    listActivityLogs: vi.fn().mockResolvedValue({ content: [], page: 0, size: 8, totalElements: 0, totalPages: 1, last: true }),
    exportAttendanceCsv: vi.fn().mockResolvedValue(new Blob(['Date,Student\n2026-12-12,Divya'], { type: 'text/csv' })),
    exportStudentsCsv: vi.fn().mockResolvedValue(new Blob(['Code,Name\nVGE-1,Divya'], { type: 'text/csv' })),
    exportProgressCsv: vi.fn().mockResolvedValue(new Blob(['Subject,Score\nMath,90'], { type: 'text/csv' })),
  },
}));

function renderWithAuth(initialPath: string, userRole?: Role) {
  localStorage.clear();
  if (userRole) {
    const user = {
      id: 'u1',
      email: `${userRole.toLowerCase()}@visions-ems.org`,
      fullName: `Test ${userRole}`,
      role: userRole,
      active: true,
      profileId: userRole === 'STUDENT' ? 's1' : undefined,
    };
    localStorage.setItem(ACCESS_TOKEN_KEY, 'mock-jwt');
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(user));
    vi.mocked(emsApi.getMe).mockResolvedValue(user);
  }

  const qc = createAppQueryClient();
  return render(
    <QueryClientProvider client={qc}>
      <AuthProvider>
        <MemoryRouter initialEntries={[initialPath]}>
          <AppRoutes />
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

describe('Visions EMS Frontend Workflows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('validates empty login submission and displays error state', async () => {
    const user = userEvent.setup();
    renderWithAuth('/login');

    await user.click(screen.getByRole('button', { name: /sign in/i }));
    expect(await screen.findByRole('alert')).toHaveTextContent(/enter both your email address and password/i);
  });

  it('renders role-specific navigation for STUDENT vs ADMIN', async () => {
    renderWithAuth('/student', 'STUDENT');
    await waitFor(() => {
      expect(screen.getAllByText('My Dashboard').length).toBeGreaterThan(0);
    });
    expect(screen.queryByText('Volunteers')).not.toBeInTheDocument();
    expect(screen.queryByText('Reports & CSV')).not.toBeInTheDocument();
  });

  it('allows ADMIN to register a student and renders responsive table + mobile cards', async () => {
    const user = userEvent.setup();
    renderWithAuth('/students', 'ADMIN');

    await waitFor(() => expect(screen.getAllByText('Divya Subramanian').length).toBe(2));
    await user.click(await screen.findByRole('button', { name: /register student/i }));

    await user.type(screen.getByPlaceholderText(/ananya ramesh/i), 'Arun Kumar');
    const selects = screen.getAllByRole('combobox');
    await user.selectOptions(selects[3], 'c1');
    await user.selectOptions(selects[4], 'cls1');
    const dialog = screen.getByRole('dialog');
    await user.click(within(dialog).getByRole('button', { name: /^register student$/i }));

    await waitFor(() => expect(emsApi.createStudent).toHaveBeenCalledTimes(1));
  });

  it('allows VOLUNTEER to save bulk daily attendance', async () => {
    const user = userEvent.setup();
    renderWithAuth('/attendance', 'VOLUNTEER');

    await waitFor(() => expect(screen.getByText('Divya Subramanian')).toBeInTheDocument());
    await user.click(await screen.findByRole('button', { name: /save attendance/i }));

    await waitFor(() => expect(emsApi.markBulkAttendance).toHaveBeenCalledTimes(1));
    expect(await screen.findByText(/saved attendance for 1 students/i)).toBeInTheDocument();
  });

  it('allows VOLUNTEER to record academic progress & observation', async () => {
    const user = userEvent.setup();
    renderWithAuth('/progress', 'VOLUNTEER');

    await user.click(await screen.findByRole('button', { name: /record progress/i }));
    await user.type(screen.getByPlaceholderText(/unit 3 fractions quiz/i), 'Fractions Quiz');
    await user.click(screen.getByRole('button', { name: /save progress/i }));

    await waitFor(() => expect(emsApi.recordProgress).toHaveBeenCalledTimes(1));
  });

  it('triggers CSV export download on Reports page', async () => {
    const user = userEvent.setup();
    URL.createObjectURL = vi.fn(() => 'blob:mock');
    URL.revokeObjectURL = vi.fn();

    renderWithAuth('/reports', 'ADMIN');
    await user.click(await screen.findByRole('button', { name: /download attendance csv/i }));

    await waitFor(() => expect(emsApi.exportAttendanceCsv).toHaveBeenCalledTimes(1));
  });
});
