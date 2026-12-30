import type { IconName } from '../data/icons';
import { Icon } from './Icon';

interface PillLinkProps {
  href: string;
  label: string;
  icon: IconName;
  size: 'small' | 'medium' | 'large';
  /** The quieter surface-coloured variant, used next to a primary pill. */
  subtle?: boolean;
}

/** Padding, gap, text and icon size for each pill size. */
const SIZES = {
  small: { pill: 'h-9 gap-3 px-4 text-[15px]', icon: 'size-6' },
  medium: { pill: 'h-14 gap-2.5 px-5 text-[16px]', icon: 'size-[22px]' },
  large: { pill: 'h-[60px] gap-7 pl-6 pr-12 text-[22px]', icon: 'size-7' },
} as const;

/**
 * Widens the pill by 10px while it is pressed. Only a background layer grows, 5px per side, so
 * neighbouring buttons never move and the footer row never wraps.
 */
const STRETCH =
  'relative isolate before:absolute before:inset-y-0 before:inset-x-0 before:-z-10 before:rounded-full before:bg-inherit before:transition-[inset] before:duration-100 before:ease-expressive active:before:-inset-x-[5px] motion-reduce:before:transition-none';

/** A fully rounded link button with a leading icon. */
export function PillLink({ href, label, icon, size, subtle = false }: PillLinkProps) {
  const colors = subtle
    ? 'bg-surface-container-high text-on-surface hover:bg-surface-dim'
    : 'bg-primary-container text-on-primary-container hover:bg-primary-fixed-dim';
  return (
    <a
      href={href}
      target="_blank"
      rel="noopener"
      className={`inline-flex w-fit items-center rounded-full font-medium transition-colors duration-200 ${STRETCH} ${colors} ${SIZES[size].pill}`}
    >
      <Icon name={icon} className={SIZES[size].icon} />
      {label}
    </a>
  );
}
