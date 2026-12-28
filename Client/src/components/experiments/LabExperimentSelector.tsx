import { FlaskConical, ShieldCheck } from "lucide-react";

type LabExperiment = "idempotency" | null;

type LabExperimentSelectorProps = {
  selectedExperiment: LabExperiment;
  onSelect: (experiment: "idempotency") => void;
};

export default function LabExperimentSelector({
  selectedExperiment,
  onSelect,
}: LabExperimentSelectorProps) {
  return (
    <nav
      aria-label="Lab experiments"
      className="mb-6 grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-3"
    >
      <button
        type="button"
        aria-pressed={selectedExperiment === "idempotency"}
        onClick={() => onSelect("idempotency")}
        className={`flex w-full items-center gap-3 border px-4 py-3 text-left transition-colors ${
          selectedExperiment === "idempotency"
            ? "border-[#35CF8A] bg-[#35CF8A]/10"
            : "border-[#303030] bg-[#1A181A] hover:border-[#555]"
        }`}
      >
        <span className="flex size-9 shrink-0 items-center justify-center bg-[#35CF8A]/15 text-[#35CF8A]">
          <ShieldCheck size={18} />
        </span>
        <span>
          <span className="block text-sm font-semibold">Idempotency</span>
          <span className="mt-1 block text-xs text-[#888]">
            Duplicate request protection
          </span>
        </span>
        <span className="ml-auto text-[0.65rem] font-semibold uppercase tracking-wider text-[#35CF8A]">
          Ready
        </span>
      </button>

      {["Race conditions", "Load testing"].map((experiment) => (
        <button
          key={experiment}
          type="button"
          disabled
          className="flex w-full items-center gap-3 border border-[#262626] bg-[#131313] px-4 py-3 text-left opacity-60"
        >
          <span className="flex size-9 shrink-0 items-center justify-center bg-[#252525] text-[#777]">
            <FlaskConical size={17} />
          </span>
          <span>
            <span className="block text-sm font-semibold text-[#aaa]">
              {experiment}
            </span>
            <span className="mt-1 block text-xs text-[#777]">
              Coming soon
            </span>
          </span>
        </button>
      ))}
    </nav>
  );
}
