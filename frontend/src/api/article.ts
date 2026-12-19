import { http } from '@/core/http'
import type { ArticleForm } from '@/views/content/article/types'

export const articleApi = {
  getDraft: () => http.get<ArticleForm>('/api/articles/draft'),
  save: (data: ArticleForm) => http.post<ArticleForm>('/api/articles', data),
}
