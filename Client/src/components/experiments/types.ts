export type AttemptResult = {
  attempt: number;
  outcome: "processed" | "replayed" | "conflict" | "failed" | "unknown";
  reference: string;
  httpStatus?: number;
  detail?: string;
};

export type ExperimentReport = {
  key: string;
  fingerprint: string;
  amount: number;
  startingBalance: number;
  endingBalance: number;
  results: AttemptResult[];
};

export type PendingBackendRun = {
  key: string;
  recipient: string;
  amount: number;
  description: string;
  requestCount: number;
};
