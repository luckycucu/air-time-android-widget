#!/usr/bin/env python3
"""Generate the per-font clock blocks used by the widget RemoteViews.

RemoteViews cannot change a TextView typeface at runtime, so the digit font is
selected by choosing a different nested layout.  Every block has the same ids;
only the font family differs.
"""

from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "app" / "src" / "main" / "res" / "layout"

FONTS = {
    "system": "sans-serif-medium",
    "outfit": "@font/outfit_light",
    "nunito": "@font/nunito_black",
    "barlow": "@font/barlow_thin",
    "rubik": "@font/rubik_bold",
    "space": "@font/spacegrotesk_bold",
    "bahiana": "@font/bahiana_regular",
    "jetbrains": "@font/jetbrains_mono_bold",
}

TEMPLATE = """<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/clock_block"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_gravity="center"
    android:gravity="center_horizontal"
    android:orientation="vertical">

    <LinearLayout
        android:id="@+id/clock_inline"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:gravity="bottom"
        android:orientation="horizontal">

        <TextClock
            android:id="@+id/widget_time_hour"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:fontFamily="__FONT__"
            android:format12Hour="h"
            android:format24Hour="HH"
            android:includeFontPadding="false"
            android:letterSpacing="0.015"
            android:singleLine="true"
            android:textColor="#FFFFFFFF"
            android:textSize="64sp" />

        <TextView
            android:id="@+id/widget_time_colon"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:fontFamily="__FONT__"
            android:includeFontPadding="false"
            android:letterSpacing="0.015"
            android:text=":"
            android:textColor="#FFFFFFFF"
            android:textSize="64sp" />

        <TextClock
            android:id="@+id/widget_time_minute"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:fontFamily="__FONT__"
            android:format12Hour="mm"
            android:format24Hour="mm"
            android:includeFontPadding="false"
            android:letterSpacing="0.015"
            android:singleLine="true"
            android:textColor="#FFFFFFFF"
            android:textSize="64sp" />

        <TextClock
            android:id="@+id/widget_seconds"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginStart="2dp"
            android:fontFamily="__FONT__"
            android:format12Hour="ss"
            android:format24Hour="ss"
            android:includeFontPadding="false"
            android:singleLine="true"
            android:textColor="#B8FFFFFF"
            android:textSize="14sp"
            android:visibility="gone" />
    </LinearLayout>

    <LinearLayout
        android:id="@+id/clock_stack"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:gravity="center_horizontal"
        android:orientation="vertical"
        android:visibility="gone">

        <LinearLayout
            android:id="@+id/clock_hour_row"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:gravity="bottom"
            android:orientation="horizontal">

            <TextClock
                android:id="@+id/widget_hour"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:fontFamily="__FONT__"
                android:format12Hour="h"
                android:format24Hour="HH"
                android:includeFontPadding="false"
                android:letterSpacing="0.04"
                android:singleLine="true"
                android:textColor="#FFFFFFFF"
                android:textSize="64sp" />

            <TextView
                android:id="@+id/widget_hour_pad"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginStart="2dp"
                android:fontFamily="__FONT__"
                android:includeFontPadding="false"
                android:singleLine="true"
                android:text="00"
                android:textColor="#B8FFFFFF"
                android:textSize="14sp"
                android:visibility="gone" />
        </LinearLayout>

        <LinearLayout
            android:id="@+id/clock_minute"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginTop="-4dp"
            android:gravity="bottom"
            android:orientation="horizontal">

            <TextClock
                android:id="@+id/widget_minute"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:fontFamily="__FONT__"
                android:format12Hour="mm"
                android:format24Hour="mm"
                android:includeFontPadding="false"
                android:letterSpacing="0.04"
                android:singleLine="true"
                android:textColor="#FFFFFFFF"
                android:textSize="64sp" />

            <TextClock
                android:id="@+id/widget_seconds_stack"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginStart="2dp"
                android:fontFamily="__FONT__"
                android:format12Hour="ss"
                android:format24Hour="ss"
                android:includeFontPadding="false"
                android:singleLine="true"
                android:textColor="#B8FFFFFF"
                android:textSize="14sp"
                android:visibility="gone" />
        </LinearLayout>
    </LinearLayout>
</LinearLayout>
"""


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    for key, family in FONTS.items():
        path = OUT / f"clock_block_{key}.xml"
        path.write_text(TEMPLATE.replace("__FONT__", family), encoding="utf-8")
        print(path.name)


if __name__ == "__main__":
    main()
