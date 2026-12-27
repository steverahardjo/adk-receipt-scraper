export type ChatRole = 'user' | 'assistant'

export interface ChatMessage {
  id: string
  role: ChatRole
  body: string
  timestamp: string
}

export interface ConversationSummary {
  id: string
  title: string
  updatedAt: string
  preview: string
  active?: boolean
}

export interface PromptStarter {
  id: string
  label: string
  prompt: string
}

export const sampleConversation: ChatMessage[] = [
  {
    id: 'm1', role: 'user', timestamp: 'Today, 09:14',
    body: 'Where did most of my dining spend go this month? I want to cut back without giving up coffee.',
  },
  {
    id: 'm2', role: 'assistant', timestamp: 'Today, 09:14',
    body: `Dining is **$412.50** in December so far, 30% of total spend.

- **GoFood** — $172.50 across 2 orders (the Sushi Tei dinner is the biggest single day at $184.00).
- **Coffee** — $12.05 across 5 visits, mostly Blue Bottle and Kopi Kenangan.
- **Restaurants** — $121.75 across 3 visits.

You are still **$87.50 under** your $500 dining cap for the month. The easiest saving is one fewer delivery order per week, which would bring dining to roughly $370 and keep your morning coffee.`,
  },
  {
    id: 'm3', role: 'user', timestamp: 'Today, 09:15',
    body: 'What would that do to my net worth by March?',
  },
  {
    id: 'm4', role: 'assistant', timestamp: 'Today, 09:15',
    body: `At the current pace, net worth is **$42,850.00** and grew **+1.0% over the last 7 days**.

` +
      `Moving $150/month from dining into your **Emergency fund** goal would:
- Keep the goal **on pace** for Jun 2027 (currently 57% funded).
- Lift projected net worth in March by about **$450**, before any market movement.`,
  },
]

export const sampleConversations: ConversationSummary[] = [
  { id: 'conv1', title: 'Trimming dining spend', updatedAt: '09:15', preview: 'Moving $150/month into Emergency fund…', active: true },
  { id: 'conv2', title: 'Emergency fund pace', updatedAt: 'Yesterday', preview: 'The goal is on pace for June 2027.' },
  { id: 'conv3', title: 'Visa card payoff options', updatedAt: '11 Dec', preview: 'Compare snowball and avalanche on the $1,840 balance.' },
  { id: 'conv4', title: 'December budget review', updatedAt: '9 Dec', preview: 'Groceries are 78% of cap with 18 days left.' },
]

export const promptStarters: PromptStarter[] = [
  { id: 'p1', label: 'Where did my money go?', prompt: 'Where did most of my spending go this month?' },
  { id: 'p2', label: 'Can I afford a trip?', prompt: 'Can I afford a $2,500 trip to Japan in September?' },
  { id: 'p3', label: 'Review my budgets', prompt: 'Review my December budgets and flag what needs attention.' },
  { id: 'p4', label: 'Explain my net worth', prompt: 'Explain what moved my net worth this week.' },
]

export interface AiContextItem {
  label: string
  value: string
  tone?: 'positive' | 'negative' | 'pending'
}

export const sampleAiContext: AiContextItem[] = [
  { label: 'Net worth', value: '$42,850.00', tone: 'positive' },
  { label: 'December spend', value: '$2,210.00', tone: 'pending' },
  { label: 'Monthly cap', value: '$3,000.00 · 74%' },
  { label: 'Emergency fund', value: '57% · on pace', tone: 'positive' },
  { label: 'Open commitments', value: '6 items · due soon', tone: 'pending' },
]

export const SAMPLE_REPLY =
  'Here is a quick look based on your Saku data:\n\n- December spend is **$2,210.00** against a **$3,000.00** cap.\n- The largest share is **Groceries** at 42%, then **Dining** at 30%.\n- If you keep this pace you will finish the month around **$2,640**, leaving **$360** of headroom.'
