export type CreditStatus = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';

// Une demande de crédit, telle que renvoyée par credit-service
export interface CreditRequest {
  id: number;
  reference: string;
  customerId: number;
  customerName: string;
  amount: number;
  durationMonths: number;
  channel: 'ANGULAR' | 'TELEGRAM';
  status: CreditStatus;
  createdAt: string;
  decidedAt?: string;
  reason?: string;
}

export interface CreditStats {
  total: number;
  pending: number;
  accepted: number;
  refused: number;
  averageMinutes: number | null;
  fromAngular: number;
  fromTelegram: number;
}
