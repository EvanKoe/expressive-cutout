import type { CardShape } from '../data/cards';
import type { IconName } from '../data/icons';
import { Icon } from './Icon';

interface ShapeIconProps {
  icon: IconName;
  shape: CardShape;
  /** Swaps the colours for use on a dark card. */
  inverse?: boolean;
}

/** A card icon sitting on one of the three Material Expressive shapes. */
export function ShapeIcon({ icon, shape, inverse = false }: ShapeIconProps) {
  const shapeColor = inverse ? 'text-primary-container' : 'text-on-primary-container';
  const shapeFill = inverse ? 'bg-primary-container' : 'bg-on-primary-container';
  const iconColor = inverse ? 'text-on-primary-container' : 'text-on-primary';

  return (
    <span className="relative grid size-[66px] shrink-0 place-items-center">
      {shape === 'scallop' && <Icon name="scallop" className={`absolute inset-0 size-full ${shapeColor}`} />}
      {shape === 'diamond' && <span className={`absolute size-[47px] rotate-45 rounded-[7px] ${shapeFill}`} />}
      {shape === 'circle' && <span className={`absolute size-[59px] rounded-full ${shapeFill}`} />}
      <Icon name={icon} className={`relative size-6 ${iconColor}`} />
    </span>
  );
}
