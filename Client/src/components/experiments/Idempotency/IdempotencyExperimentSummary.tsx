import { ShieldCheck } from "lucide-react";

import type { DashboardResponse } from "../../../services/dashboardApi";
import { formatNaira } from "../../../utils/lab";

type IdempotencyExperimentSummaryProps = {
  dashboard: DashboardResponse | null;
  isLoading: boolean;
};

export default function IdempotencyExperimentSummary({
  dashboard,
  isLoading,
}: IdempotencyExperimentSummaryProps) {
  const serverBalance = Number(dashboard?.balance ?? 0);

  return (
    <section className="mb-6 grid gap-4 md:grid-cols-[1.2fr_1fr]">
      <div className="border border-[#303030] bg-[#1A181A] p-5">
        <div className="flex items-start justify-between gap-4">
          <div>
            <p className="text-xs uppercase tracking-[0.08em] text-[#777]">
              Main account · demo funds
            </p>
            <p className="mt-1 font-mono text-sm text-[#d5d5d5]">
              {dashboard?.accountNumber ?? "—"}
            </p>
          </div>
          <span className="border border-[#35CF8A]/30 bg-[#35CF8A]/10 px-2 py-1 text-[0.65rem] font-semibold uppercase tracking-wider text-[#35CF8A]">
            Lab backend
          </span>
        </div>
        <p className="mt-5 text-xs uppercase tracking-[0.08em] text-[#777]">
          Server demo balance
        </p>
        <p className="mt-1 text-3xl font-semibold tracking-tight">
          {isLoading ? "Loading…" : formatNaira(serverBalance)}
        </p>
        <p className="mt-2 text-xs leading-5 text-[#777]">
          Uses your signed-in account and updates the recipient's server-side
          demo balance when the transfer succeeds.
        </p>
      </div>

      <div className="border border-[#303030] bg-[#1A181A] p-5">
        <div className="flex items-center gap-2 text-sm font-semibold">
          <ShieldCheck size={17} className="text-[#35CF8A]" />
          What this experiment demonstrates
        </div>
        <ol className="mt-4 space-y-3 text-sm leading-5 text-[#999]">
          <li className="flex gap-3">
            <span className="font-mono text-[#35CF8A]">01</span>
            One new key processes the transfer once.
          </li>
          <li className="flex gap-3">
            <span className="font-mono text-[#35CF8A]">02</span>
            Matching retries return the saved result.
          </li>
          <li className="flex gap-3">
            <span className="font-mono text-[#35CF8A]">03</span>
            The server-side Lab balance is debited only once.
          </li>
        </ol>
      </div>
    </section>
  );
}
