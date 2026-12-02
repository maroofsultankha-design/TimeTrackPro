package com.timetrack.web;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Draws the two charts as inline SVG on the server, so the browser needs no JavaScript library. */
public final class Charts {
    private static final String[] PALETTE = {"#1F7A7A", "#F2A33A", "#0F2A2E", "#5BB5A2", "#C0392B", "#8E9BA0", "#B9C9C7"};

    private Charts() { }

    /** Bar chart. A negative target means "no target line". */
    public static String bar(String title, Map<String, Double> data, double target) {
        int w = 640, h = 280, left = 44, right = 16, top = 40, bottom = 36;
        int pw = w - left - right, ph = h - top - bottom;
        StringBuilder sb = new StringBuilder();
        sb.append("<svg class=\"chart\" viewBox=\"0 0 ").append(w).append(' ').append(h)
          .append("\" role=\"img\" aria-label=\"").append(Html.esc(title)).append("\">");
        sb.append("<text x=\"14\" y=\"24\" class=\"ct\">").append(Html.esc(title)).append("</text>");
        if (data.isEmpty()) {
            sb.append("<text x=\"").append(w / 2).append("\" y=\"").append(h / 2)
              .append("\" text-anchor=\"middle\" class=\"cl\">No data for this period</text></svg>");
            return sb.toString();
        }
        double max = Math.max(1, target);
        for (double v : data.values()) max = Math.max(max, v);
        double step = niceStep(max / 4);
        double axisMax = Math.ceil(max / step) * step;

        for (double v = 0; v <= axisMax + 1e-9; v += step) {
            double y = top + ph - v / axisMax * ph;
            sb.append(String.format(Locale.ROOT, "<line x1=\"%d\" y1=\"%.1f\" x2=\"%d\" y2=\"%.1f\" class=\"grid\"/>", left, y, left + pw, y));
            sb.append(String.format(Locale.ROOT, "<text x=\"%d\" y=\"%.1f\" text-anchor=\"end\" class=\"cl\">%s</text>", left - 6, y + 4, num(v)));
        }
        int n = data.size();
        double slot = (double) pw / n;
        double barW = Math.min(40, slot * 0.62);
        int every = (int) Math.ceil(n / Math.max(1.0, pw / 54.0));
        int i = 0;
        for (Map.Entry<String, Double> e : data.entrySet()) {
            double x = left + slot * i + (slot - barW) / 2;
            double bh = e.getValue() / axisMax * ph;
            if (bh > 0) {
                sb.append(String.format(Locale.ROOT, "<rect x=\"%.1f\" y=\"%.1f\" width=\"%.1f\" height=\"%.1f\" class=\"bar\"><title>%s: %s h</title></rect>",
                        x, top + ph - bh, barW, bh, Html.esc(e.getKey()), num(e.getValue())));
            }
            if (i % every == 0) {
                sb.append(String.format(Locale.ROOT, "<text x=\"%.1f\" y=\"%d\" text-anchor=\"middle\" class=\"cl\">%s</text>",
                        x + barW / 2, top + ph + 16, Html.esc(e.getKey())));
            }
            i++;
        }
        if (target > 0) {
            double y = top + ph - target / axisMax * ph;
            sb.append(String.format(Locale.ROOT, "<line x1=\"%d\" y1=\"%.1f\" x2=\"%d\" y2=\"%.1f\" class=\"target\"/>", left, y, left + pw, y));
            sb.append(String.format(Locale.ROOT, "<text x=\"%d\" y=\"%.1f\" text-anchor=\"end\" class=\"cl target-t\">Target %s h</text>", left + pw, y - 5, num(target)));
        }
        return sb.append("</svg>").toString();
    }

    /** Donut chart with legend; slices after the sixth are grouped into "Other". */
    public static String donut(String title, Map<String, Double> data) {
        Map<String, Double> slices = new java.util.LinkedHashMap<>();
        double other = 0;
        int k = 0;
        for (Map.Entry<String, Double> e : data.entrySet()) {
            if (k++ < 6) slices.put(e.getKey(), e.getValue()); else other += e.getValue();
        }
        if (other > 0) slices.put("Other", other);
        double total = slices.values().stream().mapToDouble(Double::doubleValue).sum();

        StringBuilder sb = new StringBuilder();
        sb.append("<svg class=\"chart\" viewBox=\"0 0 420 280\" role=\"img\" aria-label=\"").append(Html.esc(title)).append("\">");
        sb.append("<text x=\"14\" y=\"24\" class=\"ct\">").append(Html.esc(title)).append("</text>");
        if (total <= 0) {
            sb.append("<text x=\"210\" y=\"150\" text-anchor=\"middle\" class=\"cl\">No data for this period</text></svg>");
            return sb.toString();
        }
        double cx = 110, cy = 160, r = 82, inner = 46, angle = -Math.PI / 2;
        int i = 0;
        List<String> legend = new ArrayList<>();
        for (Map.Entry<String, Double> e : slices.entrySet()) {
            double sweep = e.getValue() / total * 2 * Math.PI;
            String color = PALETTE[i % PALETTE.length];
            if (slices.size() == 1) {   // a single slice is a full ring: an arc cannot start and end at one point
                sb.append(String.format(Locale.ROOT, "<circle cx=\"%.0f\" cy=\"%.0f\" r=\"%.0f\" fill=\"%s\"/>", cx, cy, r, color));
            } else {
                double a2 = angle + sweep;
                int large = sweep > Math.PI ? 1 : 0;
                sb.append(String.format(Locale.ROOT,
                        "<path d=\"M %.2f %.2f A %.0f %.0f 0 %d 1 %.2f %.2f L %.2f %.2f A %.0f %.0f 0 %d 0 %.2f %.2f Z\" fill=\"%s\"><title>%s: %s h</title></path>",
                        cx + r * Math.cos(angle), cy + r * Math.sin(angle), r, r, large, cx + r * Math.cos(a2), cy + r * Math.sin(a2),
                        cx + inner * Math.cos(a2), cy + inner * Math.sin(a2), inner, inner, large, cx + inner * Math.cos(angle), cy + inner * Math.sin(angle),
                        color, Html.esc(e.getKey()), num(e.getValue())));
                angle = a2;
            }
            String name = e.getKey().length() > 20 ? e.getKey().substring(0, 19) + "…" : e.getKey();
            legend.add(String.format(Locale.ROOT, "<rect x=\"215\" y=\"%d\" width=\"11\" height=\"11\" fill=\"%s\"/><text x=\"232\" y=\"%d\" class=\"cl\">%s  %sh</text>",
                    60 + i * 22, color, 70 + i * 22, Html.esc(name), num(e.getValue())));
            i++;
        }
        sb.append(String.format(Locale.ROOT, "<circle cx=\"%.0f\" cy=\"%.0f\" r=\"%.0f\" class=\"hole\"/>", cx, cy, inner));
        legend.forEach(sb::append);
        return sb.append("</svg>").toString();
    }

    private static double niceStep(double raw) {
        double mag = Math.pow(10, Math.floor(Math.log10(raw)));
        double norm = raw / mag;
        return (norm <= 1 ? 1 : norm <= 2 ? 2 : norm <= 5 ? 5 : 10) * mag;
    }

    private static String num(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v);
    }
}
