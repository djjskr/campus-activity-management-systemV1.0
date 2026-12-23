export function saveBlobResponse(response, fallbackName = 'export.xlsx') {
  const contentDisposition = response.headers?.['content-disposition'] || ''
  let filename = fallbackName
  const utf8Match = contentDisposition.match(/filename\*=UTF-8''([^;]+)/i)
  if (utf8Match) {
    try {
      filename = decodeURIComponent(utf8Match[1])
    } catch {
      filename = fallbackName
    }
  } else {
    const simpleMatch = contentDisposition.match(/filename="?([^";]+)"?/i)
    if (simpleMatch) {
      filename = simpleMatch[1]
    }
  }
  const blob = response.data instanceof Blob ? response.data : new Blob([response.data])
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}
