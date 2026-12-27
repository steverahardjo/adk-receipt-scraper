import * as React from 'react'

/** Small safe markdown renderer for assistant replies: paragraphs, lists and **bold**. */
export function ChatMarkdown({ body }: { body: string }) {
  const blocks = React.useMemo(() => parseBlocks(body), [body])
  return (
    <div className="space-y-2.5 text-sm leading-relaxed">
      {blocks.map((block, index) =>
        block.type === 'list' ? (
          <ul key={index} className="ml-4 list-disc space-y-1 marker:text-muted-foreground">
            {block.items.map((item, itemIndex) => (
              <li key={itemIndex}>{renderInline(item)}</li>
            ))}
          </ul>
        ) : (
          <p key={index}>{renderInline(block.text)}</p>
        ),
      )}
    </div>
  )
}

type Block = { type: 'paragraph'; text: string } | { type: 'list'; items: string[] }

function parseBlocks(body: string): Block[] {
  const blocks: Block[] = []
  const lines = body.split('\n')
  let list: string[] | null = null
  const flushList = () => {
    if (list && list.length > 0) blocks.push({ type: 'list', items: list })
    list = null
  }
  for (const rawLine of lines) {
    const line = rawLine.trim()
    if (!line) {
      flushList()
      continue
    }
    if (line.startsWith('- ')) {
      if (!list) list = []
      list.push(line.slice(2))
      continue
    }
    flushList()
    blocks.push({ type: 'paragraph', text: line })
  }
  flushList()
  return blocks
}

function renderInline(text: string): React.ReactNode {
  const parts = text.split(/(\*\*[^*]+\*\*)/g)
  return parts.map((part, index) => {
    if (part.startsWith('**') && part.endsWith('**')) {
      return (
        <strong key={index} className="font-semibold text-foreground">
          {part.slice(2, -2)}
        </strong>
      )
    }
    return <React.Fragment key={index}>{part}</React.Fragment>
  })
}
