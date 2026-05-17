package com.example.reportgen.service;

import com.example.reportgen.model.ChartOutput;
import org.knowm.xchart.*;
import org.knowm.xchart.BitmapEncoder.BitmapFormat;
import org.knowm.xchart.VectorGraphicsEncoder.VectorGraphicsFormat;
import org.knowm.xchart.style.markers.SeriesMarkers;
import org.springframework.stereotype.Service;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;

@Service
public class ChartGenerationService {

    public Map<String, ChartOutput> generateCharts(String reportType, Map<String, Object> data) {
        Map<String, ChartOutput> result = new HashMap<>();
        if ("mortgage".equalsIgnoreCase(reportType)) {
            result.put("balanceChart", buildMortgageBalanceChart(data));
            result.put("interestPrincipalChart", buildMortgageInterestPrincipalChart(data));
        } else if ("precipitation".equalsIgnoreCase(reportType)) {
            result.put("monthlyLineChart", buildPrecipitationLineChart(data));
            result.put("yearlyPieChart", buildPrecipitationPieChart(data));
        }
        return result;
    }

    private ChartOutput buildMortgageBalanceChart(Map<String, Object> data) {
        List<Map<String, Object>> schedule = extractList(data, "amortizationSchedule");
        List<Integer> x = new ArrayList<>();
        List<Double> y = new ArrayList<>();
        if (schedule != null) {
            for (int i = 0; i < schedule.size(); i++) {
                Map<String, Object> row = schedule.get(i);
                x.add(i);
                y.add(parseDouble(row.get("balance")));
            }
        }
        XYChart chart = new XYChartBuilder().width(700).height(400)
                .title("Balance Graph").xAxisTitle("").yAxisTitle("USD ($)").build();
        chart.getStyler().setLegendVisible(false);
        chart.getStyler().setXAxisTicksVisible(false);
        chart.getStyler().setPlotBackgroundColor(Color.WHITE);
        chart.getStyler().setPlotGridLinesColor(new Color(230, 230, 230));
        XYSeries series = chart.addSeries("Balance", x, y);
        series.setMarker(SeriesMarkers.NONE);
        series.setLineColor(new Color(0xC0, 0x50, 0x4D));
        series.setLineWidth(2.5f);
        return encodeXY(chart);
    }

    private ChartOutput buildMortgageInterestPrincipalChart(Map<String, Object> data) {
        List<Map<String, Object>> schedule = extractList(data, "amortizationSchedule");
        List<Integer> x = new ArrayList<>();
        List<Double> interest = new ArrayList<>();
        List<Double> principal = new ArrayList<>();
        if (schedule != null) {
            for (int i = 0; i < schedule.size(); i++) {
                Map<String, Object> row = schedule.get(i);
                x.add(i);
                interest.add(parseDouble(row.get("interest")));
                principal.add(parseDouble(row.get("principal")));
            }
        }
        XYChart chart = new XYChartBuilder().width(700).height(400)
                .title("Interest / Principal").xAxisTitle("").yAxisTitle("USD ($)").build();
        chart.getStyler().setXAxisTicksVisible(false);
        chart.getStyler().setPlotBackgroundColor(Color.WHITE);
        chart.getStyler().setPlotGridLinesColor(new Color(230, 230, 230));
        XYSeries s1 = chart.addSeries("Interest", x, interest);
        s1.setMarker(SeriesMarkers.NONE);
        s1.setLineColor(new Color(0xC0, 0x50, 0x4D));
        s1.setLineWidth(2.5f);
        XYSeries s2 = chart.addSeries("Principal", x, principal);
        s2.setMarker(SeriesMarkers.NONE);
        s2.setLineColor(new Color(0x4F, 0x81, 0xBD));
        s2.setLineWidth(2.5f);
        return encodeXY(chart);
    }

    private ChartOutput buildPrecipitationLineChart(Map<String, Object> data) {
        List<Map<String, Object>> cities = extractList(data, "cities");
        List<String> monthNames = Arrays.asList("Jan", "Feb", "Mar", "Apr", "May", "Jun",
                "Jul", "Aug", "Sep", "Oct", "Nov", "Dec");
        XYChart chart = new XYChartBuilder().width(800).height(450)
                .title("Average Precipitation per Month").xAxisTitle("Month").yAxisTitle("mm").build();
        chart.getStyler().setPlotBackgroundColor(Color.WHITE);
        chart.getStyler().setPlotGridLinesColor(new Color(230, 230, 230));
        if (cities != null) {
            for (Map<String, Object> city : cities) {
                String name = String.valueOf(city.getOrDefault("name", "City"));
                List<?> monthlyRaw = (List<?>) city.get("monthly");
                List<Integer> x = new ArrayList<>();
                List<Double> monthly = new ArrayList<>();
                if (monthlyRaw != null) {
                    for (int i = 0; i < monthlyRaw.size() && i < 12; i++) {
                        x.add(i);
                        monthly.add(parseDouble(monthlyRaw.get(i)));
                    }
                }
                while (monthly.size() < 12) {
                    x.add(monthly.size());
                    monthly.add(0.0);
                }
                XYSeries s = chart.addSeries(name, x, monthly);
                s.setMarker(SeriesMarkers.CIRCLE);
            }
        }
        return encodeXY(chart);
    }

    private ChartOutput buildPrecipitationPieChart(Map<String, Object> data) {
        List<Map<String, Object>> cities = extractList(data, "cities");
        PieChart chart = new PieChartBuilder().width(500).height(400)
                .title("Average Precipitation per Year").build();
        if (cities != null) {
            for (Map<String, Object> city : cities) {
                String name = String.valueOf(city.getOrDefault("name", "City"));
                double total = parseDouble(city.get("total"));
                chart.addSeries(name, total);
            }
        }
        return encodePie(chart);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> extractList(Map<String, Object> data, String key) {
        Object val = data.get(key);
        if (val instanceof List) return (List<Map<String, Object>>) val;
        return null;
    }

    private double parseDouble(Object o) {
        if (o == null) return 0.0;
        if (o instanceof Number n) return n.doubleValue();
        String s = o.toString().replace("$", "").replace(",", "").trim();
        try { return Double.parseDouble(s); } catch (NumberFormatException e) { return 0.0; }
    }

    private ChartOutput encodeXY(XYChart chart) {
        try {
            ByteArrayOutputStream svgStream = new ByteArrayOutputStream();
            VectorGraphicsEncoder.saveVectorGraphic(chart, svgStream, VectorGraphicsFormat.SVG);
            String svg = svgStream.toString(StandardCharsets.UTF_8);
            byte[] pngBytes = BitmapEncoder.getBitmapBytes(chart, BitmapFormat.PNG);
            String png = Base64.getEncoder().encodeToString(pngBytes);
            return new ChartOutput(svg, png);
        } catch (Exception e) {
            throw new RuntimeException("Chart encoding failed", e);
        }
    }

    private ChartOutput encodePie(PieChart chart) {
        try {
            byte[] pngBytes = BitmapEncoder.getBitmapBytes(chart, BitmapFormat.PNG);
            String png = Base64.getEncoder().encodeToString(pngBytes);
            String svg = "";
            try {
                ByteArrayOutputStream svgStream = new ByteArrayOutputStream();
                VectorGraphicsEncoder.saveVectorGraphic(chart, svgStream, VectorGraphicsFormat.SVG);
                svg = svgStream.toString(StandardCharsets.UTF_8);
            } catch (Exception ignored) {
                // PieChart SVG may not be supported in all XChart versions; PNG is sufficient
            }
            return new ChartOutput(svg, png);
        } catch (Exception e) {
            throw new RuntimeException("Chart encoding failed", e);
        }
    }
}