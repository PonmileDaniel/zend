import { Activity, ArrowDown, ArrowRight, ArrowUpRight, Wallet } from "lucide-react";
import { Link } from "react-router-dom";

const galleryImages = [
  {
    src: "/images/home/lofi-station.jpeg",
    alt: "A woman taking a quiet moment in a city station",
    imageClass: "object-center [object-position:center_42%]",
  },
  {
    src: "/images/home/lofi-city.jpeg",
    alt: "A woman standing in a softly lit city at night",
    imageClass: "[object-position:58%_center]",
  },
  {
    src: "/images/home/lofi-gallery.jpeg",
    alt: "Two people pausing together in a gallery corridor",
    imageClass: "[object-position:55%_center]",
  },
  {
    src: "/images/home/lofi-blue-hour.jpeg",
    alt: "A woman sitting by the water at blue hour",
    imageClass: "[object-position:60%_center]",
  },
];

export default function Home() {
  return (
    <main className="min-h-screen overflow-hidden bg-[#131313] text-[#f5f5f2]">
      <header className="relative z-10 flex min-h-[72px] items-center justify-between border-b border-white/[0.08] px-5 sm:min-h-[86px] sm:px-[clamp(24px,7vw,112px)]">
        <Link to="/" className="text-[1.45rem] font-black text-white no-underline" aria-label="Zend home">
          ZEND<span className="text-[#35CF8A]">.</span>
        </Link>
        <nav className="flex items-center gap-4 text-[0.82rem] sm:gap-[clamp(20px,3vw,46px)]" aria-label="Main navigation">
          <a href="#experience" className="hidden text-[#d3d3d0] no-underline transition-colors hover:text-[#35CF8A] sm:inline">The Zend way</a>
          <Link to="/login" className="text-[#d3d3d0] no-underline transition-colors hover:text-[#35CF8A]">Log in</Link>
          <Link to="/signup" className="inline-flex items-center gap-2 border border-[#35CF8A]/40 px-3 py-2.5 text-[#35CF8A] no-underline transition-colors hover:bg-[#35CF8A]/10 sm:px-4">
            Get started <ArrowUpRight size={15} strokeWidth={1.8} />
          </Link>
        </nav>
      </header>

      <section className="mx-auto grid max-w-[1440px] grid-cols-1 items-center gap-[42px] px-[22px] py-[58px] sm:px-[clamp(24px,7vw,112px)] sm:py-[76px] lg:min-h-[min(690px,calc(100vh-86px))] lg:grid-cols-[minmax(0,0.88fr)_minmax(360px,1fr)] lg:gap-[clamp(42px,8vw,120px)] lg:pb-24 lg:pt-[76px]" aria-labelledby="home-title">
        <div className="max-w-[550px] pb-0 lg:pb-7">
          <p className="m-0 flex items-center gap-2.5 text-[0.7rem] font-semibold uppercase text-[#b6c4bb]"><span className="size-[7px] rounded-full bg-[#35CF8A] shadow-[0_0_14px_rgb(53_207_138_/_55%)]" /> Fintech in practice</p>
          <h1 id="home-title" className="mt-[27px] font-serif text-[clamp(3rem,13vw,4.4rem)] font-normal leading-[1.04] sm:text-[clamp(3rem,5.2vw,5.3rem)] lg:text-[clamp(2.8rem,6vw,4.1rem)]">Build the experience. <em className="font-normal text-[#35CF8A]">Understand the systems.</em></h1>
          <p className="mt-6 max-w-[460px] text-[0.9rem] leading-[1.8] text-[#aaa9a5] sm:text-[0.96rem]">
            Zend is a working fintech application and a place to learn the
            engineering behind it: accounts, authentication, transfers, and
            the challenges of making financial systems reliable.
          </p>
          <div className="mt-8 flex flex-wrap items-center gap-[25px]">
            <Link to="/signup" className="inline-flex min-h-[52px] items-center justify-center gap-[22px] bg-[#35CF8A] px-5 text-[0.83rem] font-bold text-[#07140d] no-underline transition duration-200 hover:-translate-y-0.5 hover:bg-[#64e7a9]">
              Explore the application <ArrowRight size={17} strokeWidth={1.8} />
            </Link>
            <a href="#experience" className="inline-flex items-center gap-2 text-[0.82rem] text-[#d3d3d0] no-underline transition-colors hover:text-[#35CF8A]">
              The bigger picture <ArrowDown size={15} strokeWidth={1.8} />
            </a>
          </div>
          <div className="mt-8 flex items-center gap-2.5 text-[0.75rem] text-[#888b86] sm:mt-[47px]">
            <Activity size={18} strokeWidth={1.6} className="shrink-0 text-[#35CF8A]" />
            <span>Built to learn, test, and improve.</span>
          </div>
        </div>

        <div className="relative h-[min(125vw,570px)] min-h-[390px] w-[calc(100%-12px)] justify-self-end sm:h-[520px] sm:min-h-[400px] lg:h-[min(600px,67vh)] lg:min-h-[420px] lg:max-w-[530px] lg:justify-self-stretch">
          <span aria-hidden="true" className="absolute -right-3 -top-3 z-0 h-[78%] w-[76%] border border-[#35CF8A]/30 sm:-right-[18px] sm:-top-[18px]" />
          <img
            src="/images/home/lofi-library.jpeg"
            alt="A person relaxing in a warmly lit library cafe"
            className="relative z-[1] block size-full object-cover [object-position:center_54%] brightness-[0.82] saturate-[0.78]"
          />
          <div className="absolute -right-2 bottom-6 z-[2] flex min-w-[min(270px,calc(100%-22px))] items-center gap-3 border border-white/10 bg-[#131313]/95 px-[17px] py-[15px] shadow-[0_12px_36px_rgb(0_0_0_/_25%)] backdrop-blur-xl sm:bottom-[35px] sm:right-[-12px] sm:min-w-[245px] lg:right-[-25px] lg:min-w-[270px]">
            <span className="grid size-9 shrink-0 place-items-center bg-[#35CF8A]/10 text-[#35CF8A]"><Wallet size={17} strokeWidth={1.7} /></span>
            <span><strong className="block text-[0.77rem] font-semibold">Fintech, explored hands-on</strong><small className="mt-1 block text-[0.68rem] text-[#898985]">A product and a learning journey</small></span>
            <span className="ml-auto flex h-[18px] items-end gap-[3px]" aria-hidden="true">
              <i className="h-[7px] w-[3px] bg-[#35CF8A]" /><i className="h-[15px] w-[3px] bg-[#35CF8A]" /><i className="h-[11px] w-[3px] bg-[#35CF8A]" /><i className="h-[7px] w-[3px] bg-[#35CF8A]" />
            </span>
          </div>
          <span className="absolute -bottom-[29px] right-0 text-[0.65rem] text-[#888b86]">01 / 05</span>
        </div>
      </section>

      <section className="border-t border-white/[0.08] bg-[#171717] px-[22px] py-[68px] sm:px-[clamp(24px,7vw,112px)] sm:py-[86px]" id="experience" aria-labelledby="experience-title">
        <div className="mx-auto mb-[25px] flex max-w-[1216px] flex-col gap-8 sm:mb-[34px] sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="m-0 flex items-center gap-2.5 text-[0.7rem] font-semibold uppercase text-[#b6c4bb]"><span className="size-[7px] rounded-full bg-[#35CF8A] shadow-[0_0_14px_rgb(53_207_138_/_55%)]" /> Product meets practice</p>
            <h2 id="experience-title" className="mt-[15px] max-w-[670px] font-serif text-[clamp(2.45rem,10vw,3.2rem)] font-normal leading-[1.04] sm:text-[clamp(2.4rem,4vw,3.65rem)]">A working app. <em className="font-normal text-[#35CF8A]">An ongoing experiment.</em></h2>
          </div>
          <p className="mt-4 mb-[6px] max-w-[360px] text-[0.85rem] leading-[1.75] text-[#999995] sm:mt-0">Core banking workflows are the foundation. Zend Laboratory is the next step: exploring performance, observability, resilience, and financial correctness through experiments.</p>
        </div>
        <div className="mx-auto grid max-w-[1216px] grid-cols-2 gap-2.5 md:grid-cols-[1.08fr_0.8fr_1.2fr_0.82fr] md:gap-3.5" aria-label="A quieter view of everyday life">
          {galleryImages.map((image, index) => (
            <figure className="relative m-0 h-[min(58vw,310px)] overflow-hidden bg-[#1a181a] md:h-[245px] lg:h-[300px]" key={image.src}>
              <img src={image.src} alt={image.alt} loading="lazy" className={`block size-full object-cover brightness-[0.8] saturate-[0.72] transition duration-500 hover:scale-[1.035] hover:brightness-[0.95] hover:saturate-100 ${image.imageClass}`} />
              <figcaption className="absolute bottom-[11px] right-3 text-[0.66rem] text-white/80">0{index + 2}</figcaption>
            </figure>
          ))}
        </div>
      </section>

      <section className="flex flex-wrap items-center justify-start gap-x-[22px] gap-y-[17px] border-y border-white/[0.08] px-[22px] py-[22px] sm:justify-between sm:px-[clamp(24px,7vw,112px)] sm:py-7" aria-label="Zend project themes">
        <p className="m-0 flex w-[calc(100%-60px)] items-center gap-3 text-[0.77rem] text-[#d6d6d2] sm:w-auto"><span className="text-[0.65rem] text-[#35CF8A]">01</span> Build core financial flows</p>
        <p className="m-0 flex w-[calc(100%-60px)] items-center gap-3 text-[0.77rem] text-[#d6d6d2] sm:w-auto"><span className="text-[0.65rem] text-[#35CF8A]">02</span> Study correctness and reliability</p>
        <p className="m-0 flex w-[calc(100%-60px)] items-center gap-3 text-[0.77rem] text-[#d6d6d2] sm:w-auto"><span className="text-[0.65rem] text-[#35CF8A]">03</span> Grow into measured experiments</p>
        <Link to="/signup" className="ml-auto grid size-[38px] shrink-0 place-items-center border border-[#3c5447] text-[#35CF8A] transition-colors hover:bg-[#35CF8A]/10 sm:ml-0" aria-label="Get started with Zend"><ArrowUpRight size={19} /></Link>
      </section>

      <footer className="flex flex-wrap items-center justify-between gap-5 px-[22px] pb-[30px] pt-[25px] sm:px-[clamp(24px,7vw,112px)] sm:py-7">
        <Link to="/" className="text-[1.05rem] font-black text-white no-underline" aria-label="Zend home">ZEND<span className="text-[#35CF8A]">.</span></Link>
        <p className="order-3 m-0 w-full text-[0.68rem] text-[#858581] sm:order-none sm:w-auto">An independent fintech learning and experimentation project.</p>
        <span className="ml-auto text-[0.68rem] text-[#858581]">Not a real-money banking service</span>
      </footer>
    </main>
  );
}