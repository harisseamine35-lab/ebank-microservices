export interface Totals {
  count: number;
  debits: number;
  credits: number;
}

// Statistiques calculées par Kafka Streams dans analytics-service
export interface OperationsReport {
  total: Totals;
  byAccount: (Totals & { name: string })[];
  byDay: (Totals & { name: string })[];
}
