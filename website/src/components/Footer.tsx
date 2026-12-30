import { OTHER_PROJECTS, SOCIAL_LINKS } from '../data/links';
import { SITE } from '../data/site';
import { Icon } from './Icon';
import { Logo } from './Logo';
import { PillLink } from './PillLink';
import { ShapeIcon } from './ShapeIcon';

/** The closing block: brand and credits on the left, the author's links on the right. */
export function Footer() {
  return (
    <footer className="mt-24 rounded-t-[40px] bg-on-primary-fixed lg:mt-[145px] lg:rounded-t-[64px]">
      <div className="mx-auto flex max-w-[1512px] flex-col gap-14 px-6 py-14 lg:flex-row lg:justify-between lg:px-[119px] lg:pb-[64px] lg:pt-[68px]">
        {/* Brand and credits */}
        <div className="flex flex-col">
          <div className="flex items-center gap-3.5">
            <Logo className="size-12" />
            <p className="font-title text-[24px] font-medium text-on-primary">{SITE.name}</p>
          </div>
          <p className="mt-4 max-w-[300px] text-[16px] leading-[22px] text-secondary-container">{SITE.tagline}</p>
          <p className="mt-10 text-[13px] leading-[22px] text-secondary-fixed-dim lg:mt-auto">
            Made by {SITE.author}
            <br />
            Free software under {SITE.license}
          </p>
        </div>

        {/* Author links */}
        <div className="w-full max-w-[420px]">
          <h2 className="font-title text-[20px] font-medium text-on-primary">Find me</h2>
          <ul className="mt-5 flex flex-wrap gap-2">
            {SOCIAL_LINKS.map((link) => (
              <li key={link.href}>
                <PillLink href={link.href} label={link.label} icon={link.icon} size="medium" />
              </li>
            ))}
          </ul>

          <h2 className="mt-10 font-title text-[20px] font-medium text-on-primary">My other projects</h2>
          <ul className="mt-4 flex flex-col gap-2">
            {OTHER_PROJECTS.map((project) => (
              <li key={project.href}>
                <a
                  href={project.href}
                  target="_blank"
                  rel="noopener"
                  className="flex min-h-[92px] items-center gap-4 rounded-[35px] bg-on-primary-container py-3 pl-5 pr-7"
                >
                  <ShapeIcon icon={project.icon} shape="scallop" inverse />
                  <span className="min-w-0 flex-1">
                    <span className="block font-title text-[21px] leading-tight text-on-primary">{project.label}</span>
                    <span className="mt-1.5 block text-[13px] leading-4 text-secondary-container">
                      {project.description}
                    </span>
                  </span>
                  <Icon name="arrow_outward" className="size-6 shrink-0 text-primary-container" />
                </a>
              </li>
            ))}
          </ul>
        </div>
      </div>
    </footer>
  );
}
