import { VehicleType } from '../../../core/models/vehicle.model';

export interface SessionReportRow {
  id: string;
  plate: string;
  vehicleType: VehicleType;
  vehicleTypeLabel: string;
  entryTime: string;
  exitTime: string;
  stayMinutes: number;
  stayText: string;
  amount: number;
}

export interface SessionReportPage {
  items: SessionReportRow[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface RevenueSummary {
  from: string;
  to: string;
  sessions: number;
  totalRevenue: number;
  averageStayMinutes: number;
  totalStayMinutes: number;
  byVehicleType: {
    vehicleType: VehicleType;
    label: string;
    sessions: number;
    revenue: number;
    averageStayMinutes: number;
  }[];
  daily: { date: string; sessions: number; revenue: number }[];
}

export interface SessionQuery {
  from: string;
  to: string;
  type: string;
  plate: string;
  page: number;
  size: number;
}
