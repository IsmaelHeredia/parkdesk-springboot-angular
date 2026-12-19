import { VehicleType } from '../../../core/models/vehicle.model';

export type SessionStatus = 'ACTIVE' | 'COMPLETED' | 'CANCELLED';

export interface ParkingSession {
  id: string;
  plate: string;
  vehicleType: VehicleType;
  vehicleTypeLabel: string;
  entryTime: string;
  exitTime: string | null;
  amount: number | null;
  amountEstimated: boolean;
  status: SessionStatus;
  stayMinutes: number;
  stayText: string;
  withinTolerance: boolean;
}

export interface CheckInRequest {
  plate: string;
  vehicleType: VehicleType;
  foreignPlate: boolean;
}
