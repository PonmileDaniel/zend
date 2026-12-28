import { CircleAlert, FlaskConical } from "lucide-react";

type IdempotencyExperimentFormProps = {
  amount: string;
  onAmountChange: (value: string) => void;
  recipient: string;
  onRecipientChange: (value: string) => void;
  description: string;
  onDescriptionChange: (value: string) => void;
  transactionPin: string;
  onTransactionPinChange: (value: string) => void;
  requestCount: string;
  onRequestCountChange: (value: string) => void;
  acknowledged: boolean;
  onAcknowledgedChange: (value: boolean) => void;
  isLoading: boolean;
  isRunning: boolean;
  hasDashboard: boolean;
  hasPendingRun: boolean;
  error: string;
  onRun: () => void;
};

export default function IdempotencyExperimentForm({
  amount,
  onAmountChange,
  recipient,
  onRecipientChange,
  description,
  onDescriptionChange,
  transactionPin,
  onTransactionPinChange,
  requestCount,
  onRequestCountChange,
  acknowledged,
  onAcknowledgedChange,
  isLoading,
  isRunning,
  hasDashboard,
  hasPendingRun,
  error,
  onRun,
}: IdempotencyExperimentFormProps) {
  return (
    <section className="border border-[#303030] bg-[#1A181A]">
      <div className="border-b border-[#303030] px-5 py-4">
        <h2 className="text-sm font-semibold">Configure the requests</h2>
        <p className="mt-1 text-xs text-[#777]">
          All attempts use the same key and identical transfer details.
        </p>
      </div>

      <div className="grid gap-5 px-5 py-5 md:grid-cols-2 lg:grid-cols-3 2xl:grid-cols-4 2xl:items-end">
        <label className="block">
          <span className="mb-2 block text-xs font-medium text-[#aaa]">
            Demo transfer amount
          </span>
          <div className="flex border border-[#404040] bg-[#0A0A0A] focus-within:border-[#35CF8A]">
            <span className="flex items-center border-r border-[#404040] px-3 text-sm text-[#777]">
              N
            </span>
            <input
              type="number"
              min="0.01"
              step="0.01"
              value={amount}
              onChange={(event) => onAmountChange(event.target.value)}
              className="w-full bg-transparent px-3 py-3 text-sm outline-none"
              aria-label="Demo transfer amount"
            />
          </div>
        </label>

        <label className="block">
          <span className="mb-2 block text-xs font-medium text-[#aaa]">
            Recipient account number
          </span>
          <input
            type="text"
            value={recipient}
            onChange={(event) => onRecipientChange(event.target.value)}
            className="w-full border border-[#404040] bg-[#0A0A0A] px-3 py-3 text-sm outline-none focus:border-[#35CF8A]"
            autoComplete="off"
          />
        </label>

        <label className="block">
          <span className="mb-2 flex items-center justify-between text-xs font-medium text-[#aaa]">
            <span>Description (optional)</span>
            <span className="text-[#666]">{description.length}/30</span>
          </span>
          <input
            type="text"
            maxLength={30}
            value={description}
            onChange={(event) => onDescriptionChange(event.target.value)}
            placeholder="What is this transfer for?"
            className="w-full border border-[#404040] bg-[#0A0A0A] px-3 py-3 text-sm outline-none focus:border-[#35CF8A]"
          />
        </label>

        <label className="block">
          <span className="mb-2 block text-xs font-medium text-[#aaa]">
            Transaction PIN
          </span>
          <input
            type="password"
            inputMode="numeric"
            maxLength={4}
            value={transactionPin}
            onChange={(event) => onTransactionPinChange(event.target.value)}
            className="w-full border border-[#404040] bg-[#0A0A0A] px-3 py-3 text-sm outline-none focus:border-[#35CF8A]"
            autoComplete="off"
          />
        </label>

        <label className="block">
          <span className="mb-2 block text-xs font-medium text-[#aaa]">
            Total identical requests
          </span>
          <select
            value={requestCount}
            onChange={(event) => onRequestCountChange(event.target.value)}
            className="w-full border border-[#404040] bg-[#0A0A0A] px-3 py-3 text-sm text-white outline-none focus:border-[#35CF8A]"
          >
            {[2, 3, 4, 5].map((count) => (
              <option key={count} value={count}>
                {count} requests
              </option>
            ))}
          </select>
        </label>

        <button
          type="button"
          onClick={onRun}
          disabled={
            isLoading || isRunning || !hasDashboard || !acknowledged
          }
          className="flex min-h-[46px] items-center justify-center gap-2 bg-[#35CF8A] px-5 text-sm font-semibold text-[#07140d] transition-colors hover:bg-[#64e7a9] disabled:cursor-not-allowed disabled:opacity-50"
        >
          <FlaskConical size={16} />
          {isRunning
            ? "Running…"
            : hasPendingRun
              ? "Retry with same key"
              : "Run experiment"}
        </button>
      </div>

      <label className="mx-5 mb-5 flex items-start gap-3 border border-amber-500/25 bg-amber-500/5 p-4 text-xs leading-5 text-amber-100">
        <input
          type="checkbox"
          checked={acknowledged}
          onChange={(event) => onAcknowledgedChange(event.target.checked)}
          className="mt-1 accent-[#35CF8A]"
        />
        <span>
          I understand this sends authenticated transfers to the backend and
          updates server-side demo balances and transaction history. Use only
          demo accounts.
        </span>
      </label>

      {error && (
        <p
          role="alert"
          className="mx-5 mb-5 flex items-center gap-2 border border-red-500/30 bg-red-500/10 px-4 py-3 text-sm text-red-300"
        >
          <CircleAlert size={16} />
          {error}
        </p>
      )}
    </section>
  );
}
