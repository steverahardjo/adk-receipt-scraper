import * as React from 'react'
import { Link, createFileRoute } from '@tanstack/react-router'
import {
  ArrowUp,
  Bot,
  KeyRound,
  MessageSquarePlus,
  ShieldCheck,
  Sparkles,
  Square,
} from 'lucide-react'
import { toast } from 'sonner'
import { ChatMarkdown } from '@/components/saku/chat-markdown'
import { PageHeader } from '@/components/saku/page-header'
import { StatusPill } from '@/components/saku/status-pill'
import { Button } from '@/components/ui/button'
import { Textarea } from '@/components/ui/textarea'
import {
  SAMPLE_REPLY,
  promptStarters,
  sampleAiContext,
  sampleConversation,
  sampleConversations,
  type ChatMessage,
} from '@/domain/chat'
import { cn } from '@/lib/utils'

export const Route = createFileRoute('/_app/ai')({ component: AiPage })

const SUGGESTED_FOLLOW_UPS = [
  'Move $150/month into Emergency fund',
  'Show my biggest dining days',
  'What bills are due before payday?',
]

function AiPage() {
  const [messages, setMessages] = React.useState<ChatMessage[]>(sampleConversation)
  const [conversationId, setConversationId] = React.useState('conv1')
  const [draft, setDraft] = React.useState('')
  const [sending, setSending] = React.useState(false)
  const bottomRef = React.useRef<HTMLDivElement>(null)
  const timerRef = React.useRef<number | null>(null)

  React.useEffect(
    () => () => {
      if (timerRef.current !== null) window.clearTimeout(timerRef.current)
    },
    [],
  )

  React.useEffect(() => {
    bottomRef.current?.scrollIntoView({ block: 'end' })
  }, [messages, sending])

  const conversations = sampleConversations.map((conversation) => ({
    ...conversation,
    active: conversation.id === conversationId,
  }))

  const send = (text: string) => {
    const body = text.trim()
    if (!body || sending) return
    const now = new Date()
    const stamp = `Today, ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
    const userMessage: ChatMessage = {
      id: `u-${Date.now()}`,
      role: 'user',
      body,
      timestamp: stamp,
    }
    setMessages((current) => [...current, userMessage])
    setDraft('')
    setSending(true)
    timerRef.current = window.setTimeout(() => {
      setMessages((current) => [
        ...current,
        {
          id: `a-${Date.now()}`,
          role: 'assistant',
          body: SAMPLE_REPLY,
          timestamp: stamp,
        },
      ])
      setSending(false)
      timerRef.current = null
    }, 650)
  }

  const startNewChat = () => {
    if (timerRef.current !== null) {
      window.clearTimeout(timerRef.current)
      timerRef.current = null
    }
    setSending(false)
    setMessages([])
    setConversationId('new')
    setDraft('')
    toast.info('New conversation', { description: 'Ask anything about your pockets, goals or upcoming bills.' })
  }

  return (
    <div className="mx-auto flex h-[calc(100vh-var(--topbar-height)-3rem)] max-w-[1440px] flex-col gap-gutter">
      <PageHeader
        eyebrow="Saku AI"
        title="Plan with your own data"
        description="Answers are computed from your local ledger and goals. Nothing leaves this device unless you connect a provider key."
        actions={
          <>
            <Button asChild variant="ghost" className="rounded-full">
              <Link to="/settings/$section" params={{ section: 'ai' }}>
                <KeyRound className="size-4" aria-hidden="true" /> AI settings
              </Link>
            </Button>
            <Button variant="secondary" className="rounded-full" onClick={startNewChat}>
              <MessageSquarePlus className="size-4" aria-hidden="true" /> New chat
            </Button>
          </>
        }
      />

      <div className="grid min-h-0 flex-1 gap-gutter xl:grid-cols-[240px_minmax(0,1fr)_280px]">
        <aside className="flex min-h-0 flex-col rounded-3xl bg-surface-low p-3">
          <p className="px-2 pt-1 pb-2 text-[11px] font-medium tracking-wide text-muted-foreground uppercase">
            Conversations
          </p>
          <ul className="space-y-1 overflow-y-auto scrollbar-thin">
            {conversations.map((conversation) => (
              <li key={conversation.id}>
                <button
                  type="button"
                  onClick={() => setConversationId(conversation.id)}
                  className={cn(
                    'w-full rounded-2xl px-3 py-2.5 text-left transition-colors',
                    conversation.active ? 'bg-saku-accent/20' : 'hover:bg-surface-container',
                  )}
                >
                  <span className="flex items-center justify-between gap-2">
                    <span className="truncate text-sm font-medium">{conversation.title}</span>
                    <span className="shrink-0 font-mono text-[10px] text-muted-foreground">{conversation.updatedAt}</span>
                  </span>
                  <span className="mt-0.5 block truncate text-[11px] text-muted-foreground">{conversation.preview}</span>
                </button>
              </li>
            ))}
          </ul>
          <div className="mt-3 rounded-2xl bg-surface-container px-3 py-3 text-[11px] text-muted-foreground">
            <ShieldCheck className="mb-1.5 size-4 text-positive" aria-hidden="true" />
            Conversations are stored locally. Saku never trains on your ledger.
          </div>
        </aside>

        <section className="flex min-h-0 flex-col overflow-hidden rounded-3xl bg-surface-low">
          <div className="min-h-0 flex-1 space-y-6 overflow-y-auto px-6 py-6 scrollbar-thin">
            {messages.length === 0 ? (
              <div className="flex h-full flex-col items-center justify-center gap-4 text-center">
                <span className="flex size-12 items-center justify-center rounded-2xl bg-saku-accent/20 text-primary">
                  <Sparkles className="size-6" aria-hidden="true" />
                </span>
                <div className="space-y-1">
                  <h2 className="font-display text-xl font-semibold">What should we look at?</h2>
                  <p className="max-w-md text-sm text-muted-foreground">
                    Ask about spending, budgets, goals or upcoming bills. Saku reads your ledger to answer.
                  </p>
                </div>
                <div className="grid w-full max-w-lg gap-2 sm:grid-cols-2">
                  {promptStarters.map((starter) => (
                    <button
                      key={starter.id}
                      type="button"
                      onClick={() => send(starter.prompt)}
                      className="rounded-2xl bg-surface-container px-4 py-3 text-left text-sm transition-colors hover:bg-surface-high"
                    >
                      {starter.label}
                    </button>
                  ))}
                </div>
              </div>
            ) : (
              messages.map((message) => (
                <div
                  key={message.id}
                  className={cn('flex gap-3', message.role === 'user' ? 'justify-end' : 'justify-start')}
                >
                  {message.role === 'assistant' ? (
                    <span className="mt-0.5 flex size-8 shrink-0 items-center justify-center rounded-xl bg-saku-accent/20 text-primary">
                      <Bot className="size-4" aria-hidden="true" />
                    </span>
                  ) : null}
                  <div
                    className={cn(
                      'max-w-[78%] space-y-1',
                      message.role === 'user' && 'flex flex-col items-end',
                    )}
                  >
                    <div
                      className={cn(
                        'rounded-3xl px-4 py-3',
                        message.role === 'user'
                          ? 'bg-saku-accent text-saku-on-accent'
                          : 'bg-surface-container text-foreground',
                      )}
                    >
                      {message.role === 'assistant' ? (
                        <ChatMarkdown body={message.body} />
                      ) : (
                        <p className="text-sm leading-relaxed">{message.body}</p>
                      )}
                    </div>
                    <span className="px-1 text-[10px] text-muted-foreground">{message.timestamp}</span>
                  </div>
                </div>
              ))
            )}

            {sending ? (
              <div className="flex gap-3">
                <span className="mt-0.5 flex size-8 shrink-0 items-center justify-center rounded-xl bg-saku-accent/20 text-primary">
                  <Bot className="size-4" aria-hidden="true" />
                </span>
                <div className="rounded-3xl bg-surface-container px-4 py-3">
                  <span className="flex items-center gap-1.5 text-xs text-muted-foreground">
                    <span className="size-1.5 animate-pulse rounded-full bg-primary" />
                    <span className="size-1.5 animate-pulse rounded-full bg-primary [animation-delay:150ms]" />
                    <span className="size-1.5 animate-pulse rounded-full bg-primary [animation-delay:300ms]" />
                    Reading your ledger…
                  </span>
                </div>
              </div>
            ) : null}
            <div ref={bottomRef} />
          </div>

          <div className="border-t border-border/60 px-5 py-4">
            {messages.length > 0 && !sending ? (
              <div className="mb-3 flex flex-wrap gap-1.5">
                {SUGGESTED_FOLLOW_UPS.map((suggestion) => (
                  <button
                    key={suggestion}
                    type="button"
                    onClick={() => send(suggestion)}
                    className="rounded-full bg-surface-container px-3 py-1.5 text-[11px] text-muted-foreground transition-colors hover:bg-surface-high hover:text-foreground"
                  >
                    {suggestion}
                  </button>
                ))}
              </div>
            ) : null}
            <form
              className="flex items-end gap-2 rounded-3xl bg-surface-container p-2 pl-4"
              onSubmit={(event) => {
                event.preventDefault()
                send(draft)
              }}
            >
              <Textarea
                value={draft}
                onChange={(event) => setDraft(event.target.value)}
                onKeyDown={(event) => {
                  if (event.key === 'Enter' && !event.shiftKey) {
                    event.preventDefault()
                    send(draft)
                  }
                }}
                placeholder="Ask Saku about your money…"
                aria-label="Message Saku AI"
                rows={1}
                className="min-h-9 flex-1 resize-none border-0 bg-transparent px-0 py-2 text-sm shadow-none focus-visible:ring-0"
              />
              {sending ? (
                <Button
                  type="button"
                  size="icon"
                  variant="secondary"
                  className="size-9 shrink-0 rounded-full"
                  aria-label="Stop generating"
                  onClick={() => {
                    if (timerRef.current !== null) window.clearTimeout(timerRef.current)
                    timerRef.current = null
                    setSending(false)
                  }}
                >
                  <Square className="size-3.5" aria-hidden="true" />
                </Button>
              ) : (
                <Button
                  type="submit"
                  size="icon"
                  className="size-9 shrink-0 rounded-full"
                  aria-label="Send message"
                  disabled={!draft.trim()}
                >
                  <ArrowUp className="size-4" aria-hidden="true" />
                </Button>
              )}
            </form>
            <p className="mt-2 px-1 text-[10px] text-muted-foreground">
              Enter sends · Shift+Enter adds a line · Saku can be wrong, check important numbers.
            </p>
          </div>
        </section>

        <aside className="min-h-0 space-y-gutter overflow-y-auto scrollbar-thin">
          <div className="rounded-3xl bg-surface-low p-4">
            <p className="flex items-center gap-2 text-sm font-medium">
              <Sparkles className="size-4 text-primary" aria-hidden="true" /> Context in play
            </p>
            <ul className="mt-3 space-y-1.5">
              {sampleAiContext.map((item) => (
                <li
                  key={item.label}
                  className="flex items-center justify-between gap-2 rounded-xl bg-surface-container px-3 py-2 text-xs"
                >
                  <span className="text-muted-foreground">{item.label}</span>
                  <span
                    className={cn(
                      'font-mono text-[11px] tabular',
                      item.tone === 'positive' && 'text-positive',
                      item.tone === 'negative' && 'text-negative',
                      item.tone === 'pending' && 'text-pending',
                    )}
                  >
                    {item.value}
                  </span>
                </li>
              ))}
            </ul>
          </div>
          <div className="rounded-3xl bg-surface-low p-4">
            <p className="text-sm font-medium">How answers are built</p>
            <ol className="mt-2.5 space-y-2 text-xs leading-relaxed text-muted-foreground">
              <li>1. Saku computes totals and trends locally in your ledger.</li>
              <li>2. Only the compact, aggregated facts are sent to the model.</li>
              <li>3. The reply is rendered with citations back to your pockets.</li>
            </ol>
            <div className="mt-3 flex flex-wrap items-center gap-2">
              <StatusPill label="Local-first" tone="positive" />
              <StatusPill label="BYOK available" tone="accent" />
            </div>
            <Button asChild variant="secondary" size="sm" className="mt-3 w-full rounded-full">
              <Link to="/settings/$section" params={{ section: 'ai' }}>
                <KeyRound className="size-3.5" aria-hidden="true" /> Manage AI key
              </Link>
            </Button>
          </div>
        </aside>
      </div>
    </div>
  )
}
