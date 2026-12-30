import type { CardItem } from '../data/cards';
import { PERMISSIONS_URL } from '../data/links';
import { ANDROID_GRANTED_PERMISSIONS, USER_GRANTED_PERMISSIONS } from '../data/permissions';
import { Icon } from './Icon';
import { InfoCard } from './InfoCard';
import { SectionLabel } from './SectionLabel';

/** The link card that closes the second column. */
const DETAILS_CARD: CardItem = {
  icon: 'shield',
  shape: 'circle',
  title: 'Permission details',
  description: 'Read what each one does, in full, on GitHub',
};

/** Every permission the app holds, split by who grants it. */
export function Permissions() {
  return (
    <section id="permissions" className="relative mt-11">
      {/* Background scallop */}
      <Icon
        name="scallop"
        className="pointer-events-none absolute left-[calc(50%+264px)] top-[-105px] -z-10 size-[700px] text-primary-container max-lg:hidden"
      />

      <h2 className="sr-only">Permissions</h2>
      <div className="mx-auto grid max-w-[1042px] gap-x-[29px] gap-y-10 px-5 lg:grid-cols-2">
        {/* Granted by the user */}
        <div>
          <SectionLabel as="h3">You grant these</SectionLabel>
          <ul className="mt-3 flex flex-col gap-1.5">
            {USER_GRANTED_PERMISSIONS.map((permission) => (
              <InfoCard key={permission.title} item={permission} titleAs="h4" />
            ))}
          </ul>
        </div>

        {/* Granted by Android */}
        <div>
          <SectionLabel as="h3">Granted by Android</SectionLabel>
          <ul className="mt-3 flex flex-col gap-1.5">
            {ANDROID_GRANTED_PERMISSIONS.map((permission) => (
              <InfoCard key={permission.title} item={permission} titleAs="h4" />
            ))}
            <InfoCard item={DETAILS_CARD} titleAs="h4" href={PERMISSIONS_URL} />
          </ul>
        </div>
      </div>
    </section>
  );
}
