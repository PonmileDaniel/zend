import { useState } from "react";
import { FlaskConical } from "lucide-react";

import DashboardHeader from "../../components/dashboard/DashboardHeader";
import Sidebar from "../../components/dashboard/Sidebar";
import IdempotencyExperiment from "../../components/experiments/Idempotency/IdempotencyExperiment";
import LabExperimentSelector from "../../components/experiments/LabExperimentSelector";

type LabExperiment = "idempotency" | null;

export default function LabPage() {
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);
  const [isMobileSidebarOpen, setIsMobileSidebarOpen] = useState(false);
  const [selectedExperiment, setSelectedExperiment] =
    useState<LabExperiment>(null);

  function selectExperiment(experiment: "idempotency") {
    setSelectedExperiment(experiment);
  }

  return (
    <main className="min-h-screen bg-[repeating-linear-gradient(0deg,transparent_0px,transparent_119px,rgba(255,255,255,0.018)_120px),repeating-linear-gradient(90deg,transparent_0px,transparent_119px,rgba(53,207,138,0.022)_120px),linear-gradient(135deg,#171918_0%,#121313_55%,#181716_100%)] text-white">
      <div className="flex min-h-screen">
        <Sidebar
          isOpen={isSidebarOpen}
          onToggle={() => setIsSidebarOpen((previous) => !previous)}
          isMobileOpen={isMobileSidebarOpen}
          onMobileClose={() => setIsMobileSidebarOpen(false)}
          activeItem="Lab"
        />

        <div className="flex min-w-0 flex-1 flex-col">
          <DashboardHeader
            title="Lab"
            onMenuClick={() => setIsMobileSidebarOpen(true)}
            isMenuOpen={isMobileSidebarOpen}
          />

          <div className="flex-1 overflow-y-auto">
            <div className="mx-auto w-full max-w-[1100px] px-5 py-6 lg:px-8 lg:py-8">
              <div className="mb-6">
                <p className="flex items-center gap-2 text-xs font-semibold uppercase tracking-[0.12em] text-[#35CF8A]">
                  <FlaskConical size={15} />
                  Zend Lab
                </p>
                <h1 className="mt-3 text-3xl font-semibold tracking-tight">
                  Experiment Lab
                </h1>
                <p className="mt-2 max-w-2xl text-sm leading-6 text-[#999]">
                  Choose an experiment to explore how the demo banking system
                  behaves. More experiments will be added here.
                </p>
              </div>

              <LabExperimentSelector
                selectedExperiment={selectedExperiment}
                onSelect={selectExperiment}
              />

              {selectedExperiment === "idempotency" ? (
                <IdempotencyExperiment />
              ) : (
                <section className="border border-[#303030] bg-[#1A181A] px-5 py-8">
                  <p className="text-xs font-semibold uppercase tracking-[0.1em] text-[#35CF8A]">
                    Start exploring
                  </p>
                  <h2 className="mt-2 text-lg font-semibold">
                    Choose an experiment above
                  </h2>
                  <p className="mt-2 max-w-xl text-sm leading-6 text-[#999]">
                    Idempotency is ready to try against the isolated Lab
                    backend. Race-condition and load-testing experiments will
                    be added here next.
                  </p>
                </section>
              )}
            </div>
          </div>
        </div>
      </div>
    </main>
  );
}
