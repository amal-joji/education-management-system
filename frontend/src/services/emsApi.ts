import { apiClient } from './apiClient';
import {
  ActivityLogItem,
  Assessment,
  AttendanceRecord,
  AttendanceStatus,
  AuthResponse,
  DashboardPayload,
  EducationCentre,
  EnrollmentStatus,
  LearningClass,
  MonthlyAttendanceSummary,
  NotificationItem,
  PagedResponse,
  ProficiencyLevel,
  Role,
  Student,
  StudentProgress,
  UserAccount,
  UserSummary,
  Volunteer,
  VolunteerStatus,
} from '../utils/types';

export const emsApi = {
  // Auth
  login: (email: string, password: string) =>
    apiClient.post<AuthResponse>('/auth/login', { email, password }).then((r) => r.data),
  logout: (refreshToken: string | null) =>
    apiClient.post('/auth/logout', { refreshToken }).then((r) => r.data),
  getMe: () => apiClient.get<UserSummary>('/auth/me').then((r) => r.data),
  updateSettings: (payload: { fullName: string; phone?: string; preferredLanguage?: string }) =>
    apiClient.put<UserSummary>('/auth/me/settings', payload).then((r) => r.data),
  changePassword: (payload: { currentPassword: string; newPassword: string }) =>
    apiClient.post('/auth/me/change-password', payload).then((r) => r.data),

  // Users
  listUsers: (params?: { q?: string; role?: Role | ''; page?: number; size?: number }) =>
    apiClient.get<PagedResponse<UserAccount>>('/users', { params }).then((r) => r.data),
  createUser: (payload: { email: string; password: string; fullName: string; phone?: string; role: Role }) =>
    apiClient.post<UserAccount>('/users', payload).then((r) => r.data),
  updateUserStatus: (id: string, active: boolean) =>
    apiClient.patch<UserAccount>(`/users/${id}/status`, { active }).then((r) => r.data),

  // Centres & Classes
  listCentres: (page = 0, size = 50) =>
    apiClient.get<PagedResponse<EducationCentre>>('/centres', { params: { page, size } }).then((r) => r.data),
  createCentre: (payload: Partial<EducationCentre>) =>
    apiClient.post<EducationCentre>('/centres', payload).then((r) => r.data),
  updateCentre: (id: string, payload: Partial<EducationCentre>) =>
    apiClient.put<EducationCentre>(`/centres/${id}`, payload).then((r) => r.data),
  deleteCentre: (id: string) => apiClient.delete(`/centres/${id}`),

  listClasses: (centreId?: string) =>
    apiClient.get<LearningClass[]>('/classes', { params: centreId ? { centreId } : {} }).then((r) => r.data),
  createClass: (payload: Partial<LearningClass>) =>
    apiClient.post<LearningClass>('/classes', payload).then((r) => r.data),
  updateClass: (id: string, payload: Partial<LearningClass>) =>
    apiClient.put<LearningClass>(`/classes/${id}`, payload).then((r) => r.data),

  // Volunteers
  listVolunteers: (params?: { q?: string; page?: number; size?: number }) =>
    apiClient.get<PagedResponse<Volunteer>>('/volunteers', { params }).then((r) => r.data),
  getMyVolunteerProfile: () => apiClient.get<Volunteer>('/volunteers/me').then((r) => r.data),
  createVolunteer: (payload: {
    fullName: string;
    email: string;
    password: string;
    phone?: string;
    assignedCentreIds: string[];
    assignedClassIds?: string[];
    subjects: string[];
    qualification?: string;
  }) => apiClient.post<Volunteer>('/volunteers', payload).then((r) => r.data),
  updateVolunteer: (
    id: string,
    payload: {
      fullName: string;
      phone?: string;
      assignedCentreIds: string[];
      assignedClassIds?: string[];
      subjects: string[];
      qualification?: string;
      status?: VolunteerStatus;
    }
  ) => apiClient.put<Volunteer>(`/volunteers/${id}`, payload).then((r) => r.data),

  // Students
  listStudents: (params?: {
    q?: string;
    centreId?: string;
    classId?: string;
    status?: EnrollmentStatus | '';
    page?: number;
    size?: number;
  }) => apiClient.get<PagedResponse<Student>>('/students', { params }).then((r) => r.data),
  getStudent: (id: string) => apiClient.get<Student>(`/students/${id}`).then((r) => r.data),
  getMyStudentProfile: () => apiClient.get<Student>('/students/me').then((r) => r.data),
  createStudent: (payload: Record<string, unknown>) =>
    apiClient.post<Student>('/students', payload).then((r) => r.data),
  updateStudent: (id: string, payload: Record<string, unknown>) =>
    apiClient.put<Student>(`/students/${id}`, payload).then((r) => r.data),

  // Attendance
  listAttendance: (params?: {
    date?: string;
    startDate?: string;
    endDate?: string;
    centreId?: string;
    classId?: string;
    studentId?: string;
    page?: number;
    size?: number;
  }) => apiClient.get<PagedResponse<AttendanceRecord>>('/attendance', { params }).then((r) => r.data),
  markBulkAttendance: (payload: {
    centreId: string;
    classId: string;
    date: string;
    records: { studentId: string; status: AttendanceStatus; remarks?: string }[];
  }) => apiClient.post<AttendanceRecord[]>('/attendance/bulk', payload).then((r) => r.data),
  updateAttendance: (id: string, payload: { status: AttendanceStatus; remarks?: string }) =>
    apiClient.put<AttendanceRecord>(`/attendance/${id}`, payload).then((r) => r.data),
  getMonthlyAttendanceSummary: (params: {
    year: number;
    month: number;
    centreId?: string;
    studentId?: string;
  }) => apiClient.get<MonthlyAttendanceSummary>('/attendance/summary/monthly', { params }).then((r) => r.data),

  // Assessments & Progress
  listAssessments: (params?: { centreId?: string; classId?: string; subject?: string; page?: number; size?: number }) =>
    apiClient.get<PagedResponse<Assessment>>('/assessments', { params }).then((r) => r.data),
  createAssessment: (payload: {
    title: string;
    subject: string;
    centreId: string;
    classId: string;
    assessmentDate: string;
    maxScore: number;
    term?: string;
    description?: string;
  }) => apiClient.post<Assessment>('/assessments', payload).then((r) => r.data),

  listProgress: (params?: {
    studentId?: string;
    centreId?: string;
    classId?: string;
    subject?: string;
    page?: number;
    size?: number;
  }) => apiClient.get<PagedResponse<StudentProgress>>('/progress', { params }).then((r) => r.data),
  recordProgress: (payload: {
    studentId: string;
    assessmentId?: string;
    subject: string;
    assessmentTitle: string;
    score: number;
    maxScore: number;
    proficiencyLevel?: ProficiencyLevel;
    observation?: string;
    recordedDate?: string;
  }) => apiClient.post<StudentProgress>('/progress', payload).then((r) => r.data),

  // Analytics
  getDashboardAnalytics: (params?: { centreId?: string; days?: number }) =>
    apiClient.get<DashboardPayload>('/analytics/dashboard', { params }).then((r) => r.data),

  // Reports (CSV blobs)
  exportAttendanceCsv: (params?: Record<string, string>) =>
    apiClient.get<Blob>('/reports/export/attendance', { params, responseType: 'blob' }).then((r) => r.data),
  exportStudentsCsv: (params?: Record<string, string>) =>
    apiClient.get<Blob>('/reports/export/students', { params, responseType: 'blob' }).then((r) => r.data),
  exportProgressCsv: (params?: Record<string, string>) =>
    apiClient.get<Blob>('/reports/export/progress', { params, responseType: 'blob' }).then((r) => r.data),

  // Notifications & Activity Logs
  listNotifications: (page = 0, size = 15) =>
    apiClient.get<PagedResponse<NotificationItem>>('/notifications', { params: { page, size } }).then((r) => r.data),
  markNotificationRead: (id: string) => apiClient.patch(`/notifications/${id}/read`),
  markAllNotificationsRead: () => apiClient.patch('/notifications/read-all'),
  listActivityLogs: (page = 0, size = 10) =>
    apiClient.get<PagedResponse<ActivityLogItem>>('/activity-logs', { params: { page, size } }).then((r) => r.data),
};
