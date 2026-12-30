import { FEATURES } from '../data/features';
import type { PhoneImage } from '../lib/phoneImage';
import { InfoCard } from './InfoCard';
import { PhoneFrame } from './PhoneFrame';
import { SectionLabel } from './SectionLabel';

interface FeaturesProps {
  phone: PhoneImage;
}

/** The feature list next to a screenshot of the app. */
export function Features({ phone }: FeaturesProps) {
  return (
    <section id="features" className="mx-auto flex max-w-[1042px] flex-col items-center gap-12 px-5 lg:flex-row lg:items-start lg:justify-end lg:gap-[87px]">
      {/* App screenshot */}
      <PhoneFrame image={phone} className="w-[min(70vw,293px)] !aspect-[293/612] lg:mt-[17px]" />

      {/* Feature list */}
      <div className="w-full max-w-[502px]">
        <SectionLabel as="h2">Features</SectionLabel>
        <ul className="mt-[7px] flex flex-col gap-1.5">
          {FEATURES.map((feature) => (
            <InfoCard key={feature.title} item={feature} titleAs="h3" />
          ))}
        </ul>
      </div>
    </section>
  );
}
