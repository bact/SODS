package com.github.miachm.sods;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

class StylesParser {
    private static final String[] STYLES = {"style:style", "number:text-style", "number:date-style",
            "number:number-style", "number:currency-style", "number:percentage-style", "number:time-style",
            "number:boolean-style"};
    private static final String[] ISO_DATE_PARTS = {"number:year", "number:text", "number:month", "number:text",
            "number:day"};

    private final OdsOptionParameters options;
    private Map<String, Style> cellStyles = new HashMap<>();
    private final Map<String, String> dataStyles = new HashMap<>();
    private Map<String, ColumnStyle> columnStyles = new HashMap<>();
    private Map<String, RowStyle> rowStyles = new HashMap<>();
    private Map<String, TableStyle> tableStyles = new HashMap<>();

    public StylesParser(OdsOptionParameters options) {
        this.options = options;
        cellStyles.put("Default", new Style());
    }

    public void parseStyles(XmlReaderInstance reader) {
        if (reader == null) {
            logger().fine("No styles section found.");
            return;
        }
        logger().info("Parsing styles");
        int cellCount = 0;
        int columnCount = 0;
        int rowCount = 0;
        int tableCount = 0;
        // Each entry: [ownerStyleName, applyStyleName, conditionString]
        List<String[]> deferredMaps = new ArrayList<>();
        Map<String, String> dataStyleNames = new HashMap<>(); // can be defined after the style
        while (reader.hasNext()) {
            XmlReaderInstance instance = reader.nextElement(STYLES);
            if (instance == null) break;
            String name = instance.getAttribValue("style:name");
            if (!"style:style".equals(instance.getTag())) {
                dataStyles.put(name, readDataStyle(instance));
                continue;
            }
            String family = instance.getAttribValue("style:family");
            if (name == null || family == null) {
                logger().warning("Skipping style with missing name or family.");
                continue;
            }
            switch (family) {
                case "table-cell":
                    Style style = readCellStyleEntry(instance, deferredMaps, name);
                    cellStyles.put(name, style);
                    String dataStyleName = instance.getAttribValue("style:data-style-name");
                    if (dataStyleName != null) {
                        dataStyleNames.put(name, dataStyleName);
                    }
                    cellCount++;
                    break;
                case "table-column":
                    ColumnStyle columnStyle = readColumnStyleEntry(instance);
                    columnStyles.put(name, columnStyle);
                    columnCount++;
                    break;
                case "table-row":
                    RowStyle rowStyle = readRowStyleEntry(instance);
                    rowStyles.put(name, rowStyle);
                    rowCount++;
                    break;
                case "table":
                    TableStyle tableStyle = readTableStyleEntry(instance);
                    tableStyles.put(name, tableStyle);
                    tableCount++;
                    break;
                default:
                    logger().warning("Skipping unsupported style family: " + family);
                    break;
            }
        }
        for (Map.Entry<String, String> entry : dataStyleNames.entrySet()) {
            cellStyles.get(entry.getKey()).setDataStyle(dataStyles.get(entry.getValue()));
        }
        resolveConditionalFormats(deferredMaps);
        logger().info("Styles loaded: cell=" + cellCount + ", column=" + columnCount
                + ", row=" + rowCount + ", table=" + tableCount);
    }

    /** The data style as Style.setDataStyle takes it, null if it is not one of those. */
    private static String readDataStyle(XmlReaderInstance reader) {
        switch (reader.getTag()) {
            case "number:text-style":
                return isPlainText(reader) ? Style.PLAIN_DATA_STYLE : null;
            case "number:date-style":
                return isIsoDate(reader) ? Style.ISO_DATE_DATA_STYLE : null;
            default:
                return null;
        }
    }

    private static boolean isPlainText(XmlReaderInstance reader) {
        XmlReaderInstance part = reader.nextElement();
        return part != null && part.getTag().equals("number:text-content") && reader.nextElement() == null;
    }

    private static boolean isIsoDate(XmlReaderInstance reader) {
        if (reader.getAttribValue("number:transliteration-format") != null // digits of another script
                || "true".equals(reader.getAttribValue("number:automatic-order"))) { // the order of the locale
            return false;
        }
        for (String tag : ISO_DATE_PARTS) {
            XmlReaderInstance part = reader.nextElement();
            if (part == null || !part.getTag().equals(tag)
                    || !(tag.equals("number:text") ? isDash(part) : isLongNumber(part))) {
                return false;
            }
        }
        return reader.nextElement() == null;
    }

    private static boolean isDash(XmlReaderInstance part) {
        XmlReaderInstance text = part.nextElement(XmlReaderInstance.CHARACTERS);
        return text != null && text.getContent().equals("-") && part.nextElement(XmlReaderInstance.CHARACTERS) == null;
    }

    private static boolean isLongNumber(XmlReaderInstance part) {
        return "long".equals(part.getAttribValue("number:style"))
                && !"true".equals(part.getAttribValue("number:textual"))
                && part.getAttribValue("number:calendar") == null;
    }

    private void resolveConditionalFormats(List<String[]> deferredMaps) {
        for (String[] entry : deferredMaps) {
            String ownerName = entry[0];
            String applyName = entry[1];
            String condition = entry[2];
            Style ownerStyle = cellStyles.get(ownerName);
            Style applyStyle = cellStyles.get(applyName);
            if (ownerStyle == null) {
                logger().warning("Cannot resolve conditional format: owner style '" + ownerName + "' not found.");
                continue;
            }
            if (applyStyle == null) {
                logger().warning("Cannot resolve conditional format: apply style '" + applyName + "' not found.");
                continue;
            }
            ownerStyle.addCondition(new ConditionalFormat(applyStyle, condition));
        }
    }

    private Style readCellStyleEntry(XmlReaderInstance reader, List<String[]> deferredMaps, String ownerName) {
        Style style = new Style();
        while (reader.hasNext()) {
            XmlReaderInstance instance = reader.nextElement("style:text-properties",
                    "style:table-cell-properties",
                    "style:paragraph-properties",
                    "style:map");
            if (instance == null) return style;

            switch (instance.getTag()) {
                case "style:text-properties":
                    String bold = instance.getAttribValue("fo:font-weight");
                    if (bold != null) style.setBold(bold.equals("bold"));

                    String italic = instance.getAttribValue("fo:font-style");
                    if (italic != null) style.setItalic(italic.equals("italic"));

                    String underline = instance.getAttribValue("style:text-underline-style");
                    if (underline != null) style.setUnderline(underline.equals("solid"));

                    String lineThrough = instance.getAttribValue("style:text-line-through-style");
                    if (lineThrough != null) style.setLineThrough(lineThrough.equals("solid"));

                    String fontcolor = instance.getAttribValue("fo:color");
                    if (fontcolor != null && !fontcolor.equals("transparent")) {
                        try {
                            style.setFontColor(new Color(fontcolor));
                        } catch (IllegalArgumentException e) {
                            logger().warning(e.getMessage());
                        }
                    }

                    String fontsize = instance.getAttribValue("fo:font-size");
                    if (fontsize != null && fontsize.endsWith("pt")) {
                        try {
                            int index = fontsize.lastIndexOf("pt");
                            int fontSize = (int) Math.round(Double.parseDouble(fontsize.substring(0, index)));
                            style.setFontSize(fontSize);
                        } catch (NumberFormatException e) {
                            logger().warning("Invalid font size: " + fontsize);
                        }
                    }

                    String fontFamily = instance.getAttribValue("fo:font-family");
                    if (fontFamily == null || fontFamily.isEmpty()) {
                        fontFamily = instance.getAttribValue("style:font-name");
                    }
                    if (fontFamily != null && !fontFamily.isEmpty()) {
                        style.setFontFamily(fontFamily);
                    }
                    break;

                case "style:table-cell-properties":
                    String backgroundColor = instance.getAttribValue("fo:background-color");
                    if (backgroundColor != null && !backgroundColor.equals("transparent")) {
                        try {
                            style.setBackgroundColor(new Color(backgroundColor));
                        } catch (IllegalArgumentException e) {
                            logger().warning(e.getMessage());
                        }
                    }

                    String verticalAlign = instance.getAttribValue("style:vertical-align");
                    if (verticalAlign != null) {
                        Style.VERTICAL_TEXT_ALIGMENT pos = null;
                        switch (verticalAlign.toLowerCase()) {
                            case "middle": pos = Style.VERTICAL_TEXT_ALIGMENT.Middle; break;
                            case "top": pos = Style.VERTICAL_TEXT_ALIGMENT.Top; break;
                            case "bottom": pos = Style.VERTICAL_TEXT_ALIGMENT.Bottom; break;
                        }
                        style.setVerticalTextAligment(pos);
                    }

                    String wrap = instance.getAttribValue("fo:wrap-option");
                    if (wrap != null) style.setWrap(wrap.equals("wrap"));

                    Borders borders = readBorders(instance);
                    if (borders != null) style.setBorders(borders);
                    break;

                case "style:paragraph-properties":
                    String align = instance.getAttribValue("fo:text-align");
                    if (align != null) {
                        Style.TEXT_ALIGMENT pos = null;
                        switch (align) {
                            case "center": pos = Style.TEXT_ALIGMENT.Center; break;
                            case "end": pos = Style.TEXT_ALIGMENT.Right; break;
                            case "start": pos = Style.TEXT_ALIGMENT.Left; break;
                        }
                        style.setTextAligment(pos);
                    }
                    break;

                case "style:map":
                    String key = instance.getAttribValue("style:apply-style-name");
                    String condition = instance.getAttribValue("style:condition");
                    if (key != null && condition != null) {
                        deferredMaps.add(new String[]{ownerName, key, condition});
                    }
                    break;
            }
        }
        return style;
    }

    /** Reads the fo:border attributes; null if there is no visible border. */
    private static Borders readBorders(XmlReaderInstance instance) {
        String all = instance.getAttribValue("fo:border");
        String top = instance.getAttribValue("fo:border-top");
        String bottom = instance.getAttribValue("fo:border-bottom");
        String left = instance.getAttribValue("fo:border-left");
        String right = instance.getAttribValue("fo:border-right");

        if (isBorderOff(all)) {
            all = null;
        } else if (isBorderOff(top) || isBorderOff(bottom) || isBorderOff(left) || isBorderOff(right)) {
            // Borders cannot turn off one side of a global border, so give each side its own
            if (top == null) top = all;
            if (bottom == null) bottom = all;
            if (left == null) left = all;
            if (right == null) right = all;
            all = null;
        }

        Borders borders = new Borders();
        if (all != null) {
            borders.setBorder(true);
            borders.setBorderProperties(all);
        }
        if (top != null && !isBorderOff(top)) {
            borders.setBorderTop(true);
            borders.setBorderTopProperties(top);
        }
        if (bottom != null && !isBorderOff(bottom)) {
            borders.setBorderBottom(true);
            borders.setBorderBottomProperties(bottom);
        }
        if (left != null && !isBorderOff(left)) {
            borders.setBorderLeft(true);
            borders.setBorderLeftProperties(left);
        }
        if (right != null && !isBorderOff(right)) {
            borders.setBorderRight(true);
            borders.setBorderRightProperties(right);
        }
        return borders.anyBorder() ? borders : null;
    }

    /** True if a border is given but its line style is none or hidden, or it is blank. */
    private static boolean isBorderOff(String border) {
        if (border == null) return false;
        String value = border.trim();
        if (value.isEmpty()) return true;
        for (String part : value.split("\\s+")) {
            if (part.equals("none") || part.equals("hidden")) return true;
        }
        return false;
    }

    private ColumnStyle readColumnStyleEntry(XmlReaderInstance reader) {
        ColumnStyle style = new ColumnStyle();
        while (reader.hasNext()) {
            XmlReaderInstance instance = reader.nextElement("style:table-column-properties");
            if (instance == null) return style;
            String columnWidth = instance.getAttribValue("style:column-width");
            if (columnWidth != null) style.setWidth(columnWidth);
        }
        return style;
    }

    private RowStyle readRowStyleEntry(XmlReaderInstance reader) {
        RowStyle style = new RowStyle();
        while (reader.hasNext()) {
            XmlReaderInstance instance = reader.nextElement("style:table-row-properties");
            if (instance == null) return style;
            String rowHeight = instance.getAttribValue("style:row-height");
            if (rowHeight != null) style.setHeight(rowHeight);
        }
        return style;
    }

    private TableStyle readTableStyleEntry(XmlReaderInstance reader) {
        TableStyle style = new TableStyle();
        while (reader.hasNext()) {
            XmlReaderInstance instance = reader.nextElement("style:table-properties");
            if (instance == null) return style;
            String display = instance.getAttribValue("table:display");
            if (display != null) style.setHidden(display.equals("false"));
            String tabColorStr = instance.getAttribValue("table:tab-color");
            if (tabColorStr != null && !tabColorStr.isEmpty()) {
                try {
                    style.setTabColor(new Color(tabColorStr));
                } catch (Exception ignored) {}
            }
        }
        return style;
    }

    public Style getCellStyle(String name) {
        return cellStyles.get(name);
    }

    public ColumnStyle getColumnStyle(String name) {
        return columnStyles.get(name);
    }

    public RowStyle getRowStyle(String name) {
        return rowStyles.get(name);
    }

    public TableStyle getTableStyle(String name) {
        return tableStyles.get(name);
    }

    private Logger logger() {
        return options == null ? Logger.getLogger("ODS_Reader") : options.getLogger();
    }
}
