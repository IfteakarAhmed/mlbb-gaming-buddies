import type { HeroRole } from '@/api/client'

export const HERO_ROLES: readonly HeroRole[] = ['TANK', 'FIGHTER', 'ASSASSIN', 'MAGE', 'MARKSMAN', 'SUPPORT']

export const HERO_ROLE_LABELS: Record<HeroRole, string> = {
  TANK: 'Tank',
  FIGHTER: 'Fighter',
  ASSASSIN: 'Assassin',
  MAGE: 'Mage',
  MARKSMAN: 'Marksman',
  SUPPORT: 'Support',
}
