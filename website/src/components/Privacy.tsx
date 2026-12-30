import { Icon } from './Icon';
import { SectionLabel } from './SectionLabel';

/** The promises shown as chips under the privacy statement. */
const PROMISES = ['No accounts', 'No analytics', 'No tracking'] as const;

/** The privacy statement card. */
export function Privacy() {
  return (
    <section id="privacy" className="mx-auto mt-24 max-w-[1042px] px-5 lg:mt-[248px]">
      <SectionLabel as="p">Privacy</SectionLabel>
      <div className="mt-[7px] flex flex-col items-center gap-10 rounded-[48px] bg-on-primary-fixed px-8 py-12 md:flex-row md:justify-between md:py-[44px] md:pl-[56px] md:pr-[52px]">
        {/* Statement */}
        <div className="max-w-[520px]">
          <h2 className="font-title text-[clamp(34px,7vw,53px)] leading-[1.17] text-on-primary">
            Everything stays <br className="max-md:hidden" />
            on your phone.
          </h2>
          <p className="mt-5 text-[18px] leading-[26px] text-secondary-container">
            Expressive Cutout has no internet permission at all, so nothing can be uploaded. What it
            reads is drawn on the island, then dropped.
          </p>
          <ul className="mt-11 flex flex-wrap gap-2">
            {PROMISES.map((promise) => (
              <li
                key={promise}
                className="flex h-10 items-center gap-2 rounded-full bg-on-primary-container pl-3.5 pr-[18px] text-[16px] text-primary-container"
              >
                <Icon name="check" className="size-5" />
                {promise}
              </li>
            ))}
          </ul>
        </div>

        {/* Shield badge */}
        <div className="relative grid size-[200px] shrink-0 place-items-center md:size-[253px]">
          <Icon name="scallop" className="absolute inset-0 size-full text-primary" />
          <Icon name="shield_lock" className="relative size-[44%] text-primary-container" />
        </div>
      </div>
    </section>
  );
}
