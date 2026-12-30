import type { CardItem } from './cards';

/** What the island can show, in display order. */
export const FEATURES: readonly CardItem[] = [
  {
    icon: 'music',
    shape: 'scallop',
    title: 'Music',
    description: 'Shows and lets you control the music that you listen to',
  },
  {
    icon: 'notifications',
    shape: 'diamond',
    title: 'Notifications',
    description: 'Access your notification at a glance',
  },
  {
    icon: 'timer',
    shape: 'circle',
    title: 'Timers',
    description: 'Keep an eye on your ongoing timer',
  },
  {
    icon: 'download_progress',
    shape: 'scallop',
    title: 'Downloads',
    description: 'Never lose track of your downloads anymore',
  },
  {
    icon: 'call',
    shape: 'diamond',
    title: 'Phone calls',
    description: 'Answer, decline and hang up calls straight from your cutout',
  },
  {
    icon: 'widgets',
    shape: 'circle',
    title: 'Widgets',
    description: 'Clock, battery, network and many more stay in your cutout',
  },
];
