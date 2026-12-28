import IdempotencyExperimentForm from "./IdempotencyExperimentForm";
import IdempotencyExperimentResults from "./IdempotencyExperimentResults";
import IdempotencyExperimentSummary from "./IdempotencyExperimentSummary";
import { useIdempotencyExperiment } from "../useIdempotencyExperiment";

export default function IdempotencyExperiment() {
  const experiment = useIdempotencyExperiment();

  return (
    <section aria-labelledby="idempotency-title">
      <div className="mb-6">
        <h2
          id="idempotency-title"
          className="text-xl font-semibold tracking-tight"
        >
          Idempotency experiment
        </h2>
        <p className="mt-2 max-w-2xl text-sm leading-6 text-[#999]">
          Send the same demo transfer more than once with one idempotency key
          and observe how the Lab backend processes the first request and
          replays the duplicates.
        </p>
      </div>

      <IdempotencyExperimentSummary
        dashboard={experiment.dashboard}
        isLoading={experiment.isLoading}
      />
      <IdempotencyExperimentForm
        amount={experiment.amount}
        onAmountChange={experiment.setAmount}
        recipient={experiment.backendRecipient}
        onRecipientChange={experiment.setBackendRecipient}
        description={experiment.description}
        onDescriptionChange={experiment.setDescription}
        transactionPin={experiment.transactionPin}
        onTransactionPinChange={(value) =>
          experiment.setTransactionPin(
            value.replace(/\D/g, "").slice(0, 4),
          )
        }
        requestCount={experiment.requestCount}
        onRequestCountChange={experiment.setRequestCount}
        acknowledged={experiment.backendAcknowledged}
        onAcknowledgedChange={experiment.setBackendAcknowledged}
        isLoading={experiment.isLoading}
        isRunning={experiment.isRunning}
        hasDashboard={experiment.dashboard !== null}
        hasPendingRun={experiment.pendingBackendRun !== null}
        error={experiment.error}
        onRun={() => void experiment.runBackendExperiment()}
      />

      {experiment.report && (
        <IdempotencyExperimentResults report={experiment.report} />
      )}

      <p className="mt-5 text-xs leading-5 text-[#666]">
        Each attempt calls the authenticated transfer API with the same
        idempotency key. Transfers persist in the configured backend database,
        so use demo accounts and reset the data when needed.
      </p>
    </section>
  );
}
