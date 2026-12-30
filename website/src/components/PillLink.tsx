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

/** A fully rounded link button with a leading icon. */
export function PillLink({ href, label, icon, size, subtle = false }: PillLinkProps) {
  const colors = subtle
    ? 'bg-surface text-on-surface'
    : 'bg-primary-container text-on-primary-container';
  return (
    <a
      href={href}
      target="_blank"
      rel="noopener"
      className={`inline-flex w-fit items-center rounded-full font-medium ${colors} ${SIZES[size].pill}`}
    >
      <Icon name={icon} className={SIZES[size].icon} />
      {label}
    </a>
  );
}
