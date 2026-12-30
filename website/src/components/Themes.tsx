import type { PhoneImage } from '../lib/phoneImage';
import { PhoneFrame } from './PhoneFrame';

interface ThemesProps {
  /** One screenshot per colour theme, left to right. */
  phones: readonly PhoneImage[];
}

/** Three screenshots in different Material You palettes. */
export function Themes({ phones }: ThemesProps) {
  return (
    <section id="themes" className="relative mt-24 lg:mt-[341px]">
      {/* Background tilted square */}
      <div
        className="pointer-events-none absolute left-[calc(50%-1196px)] top-[137px] -z-10 size-[1051px] origin-top-left -rotate-[54deg] rounded-[111px] bg-secondary-container max-lg:hidden"
        aria-hidden="true"
      />

      {/* Themed screenshots */}
      <div className="mx-auto flex max-w-[924px] flex-wrap justify-center gap-6 px-5 lg:gap-[49px]">
        {phones.map((phone) => (
          <PhoneFrame key={phone.src} image={phone} className="w-[min(40vw,262px)]" />
        ))}
      </div>
      <h2 className="mt-10 px-5 text-center font-title text-[20px] text-on-surface">
        Material Colors and fully customizable
      </h2>
    </section>
  );
}
