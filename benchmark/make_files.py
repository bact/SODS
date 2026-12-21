# SPDX-FileType: SOURCE
# SPDX-License-Identifier: Unlicense
"""Write the .ods files the benchmark reads."""
import sys
import zipfile

MANIFEST = ('<?xml version="1.0" encoding="UTF-8"?>'
            '<manifest:manifest xmlns:manifest="urn:oasis:names:tc:opendocument:xmlns:manifest:1.0" manifest:version="1.3">'
            '<manifest:file-entry manifest:full-path="/" manifest:media-type="application/vnd.oasis.opendocument.spreadsheet"/>'
            '<manifest:file-entry manifest:full-path="content.xml" manifest:media-type="text/xml"/>'
            '</manifest:manifest>')
HEAD = ('<?xml version="1.0" encoding="UTF-8"?><office:document-content'
        ' xmlns:office="urn:oasis:names:tc:opendocument:xmlns:office:1.0"'
        ' xmlns:table="urn:oasis:names:tc:opendocument:xmlns:table:1.0"'
        ' xmlns:text="urn:oasis:names:tc:opendocument:xmlns:text:1.0"'
        ' xmlns:style="urn:oasis:names:tc:opendocument:xmlns:style:1.0"'
        ' xmlns:fo="urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0" office:version="1.3">'
        '<office:automatic-styles><style:style style:name="ce1" style:family="table-cell">'
        '<style:table-cell-properties fo:background-color="#ffff00"/></style:style>'
        '<style:style style:name="ce2" style:family="table-cell">'
        '<style:table-cell-properties fo:background-color="#00ffff"/></style:style></office:automatic-styles>'
        '<office:body><office:spreadsheet><table:table table:name="S">')
TAIL = '</table:table></office:spreadsheet></office:body></office:document-content>'


def cell(text):
    return '<table:table-cell office:value-type="string"><text:p>%s</text:p></table:table-cell>' % text


def write(path, rows):
    with zipfile.ZipFile(path, 'w') as z:
        z.writestr('mimetype', 'application/vnd.oasis.opendocument.spreadsheet', zipfile.ZIP_STORED)
        z.writestr('content.xml', HEAD + rows + TAIL, zipfile.ZIP_DEFLATED)
        z.writestr('META-INF/manifest.xml', MANIFEST, zipfile.ZIP_DEFLATED)


out = sys.argv[1]
write(out + '/leading.ods',
      '<table:table-row table:number-rows-repeated="10000">'
      '<table:table-cell table:style-name="ce1" table:number-columns-repeated="5"/></table:table-row>'
      '<table:table-row>' + cell('v') * 5 + '</table:table-row>')
write(out + '/distinct.ods',
      ''.join('<table:table-row>' + ''.join(cell('%d.%d' % (r, c)) for c in range(5)) + '</table:table-row>'
              for r in range(10000)))
write(out + '/styled.ods',
      ('<table:table-row>' + ''.join('<table:table-cell table:style-name="ce%d"/>' % (1 + c % 2) for c in range(50))
       + '</table:table-row>') * 5000)
