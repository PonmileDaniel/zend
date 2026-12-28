import { useNavigate } from "react-router-dom";
import {
  Home,
  Send,
  PiggyBank,
  Wallet,
  TrendingUp,
  CreditCard,
  Settings,
  PanelLeftClose,
  PanelLeftOpen,
  FlaskConical,
  X,
} from "lucide-react";

type SidebarProps = {
  isOpen: boolean;
  onToggle: () => void;
  isMobileOpen: boolean;
  onMobileClose: () => void;
  activeItem: string;
};

const navigationItems = [
  {
    label: "Home",
    icon: Home,
  },
  {
    label: "Send",
    icon: Send,
  },
  {
    label: "Save",
    icon: PiggyBank,
  },
  {
    label: "Borrow",
    icon: Wallet,
  },
  {
    label: "Invest",
    icon: TrendingUp,
  },
  {
    label: "Cards",
    icon: CreditCard,
  },
  {
    label: "Lab",
    icon: FlaskConical,
  },
];

export default function Sidebar({
  isOpen,
  onToggle,
  isMobileOpen,
  onMobileClose,
  activeItem,
}: SidebarProps) {
  const navigate = useNavigate();
  const routes: Record<string, string> = {
    Home: "/dashboard",
    Send: "/transfer",
    Lab: "/lab",
  };

  function renderSidebarContents(isMobile = false) {
    const expanded = isMobile || isOpen;

    return (
      <>
        <div
          className={`flex h-[72px] shrink-0 items-center border-b border-[#262626] ${
            expanded ? "justify-between px-5" : "justify-center"
          }`}
        >
          {expanded && (
            <span className="text-3xl font-extrabold tracking-[-0.08em]">
              ZEND
            </span>
          )}

          {isMobile ? (
            <button
              type="button"
              onClick={onMobileClose}
              className="flex h-9 w-9 items-center justify-center text-[#777] transition-colors hover:bg-[#1c1b1b] hover:text-white"
              aria-label="Close navigation menu"
            >
              <X size={20} />
            </button>
          ) : (
            <button
              type="button"
              onClick={onToggle}
              className="flex h-9 w-9 items-center justify-center text-[#777] transition-colors hover:bg-[#1c1b1b] hover:text-white"
              aria-label={isOpen ? "Collapse sidebar" : "Expand sidebar"}
            >
              {isOpen ? <PanelLeftClose size={18} /> : <PanelLeftOpen size={18} />}
            </button>
          )}
        </div>

        <nav className="flex-1 px-3 py-4">
          {navigationItems.map((item) => {
            const Icon = item.icon;
            const isActive = activeItem === item.label;

            return (
              <button
                key={item.label}
                type="button"
                onClick={() => {
                  const route = routes[item.label];
                  if (route) {
                    navigate(route);
                  }
                  if (isMobile) {
                    onMobileClose();
                  }
                }}
                title={!expanded ? item.label : undefined}
                aria-current={isActive ? "page" : undefined}
                className={`mb-1 flex w-full items-center py-3 text-left text-sm transition-colors ${
                  expanded ? "gap-3 px-4" : "justify-center px-0"
                } ${
                  isActive
                    ? "bg-[#35CF8A]/12 text-[#35CF8A]"
                    : "text-[#8f8f8f] hover:bg-[#1c1b1b] hover:text-white"
                }`}
              >
                <Icon size={18} strokeWidth={1.8} />
                {expanded && <span className="font-medium">{item.label}</span>}
              </button>
            );
          })}
        </nav>

        <div className="border-t border-[#262626] p-3">
          <button
            type="button"
            title={!expanded ? "Settings" : undefined}
            className={`flex w-full items-center py-3 text-sm text-[#8f8f8f] transition-colors hover:bg-[#1c1b1b] hover:text-white ${
              expanded ? "gap-3 px-4" : "justify-center px-0"
            }`}
          >
            <Settings size={18} />
            {expanded && <span>Settings</span>}
          </button>
        </div>
      </>
    );
  }

  return (
    <>
      <aside
        className={`hidden shrink-0 border-r border-[#262626] bg-[#0A0A0A] transition-all duration-300 lg:flex lg:flex-col ${
          isOpen ? "w-[220px]" : "w-[72px]"
        }`}
      >
        {renderSidebarContents()}
      </aside>

      {isMobileOpen && (
        <div className="fixed inset-0 z-50 lg:hidden">
          <button
            type="button"
            onClick={onMobileClose}
            className="absolute inset-0 bg-black/60"
            aria-label="Close navigation menu"
          />
          <aside
            id="mobile-sidebar"
            className="absolute inset-y-0 left-0 flex w-[280px] flex-col border-r border-[#262626] bg-[#0A0A0A] shadow-2xl"
          >
            {renderSidebarContents(true)}
          </aside>
        </div>
      )}
    </>
  );
}
