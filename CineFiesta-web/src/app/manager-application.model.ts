export interface ManagerApplicationDto {
  id?: number;
  applicantUserName?: string;
  displayFullName?: string;
  email?: string;
  phone?: string;
  motivation?: string;
  status?: string;
  createdAt?: string;
  reviewedAt?: string;
  reviewedByUserName?: string;
  approvedLevel?: 'FULL' | 'LIMITED';
}
