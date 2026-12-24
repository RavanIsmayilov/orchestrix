interface PageInfo {
  size: number
  number: number
  totalElements: number
  totalPages: number
}

export interface Page<T> extends Partial<PageInfo> {
  content: T[]
}
