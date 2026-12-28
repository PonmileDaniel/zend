import { useEffect, useState } from "react";

import {
  type DashboardResponse,
  getDashboard,
} from "../../services/dashboardApi";
import {
  TransferApiError,
  transferMoney,
  type TransferRequest,
} from "../../services/transferApi";
import {
  createRequestFingerprint,
  parseTransactionReference,
} from "../../utils/lab";
import type {
  AttemptResult,
  ExperimentReport,
  PendingBackendRun,
} from "./types";

export function useIdempotencyExperiment() {
  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null);
  const [amount, setAmount] = useState("100");
  const [requestCount, setRequestCount] = useState("3");
  const [backendRecipient, setBackendRecipient] = useState("");
  const [description, setDescription] = useState("");
  const [transactionPin, setTransactionPin] = useState("");
  const [backendAcknowledged, setBackendAcknowledged] = useState(false);
  const [pendingBackendRun, setPendingBackendRun] =
    useState<PendingBackendRun | null>(null);
  const [report, setReport] = useState<ExperimentReport | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isRunning, setIsRunning] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    let isMounted = true;

    async function loadAccount() {
      try {
        const account = await getDashboard();
        if (isMounted) {
          setDashboard(account);
          setBackendRecipient("2097996779");
        }
      } catch (loadError) {
        if (isMounted) {
          setError(
            loadError instanceof Error
              ? loadError.message
              : "Unable to load the demo account.",
          );
        }
      } finally {
        if (isMounted) {
          setIsLoading(false);
        }
      }
    }

    void loadAccount();
    return () => {
      isMounted = false;
    };
  }, []);

  function validateExperimentInputs(maximumBalance: number): number | null {
    setError("");

    const transferAmount = Number(amount);
    const totalRequests = Number(requestCount);
    if (
      !Number.isFinite(transferAmount) ||
      transferAmount <= 0 ||
      Math.abs(transferAmount * 100 - Math.round(transferAmount * 100)) >
        0.000001
    ) {
      setError("Enter an amount greater than zero with at most two decimal places.");
      return null;
    }
    if (!Number.isInteger(totalRequests) || totalRequests < 2 || totalRequests > 5) {
      setError("Choose between 2 and 5 identical requests.");
      return null;
    }
    if (!dashboard) {
      setError("The demo account is not available.");
      return null;
    }
    if (transferAmount > maximumBalance) {
      setError("The demo account does not have enough available balance.");
      return null;
    }

    return transferAmount;
  }

  async function runBackendExperiment() {
    setReport(null);

    const serverBalance = Number(dashboard?.balance ?? 0);
    const transferAmount = validateExperimentInputs(serverBalance);
    const recipient = backendRecipient.trim();
    const transferDescription = description.trim();
    if (transferAmount === null || !dashboard) {
      return;
    }
    if (!recipient || recipient === dashboard.accountNumber) {
      setError("Enter a different recipient account number.");
      return;
    }
    if (!/^\d{4}$/.test(transactionPin)) {
      setError("Enter the 4-digit transaction PIN for this Lab account.");
      return;
    }
    if (!backendAcknowledged) {
      setError("Confirm that this experiment will update server-side demo data.");
      return;
    }

    const totalRequests = Number(requestCount);
    if (
      pendingBackendRun &&
      (pendingBackendRun.recipient !== recipient ||
        pendingBackendRun.amount !== transferAmount ||
        pendingBackendRun.description !== transferDescription ||
        pendingBackendRun.requestCount !== totalRequests)
    ) {
      setError(
        "Retry the pending experiment with the same recipient, amount, description, and request count so it can reuse its idempotency key.",
      );
      return;
    }

    const key = pendingBackendRun?.key ?? window.crypto.randomUUID();
    const request: TransferRequest = {
      to: recipient,
      amount: transferAmount,
      description: transferDescription,
      pin: transactionPin,
    };

    setPendingBackendRun({
      key,
      recipient,
      amount: transferAmount,
      description: transferDescription,
      requestCount: totalRequests,
    });
    setIsRunning(true);
    setError("");

    const results: AttemptResult[] = [];
    try {
      const fingerprint = await createRequestFingerprint(
        dashboard.accountNumber,
        recipient,
        transferAmount,
        transferDescription,
      );

      for (let attempt = 1; attempt <= totalRequests; attempt += 1) {
        try {
          const response = await transferMoney(request, key);
          results.push({
            attempt,
            outcome:
              response.replayed === null
                ? "unknown"
                : response.replayed
                  ? "replayed"
                  : "processed",
            reference: parseTransactionReference(response.body),
            httpStatus: response.status,
            detail:
              response.replayed === null
                ? "The server succeeded but did not expose the replay header."
                : undefined,
          });
        } catch (attemptError) {
          results.push({
            attempt,
            outcome:
              attemptError instanceof TransferApiError ? "failed" : "unknown",
            reference: "No transaction reference",
            httpStatus:
              attemptError instanceof TransferApiError
                ? attemptError.status
                : undefined,
            detail:
              attemptError instanceof Error
                ? attemptError.message
                : "No response was received. The next attempt will reuse the same key.",
          });

          if (attemptError instanceof TransferApiError) {
            break;
          }
        }
      }

      const hasSuccessfulResponse = results.some(
        (result) =>
          result.outcome === "processed" ||
          result.outcome === "replayed" ||
          (result.outcome === "unknown" && result.httpStatus !== undefined),
      );
      let endingBalance = serverBalance;
      if (hasSuccessfulResponse) {
        setPendingBackendRun(null);
        setTransactionPin("");
        try {
          const updatedDashboard = await getDashboard();
          setDashboard(updatedDashboard);
          endingBalance = Number(updatedDashboard.balance);
        } catch {
          setError(
            "The transfer response was received, but the demo balance could not be refreshed.",
          );
        }
      } else {
        setError(
          "No successful response was received. Retry this experiment to reuse the same idempotency key.",
        );
      }

      setReport({
        key,
        fingerprint,
        amount: transferAmount,
        startingBalance: serverBalance,
        endingBalance,
        results,
      });
    } catch (runError) {
      setError(
        runError instanceof Error
          ? runError.message
          : "The backend idempotency experiment could not be completed.",
      );
    } finally {
      setIsRunning(false);
    }
  }

  return {
    dashboard,
    amount,
    setAmount,
    requestCount,
    setRequestCount,
    backendRecipient,
    setBackendRecipient,
    description,
    setDescription,
    transactionPin,
    setTransactionPin,
    backendAcknowledged,
    setBackendAcknowledged,
    pendingBackendRun,
    report,
    isLoading,
    isRunning,
    error,
    runBackendExperiment,
  };
}
