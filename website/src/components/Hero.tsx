import { DOWNLOAD_URL } from '../data/links';
import { SITE } from '../data/site';
import type { PhoneImage } from '../lib/phoneImage';
import { Icon } from './Icon';
import { PhoneFrame } from './PhoneFrame';
import { PillLink } from './PillLink';

interface HeroProps {
  /** The screenshots shown side by side, left to right. */
  phones: readonly PhoneImage[];
}

/** The opening block: the poster title, the tagline, the download button and two screenshots. */
export function Hero({ phones }: HeroProps) {
  return (
    <section className="relative">
      {/* Background blob */}
      <Icon
        name="blob"
        className="pointer-events-none absolute left-[calc(50%+78px)] top-[131px] -z-10 w-[1382px] max-w-none text-primary-container max-xl:hidden"
      />

      <div className="mx-auto flex max-w-[1340px] flex-col items-center gap-16 px-5 pb-24 pt-10 xl:flex-row xl:justify-between xl:gap-8 xl:px-[30px] xl:pb-[318px] xl:pt-[122px]">
        {/* Title and call to action */}
        <div className="flex w-fit flex-col max-xl:items-center max-xl:text-center xl:pt-[84px]">
          {/* The poster word is drawn with CSS content so crawlers read the h1 as "Expressive Cutout" only */}
          <h1 className="text-on-surface">
            <span className="block font-title text-[clamp(50px,12.5vw,101px)] leading-[0.9]">Expressive</span>
            <span className="sr-only"> Cutout</span>
            <span
              className="mt-[0.1em] flex items-center gap-[0.07em] font-poster text-[clamp(72px,18vw,154px)] leading-[0.78] before:content-['CUT'] after:content-['UT'] max-xl:justify-center"
              aria-hidden="true"
            >
              <span className="grid h-[0.607em] w-[1.417em] place-items-center rounded-full border-[0.035em] border-primary bg-on-primary-fixed">
                <span className="size-[0.375em] rounded-full bg-primary" />
              </span>
            </span>
          </h1>
          <p className="mt-11 max-w-[490px] text-[20px] leading-6 text-on-surface-variant">{SITE.tagline}</p>
          <div className="mt-14 xl:ml-[108px]">
            <PillLink href={DOWNLOAD_URL} label="Download APK" icon="download" size="large" />
          </div>
        </div>

        {/* Screenshots */}
        <div className="flex gap-4 sm:gap-[30px] xl:mr-[10px]">
          {phones.map((phone) => (
            <PhoneFrame key={phone.src} image={phone} eager className="w-[min(42vw,264px)]" />
          ))}
        </div>
      </div>
    </section>
  );
}
