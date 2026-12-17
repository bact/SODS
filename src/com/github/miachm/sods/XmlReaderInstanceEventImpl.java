package com.github.miachm.sods;

import javax.xml.namespace.QName;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.util.HashMap;
import java.util.Map;
import javax.xml.stream.XMLStreamConstants;

class XmlReaderInstanceEventImpl implements XmlReaderInstance {
    private XMLStreamReader reader;
    private String tag;
    private String characters;
    private boolean end = false;
    private Map<String, String> atributes = new HashMap<>();

    XmlReaderInstanceEventImpl(XMLStreamReader reader, String tag)
    {
        this.reader = reader;
        this.tag = tag;

        if (reader.isStartElement())
            for (int i = 0; i < reader.getAttributeCount(); i++) {
                String name = qNameToString(reader.getAttributeName(i));
                String value = reader.getAttributeValue(i);
                atributes.put(name, value);
            }
        else if (isCharacters(reader)) {
            characters = reader.getText();
            end = true;
        }
    }

    @Override
    public boolean hasNext() {
        try {
            return reader.hasNext() && !end;
        } catch (XMLStreamException e) {
            throw new NotAnOdsException(e);
        }
    }

    @Override
    public XmlReaderInstance nextElement(String... names) {
        try {
            while (reader.hasNext() && !end) {
                reader.next();
                if (reader.isStartElement()) {
                    QName qName = reader.getName();
                    String elementName = qNameToString(qName);
                    if (contains(names, elementName))
                        return new XmlReaderInstanceEventImpl(reader, elementName);
                }
                else if (reader.isEndElement()) {
                    QName qName = reader.getName();
                    String elementName = qNameToString(qName);
                    if (elementName.equals(tag)) {
                        end = true;
                        return null;
                    }
                }
                else if (isCharacters(reader)) {
                    if (contains(names, CHARACTERS))
                        return new XmlReaderInstanceEventImpl(reader, CHARACTERS);
                }
            }
            return null;
        }
        catch(XMLStreamException e){
            throw new NotAnOdsException(e);
        }
    }

    @Override
    public String getAttribValue(String name) {
        return atributes.get(name);
    }

    @Override
    public String getContent()
    {
        return characters;
    }

    @Override
    public String getTag() {
        return tag;
    }
    
    private boolean isCharacters(XMLStreamReader reader) {
        return reader.isCharacters() || reader.getEventType() == XMLStreamConstants.CDATA;
    }
    
    /** Parsers match "table:table" etc.; map namespace URIs to these prefixes, whatever the file uses. */
    private static final Map<String, String> STANDARD_PREFIXES = new HashMap<>();
    static {
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.OFFICE, "office");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.TABLE, "table");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.TEXT, "text");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.STYLE, "style");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.FONT, "fo");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.METADATA, "dc");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.DATATYPE, "number");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.DRAW, "draw");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.SVG, "svg");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.XLINK, "xlink");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.CHART, "chart");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.LOEXT, "loext");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.DR3D, "dr3d");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.CONFIG, "config");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.OOO, "ooo");
        STANDARD_PREFIXES.put(OpenDocumentNamespaces.MANIFEST, "manifest");
        STANDARD_PREFIXES.put("urn:oasis:names:tc:opendocument:xmlns:meta:1.0", "meta");
    }

    static String qNameToString(QName qName)
    {
        String prefix = STANDARD_PREFIXES.get(qName.getNamespaceURI());
        if (prefix == null) {
            prefix = qName.getPrefix();
        }
        return prefix + ":" + qName.getLocalPart();
    }

    private static boolean contains(final String[] array, final String v) {
        for (final String e : array)
            if (e.equals(v))
                return true;

        return false;
    }
}
