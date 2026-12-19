import { VehicleType } from '../../../core/models/vehicle.model';

export interface BusinessProfile {
  name: string;
  address: string;
  taxId: string;
  phone: string;
  footerNote: string;
  pointOfSale: number;
}

export interface EntryTicket {
  ticketNumber: string;
  business: BusinessProfile;
  plate: string;
  vehicleType: VehicleType;
  vehicleTypeLabel: string;
  entryTime: string;
}

export interface PaymentTicket extends EntryTicket {
  exitTime: string;
  stayMinutes: number;
  stayText: string;
  total: number;
}
