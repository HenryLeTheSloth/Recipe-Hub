import { api } from './http'
import type { IngredientGroup } from './catalog'
import type { Unit } from '@/utils/units'

export interface BowlItem {
  ingredientId: number
  name: string
  emoji: string | null
  group: IngredientGroup
  quantity: number
  unit: Unit
}
export interface Bowl { id: number; name: string; items: BowlItem[]; updatedAt: string }
export interface BowlSummary { id: number; name: string; itemCount: number; lastScore: number | null; updatedAt: string }

export type SuggestionAction = 'ADD' | 'REMOVE' | 'ADJUST'
export interface Suggestion {
  action: SuggestionAction
  ingredient: string
  ingredientId: number | null
  emoji: string | null
  quantity: number | null
  unit: Unit | null
  reason: string
}
export type IssueType = 'PROPORTION' | 'CONFLICT' | 'MISSING'
export interface AiReview {
  id: number
  status: 'SUCCESS' | 'FAILED'
  score: number | null
  summary: string | null
  issues: { type: IssueType; message: string }[]
  suggestions: Suggestion[]
  dishIdeas: { name: string; description: string | null }[]
  model: string | null
  createdAt: string
}
export interface AiQuota { used: number; limit: number }

export const listBowls = () => api<BowlSummary[]>('/bowls')
export const createBowl = (name: string) => api<Bowl>('/bowls', { method: 'POST', json: { name } })
export const getBowl = (id: number) => api<Bowl>(`/bowls/${id}`)
export const saveBowl = (id: number, name: string, items: BowlItem[]) =>
  api<Bowl>(`/bowls/${id}`, {
    method: 'PUT',
    json: { name, items: items.map(({ ingredientId, quantity, unit }) => ({ ingredientId, quantity, unit })) },
  })
export const deleteBowl = (id: number) => api<void>(`/bowls/${id}`, { method: 'DELETE' })
export const reviewBowl = (id: number) => api<AiReview>(`/bowls/${id}/reviews`, { method: 'POST' })
export const listReviews = (id: number) => api<AiReview[]>(`/bowls/${id}/reviews`)
export const getQuota = () => api<AiQuota>('/me/ai-quota')
export const bowlToRecipe = (id: number) => api<{ id: number; slug: string }>(`/bowls/${id}/recipe`, { method: 'POST' })
