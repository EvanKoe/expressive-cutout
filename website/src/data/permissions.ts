import type { CardItem } from './cards';

/** Permissions the user grants by hand in the app, in display order. */
export const USER_GRANTED_PERMISSIONS: readonly CardItem[] = [
  {
    icon: 'notifications_active',
    shape: 'scallop',
    title: 'Notification access',
    description:
      'Shows your notifications in the island, and lets the music tile see and control playback',
  },
  {
    icon: 'accessibility',
    shape: 'diamond',
    title: 'Accessibility service',
    description:
      'Draws the island over other apps and sees which app is in front, nothing more',
  },
  {
    icon: 'battery',
    shape: 'circle',
    title: 'Battery exemption',
    description: 'Keeps battery optimisation from stopping the app',
    optional: true,
  },
  {
    icon: 'send',
    shape: 'scallop',
    title: 'Post notifications',
    description: 'Only used to send yourself test notifications',
    optional: true,
  },
  {
    icon: 'phone_in_talk',
    shape: 'diamond',
    title: 'Phone state',
    description:
      'Tells if a call is ringing, connected or over. No number, no caller, no call log',
    optional: true,
  },
  {
    icon: 'terminal',
    shape: 'circle',
    title: 'Shizuku',
    description:
      'Hides status bar icons, and shows when an app uses the camera, mic or location',
    optional: true,
  },
];

/** Permissions Android grants at install time, without a prompt. */
export const ANDROID_GRANTED_PERMISSIONS: readonly CardItem[] = [
  {
    icon: 'vibration',
    shape: 'scallop',
    title: 'Vibration',
    description: 'Haptic feedback in the app and on the cutout',
  },
  {
    icon: 'volume_up',
    shape: 'diamond',
    title: 'Audio settings',
    description:
      'Runs the Mute and Speaker buttons during a call. It cannot record anything',
  },
  {
    icon: 'network',
    shape: 'circle',
    title: 'Network state',
    description:
      'Sees if you are connected, for the Wi-Fi event. It cannot access the internet',
  },
  {
    icon: 'wifi_tethering',
    shape: 'scallop',
    title: 'Wi-Fi state',
    description: 'Read-only, to know when your hotspot turns on or off',
  },
  {
    icon: 'apps',
    shape: 'diamond',
    title: 'App list visibility',
    description: 'Lists the apps that have a launcher icon, for the per-app settings',
  },
];
