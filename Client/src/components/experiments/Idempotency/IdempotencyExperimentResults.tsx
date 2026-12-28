import { Check, CircleAlert, RotateCcw } from "lucide-react";

import { formatNaira } from "../../../utils/lab";
import type { ExperimentReport } from "../types";

type IdempotencyExperimentResultsProps = {
  report: ExperimentReport;
};

export default function IdempotencyExperimentResults({
  report,
}: IdempotencyExperimentResultsProps) {
  const processedCount = report.results.filter(
    (result) => result.outcome === "processed",
  ).length;
  const replayedCount = report.results.filter(
    (result) => result.outcome === "replayed",
  ).length;
  const unresolvedCount = report.results.filter(
    (result) => result.outcome === "failed" || result.outcome === "unknown",
  ).length;

  return (
    <section
      className="mt-6 border border-[#303030] bg-[#1A181A]"
      aria-live="polite"
    >
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#303030] px-5 py-4">
        <div>
          <h2 className="text-sm font-semibold">Experiment results</h2>
          <p className="mt-1 text-xs text-[#777]">
            {processedCount} processed · {replayedCount} replayed ·{" "}
            {unresolvedCount} unresolved
          </p>
        </div>
      </div>

      <div className="grid gap-px bg-[#303030] md:grid-cols-3">
        <div className="bg-[#1A181A] p-4">
          <p className="text-xs text-[#777]">Balance before</p>
          <p className="mt-1 font-semibold">
            {formatNaira(report.startingBalance)}
          </p>
        </div>
        <div className="bg-[#1A181A] p-4">
          <p className="text-xs text-[#777]">One server-side debit</p>
          <p className="mt-1 font-semibold text-[#f0a4a4]">
            −{formatNaira(report.amount)}
          </p>
        </div>
        <div className="bg-[#1A181A] p-4">
          <p className="text-xs text-[#777]">Balance after</p>
          <p className="mt-1 font-semibold">
            {formatNaira(report.endingBalance)}
          </p>
        </div>
      </div>

      <div className="space-y-3 p-5">
        {report.results.map((result) => (
          <div
            key={result.attempt}
            className="flex flex-col gap-2 border border-[#303030] bg-[#111] p-4 sm:flex-row sm:items-center sm:justify-between"
          >
            <div className="flex items-start gap-3">
              <span
                className={`mt-0.5 flex size-6 shrink-0 items-center justify-center rounded-full ${
                  result.outcome === "failed" ||
                  result.outcome === "conflict"
                    ? "bg-red-500/15 text-red-300"
                    : "bg-[#35CF8A]/15 text-[#35CF8A]"
                }`}
              >
                {result.outcome === "processed" ? (
                  <Check size={14} />
                ) : result.outcome === "replayed" ? (
                  <RotateCcw size={13} />
                ) : (
                  <CircleAlert size={14} />
                )}
              </span>
              <div>
                <p className="text-sm font-medium">
                  Request {result.attempt} ·{" "}
                  {result.outcome === "processed"
                    ? "processed once"
                    : result.outcome === "replayed"
                      ? "duplicate replay"
                      : result.outcome === "conflict"
                        ? "key conflict"
                        : result.outcome === "failed"
                          ? "request failed"
                          : "outcome unconfirmed"}
                </p>
                <p className="mt-1 text-xs leading-5 text-[#888]">
                  {result.detail ??
                    (result.outcome === "processed"
                      ? `New key: transfer applied once and response saved. Reference ${result.reference}.`
                      : result.outcome === "replayed"
                        ? `Same key and request fingerprint: saved response returned; no extra debit. Reference ${result.reference}.`
                        : result.outcome === "conflict"
                          ? `The same key was used with a different request fingerprint. The request was rejected. Reference ${result.reference}.`
                          : `No confirmed transfer result. Reference ${result.reference}.`)}
                  {result.httpStatus !== undefined &&
                    ` HTTP ${result.httpStatus}.`}
                </p>
              </div>
            </div>
            <span
              className={`shrink-0 text-xs font-semibold ${
                result.outcome === "failed" ||
                result.outcome === "conflict"
                  ? "text-red-300"
                  : "text-[#35CF8A]"
              }`}
            >
              {result.outcome === "processed"
                ? `−${formatNaira(report.amount)}`
                : result.outcome === "replayed"
                  ? "No debit"
                  : result.outcome === "conflict"
                    ? "Conflict"
                    : result.outcome === "failed"
                      ? "Failed"
                      : "Check status"}
            </span>
          </div>
        ))}
      </div>

      <div className="grid gap-4 border-t border-[#303030] px-5 py-4 text-xs">
        <div>
          <p className="text-[#777]">Idempotency key</p>
          <code className="mt-1 block break-all text-[#bbb]">
            {report.key}
          </code>
        </div>
        <div>
          <p className="text-[#777]">Request fingerprint · SHA-256</p>
          <code className="mt-1 block break-all text-[#bbb]">
            {report.fingerprint}
          </code>
        </div>
      </div>
    </section>
  );
}
