import { getImage } from 'astro:assets';
import type { ImageMetadata } from 'astro';

/** A screenshot already optimised at build time, ready for a plain `<img>`. */
export interface PhoneImage {
  src: string;
  srcSet: string;
  width: number;
  height: number;
  alt: string;
}

/** The widest a phone frame is ever drawn, in CSS pixels. */
const DISPLAY_WIDTH = 300;

/**
 * Converts a screenshot to WebP at 1x and 2x of [DISPLAY_WIDTH]. React components cannot use
 * Astro's `<Image>`, so the page resolves images here and passes the result down as props.
 */
export async function phoneImage(source: ImageMetadata, alt: string): Promise<PhoneImage> {
  const height = Math.round((DISPLAY_WIDTH * source.height) / source.width);
  const image = await getImage({
    src: source,
    width: DISPLAY_WIDTH,
    height,
    densities: [1, 2],
    format: 'webp',
  });
  return { src: image.src, srcSet: image.srcSet.attribute, width: DISPLAY_WIDTH, height, alt };
}
