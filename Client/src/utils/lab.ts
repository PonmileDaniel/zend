export function formatNaira(amount: number): string {
  return `N${amount.toLocaleString("en-NG", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

function normalizeAmount(amount: number): string {
  const [whole, fraction] = amount.toFixed(2).split(".");
  const normalizedFraction = fraction.replace(/0+$/, "");
  return normalizedFraction ? `${whole}.${normalizedFraction}` : whole;
}

export async function createRequestFingerprint(
  fromAccount: string,
  toAccount: string,
  amount: number,
  description: string,
): Promise<string> {
  if (!window.crypto.subtle) {
    throw new Error("This browser does not support SHA-256 fingerprinting.");
  }

  const fields = [
    fromAccount,
    toAccount,
    normalizeAmount(amount),
    description,
  ];
  const canonicalRequest = fields
    .map((field) => `${field.length}:${field}`)
    .join("");
  const digest = await window.crypto.subtle.digest(
    "SHA-256",
    new TextEncoder().encode(canonicalRequest),
  );

  return Array.from(new Uint8Array(digest))
    .map((byte) => byte.toString(16).padStart(2, "0"))
    .join("");
}

export function parseTransactionReference(body: string): string {
  try {
    const parsed: unknown = JSON.parse(body);
    if (
      typeof parsed === "object" &&
      parsed !== null &&
      "transactionReference" in parsed &&
      typeof parsed.transactionReference === "string"
    ) {
      return parsed.transactionReference;
    }
  } catch {
    return "Response could not be parsed";
  }

  return "Reference unavailable";
}
