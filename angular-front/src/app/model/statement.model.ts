export interface StatementLine {
  date: string;
  label: string;
  type: 'DEBIT' | 'CREDIT';
  amount: number;
}

// Un relevé mensuel, tel que renvoyé par statement-service
export interface Statement {
  id: number;
  accountId: string;
  month: string;
  openingBalance: number;
  closingBalance: number;
  totalDebits: number;
  totalCredits: number;
  lines: StatementLine[];
}
