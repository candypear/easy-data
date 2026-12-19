import { triggerBlobDownload } from '@/core/http/download'

export interface ExcelColumn {
  key: string
  title: string
  width?: number
}

export interface ExportTableOptions {
  filename: string
  format: 'xlsx' | 'csv'
  columns: ExcelColumn[]
  rows: Record<string, unknown>[]
}

/**
 * 动态按需加载 exceljs 导出 .xlsx 或带 UTF-8 BOM 的 .csv
 */
export async function exportTableToFile(options: ExportTableOptions): Promise<void> {
  const { filename, format, columns, rows } = options

  if (format === 'csv') {
    const escapeCsv = (val: unknown) => {
      const str = val === null || val === undefined ? '' : String(val)
      if (/[",\n\r]/.test(str)) {
        return `"${str.replace(/"/g, '""')}"`
      }
      return str
    }
    const header = columns.map((c) => escapeCsv(c.title)).join(',')
    const body = rows.map((row) => columns.map((c) => escapeCsv(row[c.key])).join(',')).join('\r\n')
    const csvContent = `\uFEFF${header}\r\n${body}`
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
    triggerBlobDownload(blob, `${filename}.csv`)
    return
  }

  const ExcelJS = await import('exceljs')
  const workbook = new ExcelJS.Workbook()
  const sheet = workbook.addWorksheet('Sheet1')

  sheet.columns = columns.map((c) => ({
    header: c.title,
    key: c.key,
    width: c.width ?? 20,
  }))

  sheet.getRow(1).font = { bold: true }
  for (const row of rows) {
    const mapped: Record<string, unknown> = {}
    for (const col of columns) {
      mapped[col.key] = row[col.key] ?? ''
    }
    sheet.addRow(mapped)
  }

  const buffer = await workbook.xlsx.writeBuffer()
  const blob = new Blob([buffer], {
    type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
  })
  triggerBlobDownload(blob, `${filename}.xlsx`)
}

export async function downloadExcelTemplate(
  filename: string,
  columns: ExcelColumn[],
  sampleRow?: Record<string, unknown>,
): Promise<void> {
  await exportTableToFile({
    filename,
    format: 'xlsx',
    columns,
    rows: sampleRow ? [sampleRow] : [],
  })
}

export async function parseExcelFile(
  file: File,
  columns: ExcelColumn[],
): Promise<Record<string, string>[]> {
  const ExcelJS = await import('exceljs')
  const workbook = new ExcelJS.Workbook()
  const buffer = await file.arrayBuffer()
  await workbook.xlsx.load(buffer)

  const sheet = workbook.worksheets[0]
  if (!sheet) return []

  const headerMap = new Map<number, string>()
  const headerRow = sheet.getRow(1)
  headerRow.eachCell((cell, colNumber) => {
    const text = String(cell.value ?? '').trim()
    const matched = columns.find((c) => c.title === text || c.key === text)
    if (matched) {
      headerMap.set(colNumber, matched.key)
    }
  })

  const records: Record<string, string>[] = []
  sheet.eachRow((row, rowNumber) => {
    if (rowNumber === 1) return
    const record: Record<string, string> = {}
    let hasValue = false
    headerMap.forEach((key, colNum) => {
      const val = row.getCell(colNum).text?.trim() ?? ''
      if (val) hasValue = true
      record[key] = val
    })
    if (hasValue) records.push(record)
  })
  return records
}
