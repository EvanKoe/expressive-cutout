import type { CardItem } from '../data/cards';
import { Icon } from './Icon';
import { ShapeIcon } from './ShapeIcon';

interface InfoCardProps {
  item: CardItem;
  /** Heading level of the title, so each list fits the outline of its section. */
  titleAs: 'h3' | 'h4';
  /** Turns the card into a highlighted link. */
  href?: string;
}

/**
 * One row of a grouped list. Corners follow the app's grouped shape: the first and last rows
 * of a list get the large radius, the rows in between stay almost square.
 */
export function InfoCard({ item, titleAs: Title, href }: InfoCardProps) {
  const isLink = href !== undefined;
  const content = (
    <>
      <ShapeIcon icon={item.icon} shape={item.shape} inverse={isLink} />
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-1">
          <Title className={`font-title text-[22px] leading-tight ${isLink ? 'text-on-primary' : 'text-on-surface'}`}>
            {item.title}
          </Title>
          {item.optional && (
            <span className="rounded-full bg-secondary-container px-2.5 py-1 text-[11px] font-medium leading-4 text-on-primary-container">
              Optional
            </span>
          )}
        </div>
        <p className={`mt-1.5 text-[13px] leading-4 ${isLink ? 'text-secondary-container' : 'text-on-surface-variant'}`}>
          {item.description}
        </p>
      </div>
      {isLink && <Icon name="arrow_outward" className="mr-2 size-6 shrink-0 text-primary-container" />}
    </>
  );
  const layout = 'flex min-h-[92px] items-center gap-4 py-3 pl-4 pr-5';

  return (
    <li
      className={`overflow-hidden rounded-[5px] first:rounded-t-[35px] last:rounded-b-[35px] ${
        isLink ? 'bg-on-primary-container' : 'bg-surface-container-low'
      }`}
    >
      {isLink ? (
        <a href={href} target="_blank" rel="noopener" className={`${layout} outline-primary-container -outline-offset-4`}>
          {content}
        </a>
      ) : (
        <div className={layout}>{content}</div>
      )}
    </li>
  );
}
