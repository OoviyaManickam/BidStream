import type { Campaign } from '../../types'

export const KNOWN_CAMPAIGN_IDS = [
  'campaign-101', 'campaign-102', 'campaign-103', 'campaign-104', 'campaign-105',
  'campaign-106', 'campaign-107', 'campaign-108', 'campaign-109', 'campaign-110',
]

const NAMES: Record<string, string> = {
  'campaign-101': 'Campaign Alpha',
  'campaign-102': 'Campaign Bravo',
  'campaign-103': 'Campaign Charlie',
  'campaign-104': 'Campaign Delta',
  'campaign-105': 'Campaign Echo',
  'campaign-106': 'Campaign Foxtrot',
  'campaign-107': 'Campaign Golf',
  'campaign-108': 'Campaign Hotel',
  'campaign-109': 'Campaign India',
  'campaign-110': 'Campaign Juliet',
}

// daily budgets from docs/api.md seed table; remaining is a plausible snapshot
const DAILY: Record<string, number> = {
  'campaign-101': 1000, 'campaign-102': 800, 'campaign-103': 1200, 'campaign-104': 500,
  'campaign-105': 600, 'campaign-106': 2000, 'campaign-107': 750, 'campaign-108': 900,
  'campaign-109': 400, 'campaign-110': 1500,
}

const REMAINING: Record<string, number> = {
  'campaign-101': 850, 'campaign-102': 640, 'campaign-103': 1100, 'campaign-104': 347.2,
  'campaign-105': 402, 'campaign-106': 1980, 'campaign-107': 500, 'campaign-108': 870,
  'campaign-109': 118, 'campaign-110': 1490,
}

export const MOCK_CAMPAIGNS: Record<string, Campaign> = Object.fromEntries(
  KNOWN_CAMPAIGN_IDS.map((id) => [
    id,
    { id, name: NAMES[id], dailyBudget: DAILY[id], remainingBudget: REMAINING[id], active: true },
  ]),
)

export function mockCampaign(id: string): Campaign {
  return MOCK_CAMPAIGNS[id] ?? { id, name: id, dailyBudget: 0, remainingBudget: 0, active: false }
}
