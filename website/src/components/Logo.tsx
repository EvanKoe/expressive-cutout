import { ICONS } from '../data/icons';

interface LogoProps {
  className?: string;
}

/** The app mark: the island pill and its sparkle on a round primary-container badge. */
export function Logo({ className }: LogoProps) {
  return (
    <svg viewBox={ICONS.sparkle.viewBox} className={className} aria-hidden="true">
      <rect x="35" y="29" width="48" height="48" rx="24" className="fill-primary-container" />
      <rect x="46.25" y="47.09" width="25.41" height="11.9" rx="5.95" className="fill-primary" />
      <path d={ICONS.sparkle.d} className="fill-on-primary" />
    </svg>
  );
}
