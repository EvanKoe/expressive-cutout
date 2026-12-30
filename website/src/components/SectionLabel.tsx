import type { ReactNode } from 'react';

interface SectionLabelProps {
  as: 'h2' | 'h3' | 'p';
  children: ReactNode;
}

/** The small pill that names a section or a column. */
export function SectionLabel({ as: Tag, children }: SectionLabelProps) {
  return (
    <Tag className="mx-auto w-fit rounded-full bg-surface-container-low px-12 py-1.5 font-title text-[19px] leading-[26px] text-on-surface">
      {children}
    </Tag>
  );
}
