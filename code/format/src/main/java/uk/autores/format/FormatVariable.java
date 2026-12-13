// Copyright 2024-2025 https://github.com/autores-uk/format/blob/main/LICENSE.txt
// SPDX-License-Identifier: Apache-2.0
package uk.autores.format;

import java.util.Locale;

/**
 * Represents indexed variable expression like <code>{1,number,currency}</code>.
 */
public final class FormatVariable extends Formatter {
    private static final int MAX_INTERNED = 5;
    private static final FormatVariable[] INTERNED = new FormatVariable[FmtType.values().length * MAX_INTERNED];

    private final String raw;
    private final int index;
    private final FmtType type;
    private final FmtStyle style;
    private final String subformat;

    private FormatVariable(String raw, int index, FmtType type, FmtStyle style, String subformat) {
        this.raw = raw;
        this.index = index;
        this.type = type;
        this.style = style;
        this.subformat = subformat;
    }

    static FormatVariable from(String raw, int index, FmtType type, FmtStyle style, String subformat) {
        if (style == FmtStyle.NONE && index < MAX_INTERNED && match(raw, type)) {
            return interned(index, type);
        }
        return new FormatVariable(raw, index, type, style, subformat);
    }

    private static boolean match(String raw, FmtType type) {
        if (type != FmtType.NONE) {
            var label = type.label();
            for (int i = 0, l = label.length(); i < l; i++) {
                if (label.charAt(i) != raw.charAt(i + 3)) {
                    return false;
                }
            }
        }
        return true;
    }
    
    private static FormatVariable interned(int index, FmtType type) {
        int offset = MAX_INTERNED * type.ordinal() + index;
        var fv = INTERNED[offset];
        if (fv == null) {
            synchronized(INTERNED) {
                var expr = "{" + index;
                if (type != FmtType.NONE) {
                    expr += ',' + type.label();
                }
                expr += '}';
                fv = new FormatVariable(expr, index, type, FmtStyle.NONE, "");
                INTERNED[offset] = fv;
            }
        }
        return fv;
    }

    /**
     * Ordinal of the argument used to populate this variable.
     *
     * @return zero-based index
     */
    public int index() {
        return index;
    }

    /**
     * The format type like "number", "dtf_datetime", etc.
     * {@link FmtType#NONE} if no type specified in expression.
     *
     * @return format type
     */
    public FmtType type() {
        return type;
    }

    /**
     * Format style like "integer", "currency", etc.
     * {@link FmtStyle#NONE} if not specified in the expression.
     * {@link FmtStyle#SUBFORMAT} if not a match for {@link FmtType#styles()}.
     *
     * @return format type specific style
     */
    public FmtStyle style() {
        return style;
    }

    /**
     * A custom style expression.
     * Populated when {@link FmtStyle#SUBFORMAT} is returned by {@link #style()}.
     *
     * @return sub-format pattern or empty string
     */
    public String subformat() {
        return subformat;
    }

    /**
     * <p>
     *     Formats the variable and appends it to the buffer.
     * </p>
     * <p>
     *     The argument array must contain a suitable element at {@link #index()}.
     * </p>
     *
     * @param l    the locale
     * @param buf  the target buffer
     * @param args array of arguments containing elements for any indices evaluated
     */
    @Override
    public void formatTo(Locale l, StringBuffer buf,  Object... args) {
        type.formatter.format(l, this, buf, args);
    }

    @Override
    public String toString() {
        return raw;
    }

    /**
     * Lax test for compatibility.
     * Variables are considered compatible if their {@link FmtType#argType()}s
     * are the same or one is {@link Object}.
     *
     * @param reference variable to check against
     * @param candidate possible source of incompatibilities
     * @return true if compatible
     *
     * @since 17.2.0
     */
    public static boolean laxMatch(FormatVariable reference, FormatVariable candidate) {
        if (reference.index != candidate.index()) {
            throw new IllegalArgumentException("Index mismatch: " + reference + " != " + candidate);
        }
        Class<?> r = reference.type().argType();
        if (r == Object.class) {
            return true;
        }
        Class<?> c = candidate.type().argType();
        return c == Object.class
                || c == r;
    }

    /**
     * Strict test for compatibility.
     * Variables are considered compatible only if their {@link FormatVariable#type()}s
     * are the same.
     *
     * @param reference variable to check against
     * @param candidate possible source of incompatibilities
     * @return true if compatible
     *
     * @since 17.2.0
     */
    public static boolean strictMatch(FormatVariable reference, FormatVariable candidate) {
        if (reference.index != candidate.index()) {
            throw new IllegalArgumentException("Index mismatch: " + reference + " != " + candidate);
        }
        return reference.type() == candidate.type();
    }

    void requireNonNull(Object arg) {
        if (arg == null) {
            var msg = "Argument " + this.raw + " cannot be null";
            throw new NullPointerException(msg);
        }
    }
}
