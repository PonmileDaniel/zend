import { useEffect, useState } from "react";
import loffyImage from "../../assets/images/auth/loffy.jpeg";
import secondImage from "../../assets/images/auth/second-image.jpeg";
import thirdImage from "../../assets/images/auth/third-image.jpeg";

const slides = [
  {
    image: loffyImage,
    title: (
      <>
        Built to explore
        <br />
        financial systems.
      </>
    ),
    description:
      "Zend is a working fintech application and a hands-on journey into the engineering behind reliable financial services.",
  },
  {
    image: secondImage,
    title: (
      <>
        Real workflows.
        <br />
        Real engineering.
      </>
    ),
    description:
      "Build core banking experiences, then learn from the systems, trade-offs, and failure modes behind them.",
  },
  {
    image: thirdImage,
    title: (
      <>
        Learn by
        <br />
        experimenting.
      </>
    ),
    description:
      "Explore correctness, performance, observability, and resilience as Zend grows into a systems laboratory.",
  },
];

const SLIDE_DURATION = 15000;

export default function AuthVisual() {
  const [currentSlide, setCurrentSlide] = useState(0);

  useEffect(() => {
    const interval = setInterval(() => {
      setCurrentSlide((previousSlide) => (previousSlide + 1) % slides.length);
    }, SLIDE_DURATION);
    return () => clearInterval(interval);
  }, []);

  const currentSlideData = slides[currentSlide];

  return (
    <section className="relative hidden h-screen w-full overflow-hidden lg:flex lg:w-1/2">
      <div className="absolute inset-0">
        {slides.map((slide, index) => (
          <img
            key={slide.image}
            src={slide.image}
            alt={`Zend financial technology ${index + 1}`}
            className={`absolute inset-0 h-full w-full object-cover grayscale transition-opacity duration-1000 ${
              currentSlide === index ? "opacity-60" : "opacity-0"
            }`}
          />
        ))}

        <div className="absolute inset-0  bg-gradient-to-t from-[#131313] via-transparent to-transparent" />
      </div>

      {/* Slide Content */}

      <div className="relative z-10 mt-auto w-full max-w-lg px-12 py-12">
        <h2 className="text-4dxl font-semibold leading-tight tracking-tight">
          {currentSlideData.title}
        </h2>

        <p className="mt-5 max-w-md text-base leading-relaxed text-[#b5b5b5]">
          {currentSlideData.description}
        </p>

        {/* Indicators */}
        <div className="mt-8 flex items-center gap-2">
          {slides.map((_, index) => (
            <button
              key={index}
              type="button"
              aria-label={`Show slide ${index + 1}`}
              onClick={() => setCurrentSlide(index)}
              className={`h-2 transition-all duration-500 ${
                currentSlide === index ? "w-8 bg-[#35CF8A]" : "w-2 bg-[#444]"
              }`}
            />
          ))}
        </div>
      </div>
    </section>
  );
}
