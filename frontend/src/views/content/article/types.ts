export interface ArticleForm {
  id?: string
  title: string
  summary: string
  editorMode: 'richtext' | 'markdown'
  content: string
  markdown: string
  cover: string | null
  category: string
  tags: string[]
  isTop: boolean
  allowComment: boolean
  scheduledPublish: boolean
  visibility: string
  status: 'draft' | 'published'
  autoSavedAt: string
}
