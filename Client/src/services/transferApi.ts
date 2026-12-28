import { API_URL_TRANSFER } from "../lib/api";

export interface RecipientResponse {
  firstName: string;
  lastName: string;
}

export interface TransferRequest {
  to: string;
  amount: number;
  description: string;
  pin: string;
}

export interface RecentAccountResponse {
  name: string;
  accountNumber: string;
}

export interface TransferAttemptResponse {
  body: string;
  status: number;
  replayed: boolean | null;
}

export class TransferApiError extends Error {
  readonly status: number;

  constructor(message: string, status: number) {
    super(message);
    this.name = "TransferApiError";
    this.status = status;
  }
}

export async function getRecipient(
  accountNumber: string,
): Promise<RecipientResponse> {
  const response = await fetch(
    `${API_URL_TRANSFER}/recipient?accountNumber=${encodeURIComponent(accountNumber)}`,
    {
      method: "GET",
      credentials: "include",
    },
  );
  if (!response.ok) {
    throw new Error("Recipient not found");
  }
  return response.json();
}

export async function transferMoney(
  request: TransferRequest,
  idempotencyKey: string,
): Promise<TransferAttemptResponse> {
  const response = await fetch(`${API_URL_TRANSFER}/transfer`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "Idempotency-Key": idempotencyKey,
    },
    credentials: "include",
    body: JSON.stringify(request),
  });

  const result = await response.text();
  if (!response.ok) {
    let message = "We couldn't complete the transfer. Please check the details and try again.";

    try {
      const body: unknown = JSON.parse(result);
      if (
        typeof body === "object" &&
        body !== null &&
        "message" in body &&
        typeof body.message === "string"
      ) {
        message = body.message;
      }
    } catch {
      if (result.trim()) {
        message = result.trim();
      }
    }

    throw new TransferApiError(message, response.status);
  }

  const replayHeader = response.headers.get("Idempotency-Replayed");
  return {
    body: result,
    status: response.status,
    replayed:
      replayHeader === "true"
        ? true
        : replayHeader === "false"
          ? false
          : null,
  };
}

export async function getRecentAccounts(): Promise<RecentAccountResponse[]> {
  const response = await fetch(`${API_URL_TRANSFER}/recent-accounts`, {
    method: "GET",
    credentials: "include",
  });
  if (!response.ok) {
    throw new Error("Could not load recent accounts");
  }
  return response.json();
}
