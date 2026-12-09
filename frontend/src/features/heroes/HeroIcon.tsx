import { useState } from 'react'
import { cn } from '@/lib/utils'

const SIZES = {
  sm: 'size-8 text-xs',
  md: 'size-12 text-sm',
  lg: 'size-16 text-base',
} as const

export interface HeroIconProps {
  name: string
  imageUrl?: string | null
  size?: keyof typeof SIZES
  /** Hide from assistive tech when the hero name is already shown next to the icon. */
  decorative?: boolean
  className?: string
}

function initials(name: string) {
  const parts = name.trim().split(/[\s-]+/).filter(Boolean)
  return (parts.length > 1 ? parts[0][0] + parts[1][0] : name.trim().slice(0, 2)).toUpperCase()
}

/** Square hero portrait. Falls back to the hero's initials when there is no image or it fails to load. */
export function HeroIcon({ name, imageUrl, size = 'md', decorative = false, className }: HeroIconProps) {
  // Remember which URL failed, so a new imageUrl gets a fresh attempt.
  const [failedUrl, setFailedUrl] = useState<string | null>(null)
  const showImage = !!imageUrl && imageUrl !== failedUrl
  const box = cn('inline-flex shrink-0 items-center justify-center overflow-hidden rounded-md bg-muted', SIZES[size], className)

  if (showImage) {
    return (
      <span className={box}>
        <img
          src={imageUrl}
          alt={decorative ? '' : name}
          loading="lazy"
          decoding="async"
          className="size-full object-cover"
          onError={() => setFailedUrl(imageUrl)}
        />
      </span>
    )
  }
  return (
    <span
      className={cn(box, 'font-semibold text-muted-foreground')}
      {...(decorative ? { 'aria-hidden': true } : { role: 'img', 'aria-label': name })}
    >
      {initials(name)}
    </span>
  )
}
