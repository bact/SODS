// SPDX-FileType: SOURCE
// SPDX-License-Identifier: Unlicense

package com.github.miachm.sods;

import java.util.Objects;

/**
 * An immutable data format: how a cell's content is interpreted and shown. Use it with
 * {@link Style#setDataFormat(DataFormat)}:
 *
 * <pre>{@code
 * Style style = new Style();
 * style.setDataFormat(DataFormat.number("#,##0.00"));
 * range.setStyle(style);
 * }</pre>
 *
 * <p>Number patterns are a strict subset of {@link java.text.DecimalFormat} patterns. Every
 * accepted pattern means the same in Java with {@code Locale.US}. Anything else throws an
 * {@link IllegalArgumentException} that explains the problem and a fix.
 *
 * <p>Accepted:
 *
 * <ul>
 *     <li>{@code 0.00} gives {@code 1234.50}</li>
 *     <li>{@code #,##0.00} gives {@code 1,234.50}</li>
 *     <li>{@code 000} gives {@code 005} for 5</li>
 *     <li>{@code 0.0%} gives {@code 50.0%} for 0.5</li>
 *     <li>{@code $#,##0.00} gives {@code $1,234.50}</li>
 *     <li>{@code 0.00 m} gives {@code 1234.50 m} (as in Java, unquoted letters
 *         other than {@code E} are literal text)</li>
 * </ul>
 *
 * <p>Symbols: {@code 0} is a mandatory digit, {@code #} an optional integer
 * digit (before any {@code 0}), {@code ,} grouping (exactly three digits after
 * the last comma), {@code .} the decimal point (only {@code 0} after it) and
 * {@code %} a percentage, once, before or after the number. A pattern needs
 * at least one {@code 0} or {@code #}, in a single run.
 *
 * <p>Rejected, use instead:
 *
 * <ul>
 *     <li>{@code 0.0#} (optional fraction digits): {@code 0.00}</li>
 *     <li>{@code 0;-0} (separate negative section): {@code 0}; the minus is automatic</li>
 *     <li>{@code -0.00}: remove the sign, the minus is automatic (a quoted
 *         {@code '-'} prints on every value); a {@code +} is literal text</li>
 *     <li>{@code 000-00-0000} (digits after literal text): one run of digits only,
 *         or store such codes as text with {@link #TEXT}</li>
 *     <li>more than 309 integer or 340 decimal zeros (Java's limits): fewer zeros</li>
 *     <li>{@code #} or {@code #,###} (spreadsheets show zero as empty): {@code 0} or {@code #,##0}</li>
 *     <li>{@code _}, {@code *}, {@code ?}, {@code [}, {@code ]}, {@code \}
 *         (spreadsheet codes): remove them</li>
 *     <li>{@code E}: quote it to print it</li>
 *     <li>{@code "text"}: {@code 'text'}</li>
 *     <li>{@code ‰} (per mille): {@code %}, or quote it to print it</li>
 *     <li>{@code ¤}: write the currency symbol itself</li>
 * </ul>
 *
 * <p>Office software rounds half up and Java half even: {@code 0} shows 2.5 as {@code 3} in office
 * software and {@code 2} in Java. Java also keeps the minus of a value that rounds to zero
 * ({@code -0.00}), and shows more than 15 significant digits.
 */
public final class DataFormat {

    /** The kind of a {@link DataFormat}. */
    public enum Kind {
        /** Plain text. */
        TEXT,
        /** A date pattern. Only {@link #ISO_DATE} for now. */
        DATE_TIME,
        /** A number pattern. */
        NUMBER
    }

    /**
     * Plain text: the content is never interpreted. The pattern is
     * {@code @}, the same as {@code Style.setDataStyle("@")}.
     */
    public static final DataFormat TEXT = new DataFormat(Kind.TEXT, "@");

    /**
     * The ISO 8601 date, the same as {@code Style.setDataStyle("YYYY-MM-DD")}. It is the format
     * applied automatically to a cell that is given a {@link java.time.LocalDate}.
     */
    public static final DataFormat ISO_DATE = new DataFormat(Kind.DATE_TIME, "yyyy-MM-dd");

    private final Kind kind;
    private final String pattern;

    private DataFormat(Kind kind, String pattern) {
        this.kind = kind;
        this.pattern = pattern;
    }

    /**
     * Creates a number format from a {@code DecimalFormat} pattern.
     * See the class description for the accepted syntax.
     *
     * @param pattern the pattern, such as {@code 0.00} or {@code #,##0.00}
     * @return the format
     * @throws NullPointerException if {@code pattern} is {@code null}
     * @throws IllegalArgumentException if the pattern is not accepted; the
     *         message explains the problem and a fix
     */
    public static DataFormat number(String pattern) {
        Objects.requireNonNull(pattern, "pattern can not be null");
        NumberPattern.parse(pattern);
        return new DataFormat(Kind.NUMBER, pattern);
    }

    /**
     * Returns the kind of this format.
     *
     * @return the kind
     */
    public Kind getKind() {
        return kind;
    }

    /**
     * Returns the pattern as it was given, or {@code @} for {@link #TEXT}. After saving and loading,
     * it can be another pattern for the same format, such as {@code 0.00} for {@code #0.00}; the two
     * formats are not equal.
     *
     * @return the pattern
     */
    public String getPattern() {
        return pattern;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        DataFormat other = (DataFormat) o;
        return kind == other.kind && pattern.equals(other.pattern);
    }

    @Override
    public int hashCode() {
        return 31 * kind.hashCode() + pattern.hashCode();
    }

    /**
     * Returns the kind and the pattern, such as {@code NUMBER 0.00}.
     *
     * @return the description
     */
    @Override
    public String toString() {
        return kind + " " + pattern;
    }
}
