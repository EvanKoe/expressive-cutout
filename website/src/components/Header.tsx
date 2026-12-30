import { DOWNLOAD_URL, REPO_URL } from '../data/links';
import { SITE } from '../data/site';
import { Logo } from './Logo';
import { PillLink } from './PillLink';

/** The top bar: brand on the left, project facts and the two main links on the right. */
export function Header() {
  return (
    <header className="sticky top-0 z-50 flex items-center justify-between gap-4 bg-surface-container-lowest/87 px-5 py-7 backdrop-blur-[20px] sm:pl-[35px] sm:pr-[52px]">
      {/* Brand */}
      <a href={import.meta.env.BASE_URL} className="flex items-center gap-7">
        <Logo className="size-12" />
        <span className="font-title text-[22px] font-medium text-on-surface max-sm:sr-only">{SITE.name}</span>
      </a>

      {/* Facts and links */}
      <nav aria-label="Project links" className="flex items-center gap-4">
        <p className="mr-4 flex items-center gap-7 text-[15px] text-on-surface-variant max-lg:hidden">
          Kotlin
          <span className="size-[5px] rounded-full bg-primary-container" aria-hidden="true" />
          {SITE.license}
        </p>
        <span className="max-[420px]:hidden">
          <PillLink href={REPO_URL} label="GitHub" icon="github" size="small" subtle />
        </span>
        <PillLink href={DOWNLOAD_URL} label="Download" icon="download" size="small" />
      </nav>
    </header>
  );
}
