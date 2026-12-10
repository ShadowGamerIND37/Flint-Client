// The release notes live in releaseNotes.json so the in-game runtime (game-runtime/) bundles the
// same text for its "What's new" card.
import notes from "./releaseNotes.json";

/**
 * `page_url`: the fixed GitHub release tag for this version. Historical cover art is bundled locally; release feeds no longer load storefront-hosted images.
 */
export type ReleaseNote = {
  version: string;
  date: string;
  page_url: string;
  title: string;
  summary: string;
  image?: { url: string; width: number; height: number; alt: string };
  points: string[];
};

export const RELEASE_NOTES: ReleaseNote[] = notes;
