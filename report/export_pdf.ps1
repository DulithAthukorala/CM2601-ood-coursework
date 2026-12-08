# CM2601 Urban Wildlife Rescue Coordination System - Dulith Athukorala (RGU ID 2522834)
# Opens report\2522834.docx in Microsoft Word, updates the contents / figure / table lists and page numbers,
# saves the .docx and exports report\2522834.pdf.   Usage (PowerShell):  .\report\export_pdf.ps1
# Word hung when the PDF was exported by the same PowerShell process that had updated the fields,
# so each phase runs in its own background job (a separate process) with a time limit.
$docx = Join-Path $PSScriptRoot "2522834.docx"
$pdf = Join-Path $PSScriptRoot "2522834.pdf"

$updateFields = {
    param($docx)
    $word = New-Object -ComObject Word.Application
    $word.Visible = $false
    $word.DisplayAlerts = 0                  # never show dialogs (they would block a hidden Word)
    try {
        $doc = $word.Documents.Open($docx, $false, $false, $false)
        foreach ($tof in $doc.TablesOfFigures) { $tof.Update() }   # list of figures / list of tables
        foreach ($toc in $doc.TablesOfContents) { $toc.Update() }
        $doc.Repaginate()
        foreach ($toc in $doc.TablesOfContents) { $toc.UpdatePageNumbers() }
        foreach ($tof in $doc.TablesOfFigures) { $tof.UpdatePageNumbers() }
        $doc.Save()
        $doc.Close($false)
        "contents, lists and page numbers updated; docx saved"
    }
    finally { $word.Quit() }
}

$exportPdf = {
    param($docx, $pdf)
    $word = New-Object -ComObject Word.Application
    $word.Visible = $false
    $word.DisplayAlerts = 0
    try {
        $doc = $word.Documents.Open($docx, $false, $true, $false)   # read-only
        $doc.SaveAs2($pdf, 17)               # 17 = wdFormatPDF
        $doc.Close($false)
        "pdf exported: $pdf"
    }
    finally { $word.Quit() }
}

function Invoke-Phase($script, $arguments, $seconds) {
    $job = Start-Job -ScriptBlock $script -ArgumentList $arguments
    if (Wait-Job $job -Timeout $seconds) { Receive-Job $job | Write-Host; return $true }
    Stop-Job $job
    Stop-Process -Name WINWORD -Force -ErrorAction SilentlyContinue
    Write-Host "TIMEOUT after $seconds s - open the .docx in Word and use File > Save As > PDF instead"
    return $false
}

if (Invoke-Phase $updateFields @($docx) 120) {
    Start-Sleep -Seconds 2                   # let the first Word process exit
    [void](Invoke-Phase $exportPdf @($docx, $pdf) 120)
}
