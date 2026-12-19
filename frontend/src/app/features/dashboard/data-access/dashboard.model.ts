import type { VehicleType } from '../../../core/models/vehicle.model';

export interface DashboardView {
  generatedAt: string;
  today: { date: string; entries: number; exits: number; revenue: number };
  occupancy: {
    parked: number;
    capacity: number;
    available: number;
    percent: number;
    byType: { vehicleType: VehicleType; label: string; count: number }[];
  };
  days: number;
  periodRevenue: number;
  dailyRevenue: { date: string; sessions: number; revenue: number }[];
  revenueByType: {
    vehicleType: VehicleType;
    label: string;
    sessions: number;
    revenue: number;
    averageStayMinutes: number;
  }[];
  peakHours: { hour: number; entries: number }[];
  peakHour: number | null;
}

export type { VehicleType } from '../../../core/models/vehicle.model';
