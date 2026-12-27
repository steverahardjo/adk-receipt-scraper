import { describe, expect, it } from 'vitest'
import { SAMPLE_REPLY, promptStarters, sampleConversation } from './chat'
import { FORWARDING_ADDRESS, pendingInboxCount, sampleInbox } from './inbox'

describe('inbox', () => {
  it('counts only pending review items', () => {
    expect(sampleInbox).toHaveLength(5)
    expect(pendingInboxCount(sampleInbox)).toBe(4)
    expect(FORWARDING_ADDRESS).toContain('@saku.mail')
  })
})

describe('assistant content', () => {
  it('provides a thread, conversation history and starters', () => {
    expect(sampleConversation[0].role).toBe('user')
    expect(sampleConversation.at(-1)?.body).toContain('Emergency fund')
    expect(promptStarters.length).toBeGreaterThanOrEqual(4)
    expect(SAMPLE_REPLY).toContain('$2,210.00')
  })
})
