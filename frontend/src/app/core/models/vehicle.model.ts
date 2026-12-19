export type VehicleType = 'MOTORCYCLE' | 'CAR' | 'PICKUP' | 'VAN' | 'TRUCK';

export interface VehicleTypeOption {
  value: VehicleType;
  label: string;
}

export const VEHICLE_TYPES: VehicleTypeOption[] = [
  { value: 'MOTORCYCLE', label: 'Moto' },
  { value: 'CAR', label: 'Auto' },
  { value: 'PICKUP', label: 'Camioneta' },
  { value: 'VAN', label: 'Utilitario' },
  { value: 'TRUCK', label: 'Camión' },
];
