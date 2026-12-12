export type Role = 'ADMIN' | 'VOLUNTEER' | 'STUDENT';
export type EnrollmentStatus = 'ACTIVE' | 'INACTIVE' | 'GRADUATED' | 'TRANSFERRED';
export type VolunteerStatus = 'ACTIVE' | 'ON_LEAVE' | 'INACTIVE';
export type AttendanceStatus = 'PRESENT' | 'ABSENT' | 'LATE';
export type ProficiencyLevel = 'NEEDS_SUPPORT' | 'DEVELOPING' | 'PROFICIENT' | 'ADVANCED';
export type NotificationType = 'INFO' | 'ATTENDANCE_ALERT' | 'PROGRESS_UPDATE' | 'SYSTEM';

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UserSummary {
  id: string;
  email: string;
  fullName: string;
  phone?: string;
  role: Role;
  active: boolean;
  profileId?: string;
  preferredLanguage?: string;
  lastLoginAt?: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInMs: number;
  user: UserSummary;
}

export interface EducationCentre {
  id: string;
  code: string;
  name: string;
  district: string;
  villageOrTown: string;
  state: string;
  address?: string;
  coordinatorName?: string;
  contactPhone?: string;
  capacity: number;
  active: boolean;
  studentCount: number;
  classCount: number;
  createdAt: string;
}

export interface LearningClass {
  id: string;
  code: string;
  name: string;
  gradeLevel: string;
  centreId: string;
  centreName: string;
  schedule?: string;
  academicYear?: string;
  subjects: string[];
  active: boolean;
  createdAt: string;
}

export interface Volunteer {
  id: string;
  volunteerCode: string;
  userId: string;
  fullName: string;
  email: string;
  phone?: string;
  assignedCentreIds: string[];
  assignedCentreNames: string[];
  assignedClassIds: string[];
  subjects: string[];
  qualification?: string;
  joinedDate: string;
  status: VolunteerStatus;
  createdAt: string;
}

export interface Student {
  id: string;
  studentCode: string;
  userId?: string;
  fullName: string;
  dateOfBirth?: string;
  gender?: string;
  centreId: string;
  centreName: string;
  classId: string;
  className: string;
  guardianName?: string;
  guardianPhone?: string;
  village?: string;
  schoolName?: string;
  enrollmentDate?: string;
  enrollmentStatus: EnrollmentStatus;
  notes?: string;
  createdAt: string;
}

export interface AttendanceRecord {
  id: string;
  studentId: string;
  studentCode: string;
  studentName: string;
  centreId: string;
  centreName: string;
  classId: string;
  className: string;
  date: string;
  status: AttendanceStatus;
  remarks?: string;
  markedByUserId?: string;
  updatedAt: string;
}

export interface MonthlyAttendanceSummary {
  year: number;
  month: number;
  totalRecords: number;
  presentCount: number;
  lateCount: number;
  absentCount: number;
  attendancePercentage: number;
}

export interface Assessment {
  id: string;
  title: string;
  subject: string;
  centreId: string;
  centreName: string;
  classId: string;
  className: string;
  assessmentDate: string;
  maxScore: number;
  term?: string;
  description?: string;
  createdAt: string;
}

export interface StudentProgress {
  id: string;
  studentId: string;
  studentCode: string;
  studentName: string;
  centreId: string;
  centreName: string;
  classId: string;
  className: string;
  assessmentId?: string;
  subject: string;
  assessmentTitle: string;
  score: number;
  maxScore: number;
  percentage: number;
  proficiencyLevel: ProficiencyLevel;
  observation?: string;
  recordedDate: string;
  createdAt: string;
}

export interface OverviewMetrics {
  totalStudents: number;
  activeStudents: number;
  activeVolunteers: number;
  educationCentres: number;
  todayAttendancePercentage: number;
  monthlyAttendancePercentage: number;
  averageAcademicPercentage: number;
}

export interface AttendanceTrendPoint {
  period: string;
  present: number;
  late: number;
  absent: number;
  total: number;
  attendancePercentage: number;
}

export interface CentreAttendanceStat {
  centreId: string;
  centreName: string;
  district: string;
  studentCount: number;
  totalMarked: number;
  presentOrLate: number;
  attendancePercentage: number;
}

export interface SubjectPerformanceStat {
  subject: string;
  recordCount: number;
  averagePercentage: number;
  needsSupportCount: number;
  proficientOrAdvancedCount: number;
}

export interface EnrollmentTrendPoint {
  month: string;
  enrolledCount: number;
}

export interface DashboardPayload {
  overview: OverviewMetrics;
  attendanceTrends: AttendanceTrendPoint[];
  centreAttendance: CentreAttendanceStat[];
  subjectPerformance: SubjectPerformanceStat[];
  enrollmentTrends: EnrollmentTrendPoint[];
}

export interface NotificationItem {
  id: string;
  title: string;
  message: string;
  type: NotificationType;
  read: boolean;
  createdAt: string;
}

export interface ActivityLogItem {
  id: string;
  actorEmail: string;
  actorRole: string;
  action: string;
  entityType: string;
  entityId: string;
  summary: string;
  createdAt: string;
}

export interface UserAccount {
  id: string;
  email: string;
  fullName: string;
  phone?: string;
  role: Role;
  active: boolean;
  profileId?: string;
  lastLoginAt?: string;
  createdAt: string;
}
