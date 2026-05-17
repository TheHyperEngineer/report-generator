package com.example.reportgen.config;

import com.example.reportgen.model.ReportTemplate;
import com.example.reportgen.repository.ReportTemplateRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class TemplateSeeder implements CommandLineRunner {

    private final ReportTemplateRepository repo;

    public TemplateSeeder(ReportTemplateRepository repo) {
        this.repo = repo;
    }

    @Override
    public void run(String... args) {
        if (repo.count() > 0) return;

        // ---------- MORTGAGE TEMPLATE ----------
        ReportTemplate mortgage = new ReportTemplate();
        mortgage.setReportType("mortgage");
        mortgage.setCssOverrides("""
            @page { size: A4; margin: 1.5cm; }
            body { font-family: Arial, sans-serif; color: #333; font-size: 10pt; }
            h2 { color: #2c3e50; border-bottom: 2px solid #3498db; padding-bottom: 5px; }
            .summary-table { width: 60%; border-collapse: collapse; margin: 15px 0; }
            .summary-table td { border: 1px solid #ddd; padding: 6px; }
            .summary-table td:first-child { font-weight: bold; background: #f8f9fa; width: 40%; }
            .chart-container { text-align: center; margin: 20px 0; }
            .chart-container svg, .chart-container img { max-width: 100%; height: auto; }
            table.schedule { width: 100%; border-collapse: collapse; font-size: 8pt; margin-top: 15px; }
            table.schedule th { background: #3498db; color: white; padding: 5px; border: 1px solid #2980b9; }
            table.schedule td { padding: 4px; border: 1px solid #ddd; text-align: right; }
            table.schedule tr:nth-child(even) { background: #f8f9fa; }
            table.schedule td:first-child { text-align: left; }
        """);
        mortgage.setHtmlTemplate("""
            <h2>Mortgage Overview</h2>
            <table class="summary-table">
              <tr><td>Loan Amount</td><td th:text="${data.loanAmount}">$250,000.00</td></tr>
              <tr><td>Start Date</td><td th:text="${data.startDate}">2005-08-09</td></tr>
              <tr><td>Loan Term</td><td th:text="${data.term}">30 years</td></tr>
              <tr><td>Interest Rate</td><td th:text="${data.interestRate}">6.5%</td></tr>
              <tr><td>Property Tax</td><td th:text="${data.propertyTax}">1.25%</td></tr>
              <tr><td>PMI Rate</td><td th:text="${data.pmiRate}">0.5%</td></tr>
              <tr><td>Monthly Payment</td><td th:text="${data.monthlyPayment}">$1,944.75</td></tr>
              <tr><td>Pay-off Date</td><td th:text="${data.payOffDate}">July 2035</td></tr>
              <tr><td>Total Interest</td><td th:text="${data.totalInterest}">$318,861.22</td></tr>
              <tr><td>Total Tax</td><td th:text="${data.totalTax}">$93,750.00</td></tr>
              <tr><td>Total PMI</td><td th:text="${data.totalPMI}">$37,500.00</td></tr>
            </table>

            <div class="chart-container">
              <div th:if="${!emailMode}" th:utext="${charts.balanceChart?.svgInline}"></div>
              <img th:if="${emailMode}" th:src="'data:image/png;base64,' + ${charts.balanceChart?.pngBase64}" alt="Balance Chart"/>
            </div>

            <div class="chart-container">
              <div th:if="${!emailMode}" th:utext="${charts.interestPrincipalChart?.svgInline}"></div>
              <img th:if="${emailMode}" th:src="'data:image/png;base64,' + ${charts.interestPrincipalChart?.pngBase64}" alt="Interest/Principal Chart"/>
            </div>

            <h3>Amortization Schedule</h3>
            <table class="schedule">
              <thead>
                <tr><th>Month</th><th>Interest</th><th>Principal</th><th>Balance</th></tr>
              </thead>
              <tbody>
                <tr th:each="row : ${data.amortizationSchedule}">
                  <td th:text="${row.month}">Aug 2005</td>
                  <td th:text="${row.interest}">$1,354.17</td>
                  <td th:text="${row.principal}">$226.00</td>
                  <td th:text="${row.balance}">$249,774.00</td>
                </tr>
              </tbody>
            </table>
        """);
        repo.save(mortgage);

        // ---------- PRECIPITATION TEMPLATE ----------
        ReportTemplate precip = new ReportTemplate();
        precip.setReportType("precipitation");
        precip.setCssOverrides("""
            @page { size: A4 landscape; margin: 1cm; }
            body { font-family: Helvetica, Arial, sans-serif; font-size: 9pt; color: #222; }
            h2 { color: #2c3e50; border-bottom: 2px solid #27ae60; padding-bottom: 5px; }
            .chart-container { text-align: center; margin: 15px 0; }
            .chart-container svg, .chart-container img { max-width: 100%; height: auto; }
            table { width: 100%; border-collapse: collapse; font-size: 8.5pt; margin-top: 10px; }
            th { background: #90EE90; color: #000; padding: 6px 3px; border: 1px solid #66cc66; font-weight: bold; }
            td { border: 1px solid #bbb; padding: 4px; text-align: right; }
            td:first-child { text-align: left; font-weight: bold; }
            td.total { font-weight: bold; background: #f0f8ff; }
            tr:nth-child(even) { background: #fafafa; }
        """);
        precip.setHtmlTemplate("""
            <h2>Average Precipitation Report</h2>

            <div class="chart-container">
              <div th:if="${!emailMode}" th:utext="${charts.monthlyLineChart?.svgInline}"></div>
              <img th:if="${emailMode}" th:src="'data:image/png;base64,' + ${charts.monthlyLineChart?.pngBase64}" alt="Monthly Chart"/>
            </div>

            <div class="chart-container">
              <div th:if="${!emailMode}" th:utext="${charts.yearlyPieChart?.svgInline}"></div>
              <img th:if="${emailMode}" th:src="'data:image/png;base64,' + ${charts.yearlyPieChart?.pngBase64}" style="max-width:420px" alt="Yearly Chart"/>
            </div>

            <table>
              <thead>
                <tr>
                  <th>City</th>
                  <th>Jan</th><th>Feb</th><th>Mar</th><th>Apr</th><th>May</th><th>Jun</th>
                  <th>Jul</th><th>Aug</th><th>Sep</th><th>Oct</th><th>Nov</th><th>Dec</th>
                  <th>Total</th>
                </tr>
              </thead>
              <tbody>
                <tr th:each="city : ${data.cities}">
                  <td th:text="${city.name}">New York City</td>
                  <td th:each="m, iter : ${city.monthly}" th:text="${m}">71.1</td>
                  <td class="total" th:text="${city.total}">1007.4</td>
                </tr>
              </tbody>
            </table>
        """);
        repo.save(precip);
    }
}
