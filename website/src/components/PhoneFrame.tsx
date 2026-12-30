import type { PhoneImage } from '../lib/phoneImage';

interface PhoneFrameProps {
  image: PhoneImage;
  /** Set for screenshots visible without scrolling, so they are not lazy-loaded. */
  eager?: boolean;
  className?: string;
}

/** A screenshot inside a drawn phone bezel. The width comes from the caller, the height follows. */
export function PhoneFrame({ image, eager = false, className = '' }: PhoneFrameProps) {
  return (
    <div
      className={`aspect-[264/584] overflow-hidden rounded-[38px] border-[5px] border-on-surface bg-surface-container-low ${className}`}
    >
      <img
        src={image.src}
        srcSet={image.srcSet}
        width={image.width}
        height={image.height}
        alt={image.alt}
        loading={eager ? 'eager' : 'lazy'}
        decoding="async"
        className="size-full object-cover object-top"
      />
    </div>
  );
}
