export interface ShortcutGroup {
  title: string
  items: { keys: string[]; label: string }[]
}

export const SHORTCUT_GROUPS: ShortcutGroup[] = [
  {
    title: 'Global',
    items: [
      { keys: ['Ctrl/Cmd', 'K'], label: 'Open command palette' },
      { keys: ['Ctrl/Cmd', 'N'], label: 'Quick add expense' },
      { keys: ['?'], label: 'Show this shortcut sheet' },
      { keys: ['Esc'], label: 'Close palette, dialog or inspector' },
    ],
  },
  {
    title: 'Navigate',
    items: [
      { keys: ['G', 'H'], label: 'Go to Home' },
      { keys: ['G', 'F'], label: 'Go to Funds' },
      { keys: ['G', 'E'], label: 'Go to Expenses' },
      { keys: ['G', 'B'], label: 'Go to Budgets' },
      { keys: ['G', 'A'], label: 'Go to AI Plan' },
      { keys: ['G', 'I'], label: 'Go to Saku Inbox' },
      { keys: ['G', 'S'], label: 'Go to Settings' },
    ],
  },
  {
    title: 'Lists and tables',
    items: [
      { keys: ['/'], label: 'Focus page search' },
      { keys: ['J', 'K'], label: 'Move row focus down / up' },
      { keys: ['↑', '↓'], label: 'Move row focus' },
      { keys: ['Enter'], label: 'Open focused row in inspector' },
      { keys: ['['], label: 'Previous period' },
      { keys: [']'], label: 'Next period' },
      { keys: ['Ctrl/Cmd', 'Enter'], label: 'Save the open form' },
    ],
  },
]
