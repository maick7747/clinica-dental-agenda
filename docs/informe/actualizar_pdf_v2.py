import os
import win32com.client as win32

BASE = os.path.dirname(os.path.abspath(__file__))
DOCX = os.path.join(BASE, "Informe_APF3_Dentrix_v2.docx")
PDF = os.path.join(BASE, "Informe_APF3_Dentrix_v2.pdf")

word = win32.DispatchEx("Word.Application")
word.Visible = False
word.DisplayAlerts = 0
try:
    doc = word.Documents.Open(DOCX, ReadOnly=False, Visible=False)
    doc.Fields.Update()
    if doc.TablesOfContents.Count > 0:
        doc.TablesOfContents(1).Update()
    doc.Repaginate()
    doc.Save()
    doc.ExportAsFixedFormat(OutputFileName=PDF, ExportFormat=17,
                            OpenAfterExport=False, OptimizeFor=0,
                            Range=0, Item=0, IncludeDocProps=True,
                            KeepIRM=True, CreateBookmarks=1,
                            DocStructureTags=True, BitmapMissingFonts=True,
                            UseISO19005_1=False)
    paginas = doc.ComputeStatistics(2)
    doc.Close(False)
    print("OK PDF", PDF, "paginas", paginas)
finally:
    word.Quit()
