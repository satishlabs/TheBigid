import type { PostCategory, PostType } from '@/types'

export const TYPE_META: Record<PostType, { label: string; hint: string; verb: string }> = {
  GENERAL: { label: 'Idea', hint: 'A thought worth sharing', verb: 'Share an idea' },
  EVENT: { label: 'Event', hint: 'Something happening nearby', verb: 'Announce an event' },
  VISUAL: { label: 'Visual', hint: 'A photo or image story', verb: 'Post a visual' },
  QUESTION: { label: 'Question', hint: 'Ask the community', verb: 'Ask a question' },
  LINK: { label: 'Link', hint: 'Point people somewhere useful', verb: 'Share a link' },
}

export const CATEGORY_META: Record<PostCategory, { label: string; tone: string }> = {
  BIG: { label: 'Big', tone: 'big' },
  FUNNY: { label: 'Funny', tone: 'funny' },
  CASUAL: { label: 'Casual', tone: 'casual' },
  SERIOUS: { label: 'Serious', tone: 'serious' },
  SMALL: { label: 'Small', tone: 'small' },
  PROVOCATIVE: { label: 'Provocative', tone: 'provocative' },
  ____: { label: 'Custom', tone: 'custom' },
}

export function categoryLabel(category: PostCategory, custom?: string) {
  if (category === '____') return custom || 'Custom'
  return CATEGORY_META[category].label
}

export function firstUrl(text?: string) {
  return text?.match(/https?:\/\/[^\s]+/i)?.[0]
}

export { COUNTRIES } from '@/lib/places'
