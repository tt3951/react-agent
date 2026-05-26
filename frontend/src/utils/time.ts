import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

export const formatTime = (t?: string | number | Date | null): string => {
  if (!t) return '-'
  const d = dayjs(t)
  return d.isValid() ? d.format('YYYY-MM-DD HH:mm') : '-'
}

export const fromNow = (t?: string | number | Date | null): string => {
  if (!t) return '-'
  const d = dayjs(t)
  return d.isValid() ? d.fromNow() : '-'
}
