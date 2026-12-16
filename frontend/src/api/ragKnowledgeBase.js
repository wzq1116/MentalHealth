import request from '@/utils/request'

/**
 * 查询RAG知识库文档列表
 * 功能描述：列出内置默认文档与手动上传文档
 * url地址：/rag/documents
 * 请求方式：GET
 */
export function getRagDocuments(config = {}) {
  return request.get('/rag/documents', null, {
    enableCache: false,
    ...config
  })
}

/**
 * 上传RAG知识库文档（仅PDF）
 * 功能描述：管理员上传PDF文档，后端切分并向量化后追加到知识库
 * 入参：file (File)
 * url地址：/rag/documents
 * 请求方式：POST
 */
export function uploadRagDocument(file, config = {}) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/rag/documents', formData, {
    successMsg: '上传成功，文档已加入知识库',
    ...config
  })
}

/**
 * 删除RAG知识库文档
 * 功能描述：删除手动上传的文档，同时从向量库中移除
 * url地址：/rag/documents/{id}
 * 请求方式：DELETE
 */
export function deleteRagDocument(id, config = {}) {
  return request.delete(`/rag/documents/${encodeURIComponent(id)}`, {
    successMsg: '删除成功',
    ...config
  })
}

/**
 * 恢复默认知识库
 * 功能描述：移除全部手动上传文档，仅保留内置默认文档
 * url地址：/rag/reset
 * 请求方式：POST
 */
export function resetRagKnowledgeBase(config = {}) {
  return request.post('/rag/reset', null, {
    successMsg: '已恢复默认知识库',
    ...config
  })
}
