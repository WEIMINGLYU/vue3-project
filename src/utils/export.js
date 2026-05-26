import { formatCurrency, formatDateTime } from './format'

const normalizeRows = (rows) =>
  rows.map((row) => ({
    受注番号: row.orderNo,
    取引先: row.customerName,
    ステータス: row.statusLabel,
    金額: Number(row.amount || 0),
    更新日時: formatDateTime(row.updatedAt),
    テナント: row.tenantName,
  }))

export const exportOverviewToExcel = (rows) => {
  return import('xlsx').then((XLSX) => {
    const worksheet = XLSX.utils.json_to_sheet(normalizeRows(rows))
    const workbook = XLSX.utils.book_new()

    XLSX.utils.book_append_sheet(workbook, worksheet, '業務一覧')
    XLSX.writeFile(workbook, `overview-${Date.now()}.xlsx`)
  })
}

export const exportOverviewToPdf = async (rows) => {
  const [{ jsPDF }, { default: html2canvas }] = await Promise.all([
    import('jspdf'),
    import('html2canvas'),
  ])

  await document.fonts.ready

  const container = document.createElement('div')
  container.style.position = 'fixed'
  container.style.left = '-99999px'
  container.style.top = '0'
  container.style.width = '1120px'
  container.style.padding = '32px'
  container.style.background = '#ffffff'
  container.style.color = '#162033'
  container.style.fontFamily = '"Microsoft YaHei Custom", "Microsoft YaHei", sans-serif'

  container.innerHTML = `
    <div style="font-size: 24px; font-weight: 700; margin-bottom: 8px;">業務一覧エクスポート</div>
    <div style="font-size: 13px; color: #44516a; margin-bottom: 20px;">
      出力日時：${new Date().toLocaleString('ja-JP')}
    </div>
    <table style="width: 100%; border-collapse: collapse; font-size: 13px;">
      <thead>
        <tr>
          <th style="${cellStyle(true)}">受注番号</th>
          <th style="${cellStyle(true)}">取引先</th>
          <th style="${cellStyle(true)}">ステータス</th>
          <th style="${cellStyle(true)}">金額</th>
          <th style="${cellStyle(true)}">更新日時</th>
          <th style="${cellStyle(true)}">テナント</th>
        </tr>
      </thead>
      <tbody>
        ${rows
          .map(
            (row) => `
              <tr>
                <td style="${cellStyle()}">${row.orderNo}</td>
                <td style="${cellStyle()}">${row.customerName}</td>
                <td style="${cellStyle()}">${row.statusLabel}</td>
                <td style="${cellStyle()}">${formatCurrency(row.amount)}</td>
                <td style="${cellStyle()}">${formatDateTime(row.updatedAt)}</td>
                <td style="${cellStyle()}">${row.tenantName}</td>
              </tr>
            `,
          )
          .join('')}
      </tbody>
    </table>
  `

  document.body.appendChild(container)

  const canvas = await html2canvas(container, {
    scale: 2,
    backgroundColor: '#ffffff',
    useCORS: true,
  })

  document.body.removeChild(container)

  const pdf = new jsPDF({
    orientation: 'landscape',
    unit: 'pt',
    format: 'a4',
  })

  const pageWidth = pdf.internal.pageSize.getWidth()
  const pageHeight = pdf.internal.pageSize.getHeight()
  const imageWidth = pageWidth - 40
  const imageHeight = (canvas.height * imageWidth) / canvas.width
  const imageData = canvas.toDataURL('image/png')

  let remainingHeight = imageHeight
  let offsetY = 20

  pdf.addImage(imageData, 'PNG', 20, offsetY, imageWidth, imageHeight)
  remainingHeight -= pageHeight - 40

  while (remainingHeight > 0) {
    offsetY = remainingHeight - imageHeight + 20
    pdf.addPage()
    pdf.addImage(imageData, 'PNG', 20, offsetY, imageWidth, imageHeight)
    remainingHeight -= pageHeight - 40
  }

  pdf.save(`overview-${Date.now()}.pdf`)
}

const cellStyle = (header = false) => `
  padding: 10px 12px;
  border: 1px solid rgba(22, 32, 51, 0.12);
  text-align: left;
  ${header ? 'background: #0f766e; color: #ffffff; font-weight: 700;' : ''}
`
