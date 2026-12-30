import type { IconName } from './icons';

/** The Material Expressive shape drawn behind a card icon. */
export type CardShape = 'scallop' | 'diamond' | 'circle';

/** One row of a feature or permission list. */
export interface CardItem {
  icon: IconName;
  shape: CardShape;
  title: string;
  description: string;
  /** Marks a permission the app works without. */
  optional?: boolean;
}
