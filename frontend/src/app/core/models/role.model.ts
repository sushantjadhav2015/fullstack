export const Role = {
  Admin: 'admin',
  DistrictAdmin: 'district_admin',
  SchoolAdmin: 'school_admin',
  Sales: 'sales',
  Checking: 'checking'
} as const;

export type Role = (typeof Role)[keyof typeof Role];
