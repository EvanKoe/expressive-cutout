import { ICONS, type IconName } from '../data/icons';

interface IconProps {
  name: IconName;
  className?: string;
}

/** A decorative inline icon that takes its colour from the surrounding text colour. */
export function Icon({ name, className }: IconProps) {
  const icon = ICONS[name];
  return (
    <svg viewBox={icon.viewBox} className={className} fill="currentColor" aria-hidden="true">
      <path d={icon.d} />
    </svg>
  );
}
