/** The source repository on GitHub. */
export const REPO_URL = 'https://github.com/EvanKoe/expressive-cutout';

/** Always resolves to the newest release, so the site needs no rebuild when a version ships. */
export const DOWNLOAD_URL = `${REPO_URL}/releases/latest`;

/** The README section that explains every permission in full. */
export const PERMISSIONS_URL = `${REPO_URL}#permissions`;

/** The author's profiles, in footer order. */
export const SOCIAL_LINKS = [
  { label: 'GitHub', href: 'https://github.com/EvanKoe/', icon: 'github' },
  { label: 'LinkedIn', href: 'https://www.linkedin.com/in/evan-koehler-it/', icon: 'linkedin' },
  { label: 'dev.to', href: 'https://dev.to/evk_6713', icon: 'devto' },
] as const;

/** The author's other projects, shown as cards in the footer. */
export const OTHER_PROJECTS = [
  {
    label: 'E-Droid',
    description: 'F-Droid client in Material Expressive',
    href: 'https://github.com/EvanKoe/E-Droid/',
    icon: 'android',
  },
] as const;
