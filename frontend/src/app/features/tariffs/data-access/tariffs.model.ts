import { VehicleType } from '../../../core/models/vehicle.model';

export interface TariffPolicy {
  toleranceMinutes: number;
  fractionMinutes: number;
  dailyCapHours: number | null;
  rates: { vehicleType: VehicleType; label: string; hourlyRate: number }[];
}

export interface UpdateTariffRequest {
  toleranceMinutes: number;
  fractionMinutes: number;
  dailyCapHours: number | null;
  hourlyRates: Record<VehicleType, number>;
}
