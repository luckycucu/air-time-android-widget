package com.airtime.widget;

/** Widget sizes: the three launcher entries and their fallback metrics. */
public enum WidgetKind {
    // The fallback metrics double as the preview aspect ratio. They follow the
    // real launcher cells (about 90×100dp per cell) so the in-app preview and
    // the home screen render the clock at the same visual size.
    TALL("2×3", Widget2x3.class, 180, 300),
    WIDE("4×2", Widget4x2.class, 360, 200),
    LARGE("4×3", Widget4x4.class, 360, 300);

    public final String cells;
    public final Class<?> provider;
    public final int fallbackWidth;
    public final int fallbackHeight;

    WidgetKind(String cells, Class<?> provider, int fallbackWidth, int fallbackHeight) {
        this.cells = cells;
        this.provider = provider;
        this.fallbackWidth = fallbackWidth;
        this.fallbackHeight = fallbackHeight;
    }

    public static WidgetKind fromProvider(String className) {
        if (className != null && className.endsWith("Widget4x4")) {
            return LARGE;
        }
        if (className != null && className.endsWith("Widget4x2")) {
            return WIDE;
        }
        return TALL;
    }
}
