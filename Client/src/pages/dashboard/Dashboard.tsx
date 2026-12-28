import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";

import Sidebar from "../../components/dashboard/Sidebar";
import DashboardHeader from "../../components/dashboard/DashboardHeader";
import HelpSection from "../../components/dashboard/HelpSection";
import ThisMonth from "../../components/dashboard/ThisMonth";
import {
  type DashboardResponse,
  getDashboard,
} from "../../services/dashboardApi";
import Transaction, {
  type TransactionData,
} from "../../components/dashboard/Transaction";
import TransactionReceipt from "../../components/dashboard/TransactionReceipt";
import SetTransactionPinNotice from "../../components/dashboard/SetTransactionPinNotice";

const dashboardImages = [
  {
    src: "/images/dashboard/airport.jpeg",
    alt: "A traveler waiting at an airport with a suitcase",
  },
  {
    src: "/images/dashboard/music-hall.jpeg",
    alt: "Two people listening beneath musical notes",
  },
  {
    src: "/images/dashboard/record-store.jpeg",
    alt: "A person browsing records in a music shop",
  },
];

function formatNaira(amount: number): string {
  return `N${amount.toLocaleString("en-NG", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

export default function Dashboard() {
  const [isSidebarOpen, setIsSidebarOpen] = useState(true);
  const [isMobileSidebarOpen, setIsMobileSidebarOpen] = useState(false);
  const [dashboard, setDashboard] = useState<DashboardResponse | null>(null);
  const [selectedTransaction, setSelectedTransaction] =
    useState<TransactionData | null>(null);

  const navigate = useNavigate();

  const transactions: TransactionData[] =
    dashboard?.recentTransactions.map((transaction) => ({
      reference: transaction.reference,
      name: transaction.name,
      description: transaction.description,
      transactionType: transaction.transactionType,
      amount: transaction.amount.toLocaleString("en-NG", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
      }),
      type: transaction.direction === "INWARD" ? "credit" : "debit",
      status: transaction.status,
      timestamp: transaction.timestamp,
    })) ?? [];

  useEffect(() => {
    async function loadDashboard() {
      try {
        const data = await getDashboard();
        setDashboard(data);
      } catch (error) {
        console.error(error);
      }
    }

    loadDashboard();
  }, []);

  return (
    <main className="min-h-screen bg-[repeating-linear-gradient(0deg,transparent_0px,transparent_119px,rgba(255,255,255,0.018)_120px),repeating-linear-gradient(90deg,transparent_0px,transparent_119px,rgba(53,207,138,0.022)_120px),linear-gradient(135deg,#171918_0%,#121313_55%,#181716_100%)] text-white">
      <div className="flex min-h-screen">
        {/* SIDEBAR */}
        <Sidebar
          isOpen={isSidebarOpen}
          onToggle={() => setIsSidebarOpen((previous) => !previous)}
          isMobileOpen={isMobileSidebarOpen}
          onMobileClose={() => setIsMobileSidebarOpen(false)}
          activeItem="Home"
        />

        {/* MAIN */}
        <div className="flex min-w-0 flex-1 flex-col">
          {/* HEADER */}
          <DashboardHeader
            title="Home"
            onMenuClick={() => setIsMobileSidebarOpen(true)}
            isMenuOpen={isMobileSidebarOpen}
          />

          {/* CONTENT */}
          <div className="flex-1 overflow-y-auto">
            <div className="mx-auto w-full max-w-[1250px] px-5 py-6 lg:px-8 lg:py-8">
              <div className="grid grid-cols-1 gap-6 xl:grid-cols-[minmax(0,1fr)_300px]">
                {/* LEFT */}
                <div className="min-w-0">
                  {/* BALANCE */}
                  <section className="border border-[#303030] bg-[#1A181A]">
                    {/* Account Information */}
                    <div className="flex items-center justify-between border-b border-[#303030] px-5 py-4">
                      <div>
                        <p className="text-xs uppercase tracking-[0.08em] text-[#777]">
                          Personal account
                        </p>

                        <div className="mt-1">
                          <span className="font-mono text-sm text-[#d5d5d5]">
                            {dashboard?.accountNumber}
                          </span>
                        </div>
                      </div>
                    </div>

                    {/* Balance */}
                    <div className="px-5 py-7">
                      <p className="text-xs uppercase tracking-[0.08em] text-[#777]">
                        Available balance
                      </p>

                      <h2 className="mt-2 text-4xl font-semibold tracking-tight">
                        {formatNaira(Number(dashboard?.balance ?? 0))}
                      </h2>
                    </div>

                    {/* Actions */}
                    <div className="border-t border-[#303030] px-5 py-4">
                      <div className="flex gap-2">
                        <button
                          type="button"
                          onClick={() => navigate("/transfer")}
                          className="cursor-pointer bg-[#35CF8A] px-5 py-3 text-sm font-semibold text-[#07140d] transition-colors hover:bg-[#64e7a9]"
                        >
                          Transfer
                        </button>

                        <button
                          type="button"
                          className="border border-[#404040] bg-[#0A0A0A] px-5 py-3 text-sm font-semibold text-white transition-colors hover:bg-[#202020]"
                        >
                          Deposit
                        </button>
                      </div>
                    </div>
                  </section>

                  {/* TRANSACTION PIN NOTICE */}
                  {dashboard && !dashboard.transactionPinConfigured && (
                    <section className="mt-6">
                      <SetTransactionPinNotice
                        onSuccess={() => {
                          setDashboard((previous) =>
                            previous
                              ? {
                                  ...previous,
                                  transactionPinConfigured: true,
                                }
                              : previous,
                          );
                        }}
                      />
                    </section>
                  )}

                  {/* RECENT TRANSACTIONS */}
                  <section className="mt-8">
                    <div className="mb-3 flex items-center justify-between">
                      <h2 className="text-sm font-semibold">
                        Recent transactions
                      </h2>

                      <button
                        type="button"
                        className="text-xs font-medium text-[#999] transition-colors hover:text-white"
                      >
                        View all
                      </button>
                    </div>

                    <div className="border border-[#262626] bg-[#1A181A]">
                      {transactions.length > 0 ? (
                        transactions.map((transaction) => (
                          <Transaction
                            key={transaction.reference}
                            transaction={transaction}
                            onClick={() =>
                              setSelectedTransaction(transaction)
                            }
                          />
                        ))
                      ) : (
                        <div className="px-5 py-10 text-center">
                          <p className="text-sm text-[#aaa]">
                            No recent transactions
                          </p>
                          <p className="mt-1 text-xs text-[#666]">
                            Your transactions will appear here.
                          </p>
                        </div>
                      )}
                    </div>
                  </section>
                </div>

                {/* RIGHT SIDEBAR */}
                <aside className="hidden xl:block">
                  <HelpSection />
                  <ThisMonth />
                </aside>
              </div>

              <section className="mt-8 grid overflow-hidden border border-[#303030] bg-[#1A181A] md:grid-cols-[minmax(0,1fr)_1fr]" aria-labelledby="dashboard-learning-title">
                <div className="flex flex-col justify-center px-5 py-6 sm:px-7">
                  <p className="flex items-center gap-2 text-[0.68rem] font-semibold uppercase tracking-[0.1em] text-[#35CF8A]">
                    <span className="size-1.5 rounded-full bg-[#35CF8A]" />
                    Zend Laboratory · In progress
                  </p>
                  <h2 id="dashboard-learning-title" className="mt-3 max-w-md text-xl font-semibold leading-snug">
                    Learning the systems behind the money.
                  </h2>
                  <p className="mt-2 max-w-lg text-sm leading-6 text-[#999]">
                    Zend is a fintech application and a learning journey. As core workflows grow, so will experiments in financial correctness, performance, observability, and resilience.
                  </p>
                </div>
                <div className="grid min-h-[150px] grid-cols-3 gap-px bg-[#303030] md:min-h-[185px]">
                  {dashboardImages.map((image) => (
                    <img
                      key={image.src}
                      src={image.src}
                      alt={image.alt}
                      loading="lazy"
                      className="size-full min-h-[150px] object-cover brightness-[0.82] saturate-[0.8] transition duration-500 hover:brightness-100 hover:saturate-100 md:min-h-[185px]"
                    />
                  ))}
                </div>
              </section>
            </div>
          </div>
        </div>
      </div>

      {/* RECEIPT MODAL */}
      {selectedTransaction && (
        <TransactionReceipt
          transaction={selectedTransaction}
          onClose={() => setSelectedTransaction(null)}
        />
      )}
    </main>
  );
}