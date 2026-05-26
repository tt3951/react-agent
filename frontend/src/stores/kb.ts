import { defineStore } from 'pinia'
import { ref } from 'vue'
import { deleteKbDocument, listKbDocuments, uploadKbDocument } from '@/api/kb'
import type { KbDocumentVO } from '@/types'

export const useKbStore = defineStore('kb', () => {
  const documents = ref<KbDocumentVO[]>([])
  const total = ref(0)
  const pageNo = ref(1)
  const pageSize = ref(20)
  const loading = ref(false)
  const uploading = ref(false)
  const uploadPercent = ref(0)

  const refresh = async () => {
    loading.value = true
    try {
      const page = await listKbDocuments(pageNo.value, pageSize.value)
      documents.value = page.records
      total.value = page.total
    } finally {
      loading.value = false
    }
  }

  const upload = async (file: File) => {
    uploading.value = true
    uploadPercent.value = 0
    try {
      const doc = await uploadKbDocument(file, (p) => {
        uploadPercent.value = p
      })
      documents.value.unshift(doc)
      total.value += 1
      return doc
    } finally {
      uploading.value = false
      uploadPercent.value = 0
    }
  }

  const remove = async (docId: string) => {
    await deleteKbDocument(docId)
    documents.value = documents.value.filter((d) => d.docId !== docId)
    total.value = Math.max(0, total.value - 1)
  }

  const changePage = async (page: number) => {
    pageNo.value = page
    await refresh()
  }

  return {
    documents,
    total,
    pageNo,
    pageSize,
    loading,
    uploading,
    uploadPercent,
    refresh,
    upload,
    remove,
    changePage
  }
})
