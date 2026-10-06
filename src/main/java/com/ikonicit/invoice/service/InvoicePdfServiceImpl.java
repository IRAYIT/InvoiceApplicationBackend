package com.ikonicit.invoice.service;

import com.ikonicit.invoice.entity.*;
import com.ikonicit.invoice.repository.InvoicePdfRepository;
import com.ikonicit.invoice.repository.InvoiceRepository;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ikonicit.invoice.entity.Client;
import com.ikonicit.invoice.entity.ClientAddress;
import com.ikonicit.invoice.entity.ClientDeliveryAddress;
import com.ikonicit.invoice.entity.Invoice;
import com.ikonicit.invoice.entity.InvoicePdf;
import java.io.InputStream;
import java.util.Base64;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.ClassPathResource;
import java.io.IOException;


@Service
@RequiredArgsConstructor
@Transactional
public class InvoicePdfServiceImpl implements InvoicePdfService {

    private final InvoiceRepository invoiceRepository;
    private final InvoicePdfRepository invoicePdfRepository;

    @Override
    public byte[] generateAndSavePdf(Long invoiceId) {

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Invoice not found with ID: " + invoiceId
                        )
                );

        String htmlContent = buildInvoiceHtml(invoice);

        byte[] pdfBytes = convertHtmlToPdf(htmlContent);

        InvoicePdf invoicePdf = invoicePdfRepository
                .findByInvoice_Id(invoiceId)
                .orElseGet(InvoicePdf::new);

        invoicePdf.setInvoice(invoice);

        invoicePdf.setFileName(
                "invoice-" + invoice.getInvoiceNumber() + ".pdf"
        );

        invoicePdf.setPdfData(pdfBytes);

        invoicePdfRepository.save(invoicePdf);

        return pdfBytes;
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getStoredPdf(Long invoiceId) {

        InvoicePdf invoicePdf = invoicePdfRepository
                .findByInvoice_Id(invoiceId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "PDF not found for invoice ID: " + invoiceId
                        )
                );

        return invoicePdf.getPdfData();
    }

    private byte[] convertHtmlToPdf(String htmlContent) {

        try {
            ByteArrayOutputStream outputStream =
                    new ByteArrayOutputStream();

            PdfRendererBuilder builder = new PdfRendererBuilder();

            builder.withHtmlContent(
                    htmlContent,
                    null
            );

            builder.toStream(outputStream);

            builder.run();

            return outputStream.toByteArray();

        } catch (Exception exception) {

            throw new RuntimeException(
                    "Failed to generate invoice PDF",
                    exception
            );
        }
    }

    private String getClientName(Client client) {

        if (client == null) {
            return "";
        }

        String firstName = client.getFirstName() != null
                ? client.getFirstName()
                : "";

        String lastName = client.getLastName() != null
                ? client.getLastName()
                : "";

        return (firstName + " " + lastName).trim();
    }

    private String buildInvoiceHtml(Invoice invoice) {

        Client client = invoice.getClient();

        String clientName = getClientName(client);

        String companyName = client != null
                ? safeValue(client.getCompany())
                : "";

        String clientEmail = client != null
                ? safeValue(client.getEmail())
                : "";

        String clientPhone = client != null
                ? safeValue(client.getPhoneMobile())
                : "";

        String clientNumber = client != null
                ? safeValue(client.getNumber())
                : "";

        String clientVatNo = client != null
                ? safeValue(client.getVatNo())
                : "";

        String invoiceNumber = safeValue(invoice.getInvoiceNumber());

        String invoiceDate = invoice.getInvoiceDate() != null
                ? invoice.getInvoiceDate().toString()
                : "";

        String dueDate = invoice.getDueDate() != null
                ? invoice.getDueDate().toString()
                : "";

        String paymentTerms = safeValue(invoice.getPaymentTerms());

        String yourReference = safeValue(invoice.getYourReference());

        String ourReference = safeValue(invoice.getOurReference());

        String currency = safeValue(invoice.getCurrency());

        String status = safeValue(invoice.getStatus());

        String subtotal = formatAmount(invoice.getSubtotal());

        String taxAmount = formatAmount(invoice.getTaxAmount());

        String totalAmount = formatAmount(invoice.getTotalAmount());

        String logoDataUri = loadLogoAsDataUri();


        String billingAddress = buildAddressHtml(
                client != null ? client.getAddress() : null
        );

        String deliveryAddress = buildDeliveryAddressHtml(
                client != null ? client.getDeliveryAddress() : null
        );

        String invoiceItems = buildInvoiceItemsHtml(invoice);

        String vatRate = getVatRate(invoice);

        String roundingAmount = "0.00";

        return """
        <!DOCTYPE html>
        <html>

        <head>
            <meta charset="UTF-8"/>

            <style>

                @page {
                    size: A4;
                    margin: 28px;
                }

                body {
                    font-family: Arial, sans-serif;
                    color: #333333;
                    font-size: 10px;
                    margin: 0;
                    padding: 0;
                }

                .invoice-page {
                    width: 100%%;
                }

                .top-header {
                    width: 100%%;
                    border-collapse: collapse;
                    margin-bottom: 18px;
                }

                .top-header td {
                    vertical-align: top;
                }

                .logo {
                    width: 65px;
                    height: 65px;
                }

                .company-name {
                    font-size: 18px;
                    font-weight: bold;
                    color: #263f70;
                    padding-top: 5px;
                }

                .company-subtitle {
                    color: #777777;
                    font-size: 10px;
                    margin-top: 4px;
                }

                .invoice-title {
                    text-align: right;
                    color: #263f70;
                    font-size: 30px;
                    font-weight: bold;
                    padding-top: 10px;
                }

                .invoice-status {
                    text-align: right;
                    color: #777777;
                    font-size: 10px;
                    padding-top: 5px;
                }

                .blue-line {
                    height: 4px;
                    background-color: #263f70;
                    margin-bottom: 18px;
                }

                .main-layout {
                    width: 100%%;
                    border-collapse: collapse;
                    margin-bottom: 18px;
                }

                .main-layout td {
                    vertical-align: top;
                }

                .metadata-box {
                    border: 1px solid #d8dce5;
                    background-color: #f7f8fb;
                    padding: 12px;
                }

                .bill-to-box {
                    border: 1px solid #d8dce5;
                    background-color: #ffffff;
                    padding: 12px;
                }

                .section-heading {
                    font-size: 11px;
                    font-weight: bold;
                    color: #263f70;
                    text-transform: uppercase;
                    margin-bottom: 9px;
                }

                .meta-row {
                    width: 100%%;
                    border-collapse: collapse;
                }

                .meta-row td {
                    padding: 4px 0;
                    vertical-align: top;
                }

                .meta-label {
                    color: #777777;
                    width: 42%%;
                }

                .meta-value {
                    font-weight: bold;
                    color: #333333;
                }

                .reference {
                    margin-top: 10px;
                    padding-top: 8px;
                    border-top: 1px solid #d8dce5;
                }

                .reference-label {
                    color: #777777;
                    font-size: 9px;
                }

                .reference-value {
                    font-weight: bold;
                    margin-top: 3px;
                }

                .client-name {
                    font-size: 12px;
                    font-weight: bold;
                    color: #263f70;
                    margin-bottom: 6px;
                }

                .client-company {
                    font-weight: bold;
                    margin-bottom: 6px;
                }

                .address-line {
                    margin-bottom: 3px;
                }

                .address-heading {
                    font-weight: bold;
                    color: #263f70;
                    margin-top: 10px;
                    margin-bottom: 5px;
                }

                .items-heading {
                    background-color: #263f70;
                    color: white;
                    font-size: 11px;
                    font-weight: bold;
                    padding: 9px;
                    margin-top: 12px;
                }

                .items-table {
                    width: 100%%;
                    border-collapse: collapse;
                    margin-top: 0;
                }

                .items-table th {
                    background-color: #e8edf7;
                    color: #263f70;
                    border: 1px solid #cfd6e5;
                    padding: 8px;
                    font-weight: bold;
                    text-align: left;
                }

                .items-table td {
                    border: 1px solid #d8dce5;
                    padding: 8px;
                    vertical-align: top;
                }

                .items-table tr:nth-child(even) {
                    background-color: #fafbfc;
                }

                .number {
                    text-align: right;
                }

                .totals-wrapper {
                    width: 100%%;
                    margin-top: 20px;
                }

                .totals-table {
                    width: 43%%;
                    margin-left: auto;
                    border-collapse: collapse;
                }

                .totals-table td {
                    padding: 8px;
                    border-bottom: 1px solid #d8dce5;
                }

                .totals-label {
                    color: #555555;
                    font-weight: bold;
                }

                .grand-total td {
                    background-color: #263f70;
                    color: white;
                    font-size: 13px;
                    font-weight: bold;
                    padding: 10px;
                }

                .footer-layout {
                    width: 100%%;
                    border-collapse: collapse;
                    margin-top: 30px;
                    border-top: 2px solid #263f70;
                }

                .footer-layout td {
                    width: 50%%;
                    vertical-align: top;
                    padding: 12px 8px 0 0;
                    color: #666666;
                }

                .footer-title {
                    font-weight: bold;
                    color: #263f70;
                    margin-bottom: 5px;
                }
                
                .branding-table {
                            width: 100%%;
                            border-collapse: collapse;
                        }
                
                        .branding-logo-cell {
                            width: 75px;
                            vertical-align: middle;
                            text-align: center;
                        }
                
                        .branding-logo {
                            width: 55px;
                            height: 55px;
                        }
                
                        .branding-text-cell {
                            vertical-align: middle;
                            text-align: left;
                            color: #777777;
                            font-size: 9px;
                            padding-left: 10px;
                        }

                .branding {
                    margin-top: 20px;
                    border: 1px solid #d8dce5;
                    background-color: #f7f8fb;
                    padding: 10px;
                    text-align: center;
                    color: #777777;
                    font-size: 9px;
                }

            </style>
        </head>

        <body>

            <div class="invoice-page">

                <!-- Header -->
                
                                                     <table class="top-header">
                
                                                         <tr>
                
                                                             <td style="width: 65%%;">
                
                                                                 <img
                                                                     class="logo"
                                                                     src="%s"
                                                                     alt="Company Logo"
                                                                 />
                
                                                             </td>
                
                                                             <td style="width: 35%%;">
                
                                                                 <div class="invoice-title">
                                                                     INVOICE
                                                                 </div>
                
                                                                 <div class="invoice-status">
                                                                     Status: %s
                                                                 </div>
                
                                                             </td>
                
                                                         </tr>
                
                                                     </table>
                
                                                     <div class="blue-line"></div>


                <!-- Invoice Details and Bill To -->

                <table class="main-layout">

                    <tr>

                        <td style="width: 58%%; padding-right: 10px;">

                            <div class="metadata-box">

                                <div class="section-heading">
                                    Invoice Details
                                </div>

                                <table class="meta-row">

                                    <tr>
                                        <td class="meta-label">
                                            Invoice no.
                                        </td>

                                        <td class="meta-value">
                                            %s
                                        </td>
                                    </tr>

                                    <tr>
                                        <td class="meta-label">
                                            Client no.
                                        </td>

                                        <td class="meta-value">
                                            %s
                                        </td>
                                    </tr>

                                    <tr>
                                        <td class="meta-label">
                                            Invoice date
                                        </td>

                                        <td class="meta-value">
                                            %s
                                        </td>
                                    </tr>

                                    <tr>
                                        <td class="meta-label">
                                            Payment terms
                                        </td>

                                        <td class="meta-value">
                                            %s
                                        </td>
                                    </tr>

                                    <tr>
                                        <td class="meta-label">
                                            Payment due
                                        </td>

                                        <td class="meta-value">
                                            %s
                                        </td>
                                    </tr>

                                    <tr>
                                        <td class="meta-label">
                                            Currency
                                        </td>

                                        <td class="meta-value">
                                            %s
                                        </td>
                                    </tr>

                                </table>

                                <div class="reference">
                
                                                  <div class="reference-label">
                                                      Your reference
                                                  </div>
                
                                                  <div class="reference-value">
                                                      %s
                                                  </div>
                
                                              </div>
                
                                              <div class="reference">
                
                                                  <div class="reference-label">
                                                      Our reference
                                                  </div>
                
                                                  <div class="reference-value">
                                                      %s
                                                  </div>
                
                                              </div>

                            </div>

                        </td>


                        <td style="width: 42%%; padding-left: 10px;">

                            <div class="bill-to-box">

                                <div class="section-heading">
                                    Bill To
                                </div>

                                <div class="client-name">
                                    %s
                                </div>

                                <div class="client-company">
                                    %s
                                </div>

                                <div class="address-line">
                                    Email: %s
                                </div>

                                <div class="address-line">
                                    Mobile: %s
                                </div>

                                <div class="address-line">
                                    Client no.: %s
                                </div>

                                <div class="address-line">
                                    VAT no.: %s
                                </div>

                                <div class="address-heading">
                                    Billing Address
                                </div>

                                %s

                                <div class="address-heading">
                                    Delivery Address
                                </div>

                                %s

                            </div>

                        </td>

                    </tr>

                </table>


                <!-- Invoice Items -->

                <div class="items-heading">
                    Invoice Items
                </div>

                <table class="items-table">

                    <thead>

                        <tr>

                            <th style="width: 38%%;">
                                Product / Service
                            </th>

                            <th style="width: 12%%;">
                                Quantity
                            </th>

                            <th style="width: 10%%;">
                                Unit
                            </th>

                            <th style="width: 15%%;">
                                Price per unit
                            </th>

                            <th style="width: 10%%;">
                                Tax
                            </th>

                            <th style="width: 15%%;">
                                Total
                            </th>

                        </tr>

                    </thead>

                    <tbody>

                        %s

                    </tbody>

                </table>


                <!-- Invoice Totals -->

                <div class="totals-wrapper">

                    <table class="totals-table">

                        <tr>

                            <td class="totals-label">
                                Net:
                            </td>

                            <td class="number">
                                %s %s
                            </td>

                        </tr>

                        <tr>

                            <td class="totals-label">
                                VAT %s%%:
                            </td>

                            <td class="number">
                                %s %s
                            </td>

                        </tr>

                        <tr>

                            <td class="totals-label">
                                Rounding:
                            </td>

                            <td class="number">
                                %s %s
                            </td>

                        </tr>

                        <tr class="grand-total">

                            <td>
                                Total Due:
                            </td>

                            <td class="number">
                                %s %s
                            </td>

                        </tr>

                    </table>

                </div>


                <!-- Footer -->

                <table class="footer-layout">

                    <tr>

                        <td>

                            <div class="footer-title">
                                Address
                            </div>

                            <div>
                                Invoice Application
                            </div>

                            <div>
                                %s
                            </div>

                        </td>

                        <td>

                            <div class="footer-title">
                                Company Email
                            </div>

                            <div>
                                %s
                            </div>

                            <div style="margin-top: 5px;">
                                Invoice Application
                            </div>

                        </td>

                    </tr>

                </table>


                <!-- Branding -->
                              <div class="branding">
                                  <table class="branding-table">
                                      <tr>
                                          <td class="branding-logo-cell">
                                              <img
                                                  class="branding-logo"
                                                  src="%s"
                                                  alt="Company Logo"
                                              />
                                          </td>
                                          <td class="branding-text-cell">
                                              <div>
                                                  This invoice was generated via Invoice Application.
                                              </div>
                                              <div>
                                                  Simple and efficient invoicing.
                                              </div>
                                          </td>
                                      </tr>
                                  </table>
                              </div>

            </div>

        </body>

        </html>
        """.formatted(

                // Logo and status

                escapeHtml(logoDataUri),
                escapeHtml(status),

                // Invoice details

                escapeHtml(invoiceNumber),
                escapeHtml(clientNumber),
                escapeHtml(invoiceDate),
                escapeHtml(paymentTerms),
                escapeHtml(dueDate),
                escapeHtml(currency),

                // References

                escapeHtml(yourReference),
                escapeHtml(ourReference),

                // Client details
                escapeHtml(clientName),
                escapeHtml(companyName),
                escapeHtml(clientEmail),
                escapeHtml(clientPhone),
                escapeHtml(clientNumber),
                escapeHtml(clientVatNo),

// Addresses
                billingAddress,
                deliveryAddress,

                // Invoice items

                invoiceItems,

                // Totals

                escapeHtml(subtotal),
                escapeHtml(currency),

                escapeHtml(vatRate),
                escapeHtml(taxAmount),
                escapeHtml(currency),

                escapeHtml(roundingAmount),
                escapeHtml(currency),

                escapeHtml(totalAmount),
                escapeHtml(currency),

                // Footer
                escapeHtml(companyName),
                escapeHtml(clientEmail),

                escapeHtml(logoDataUri)
        );
    }

    private String formatAmount(BigDecimal amount) {

        if (amount == null) {
            return "0.00";
        }

        return amount.toPlainString();
    }

    private String safeValue(String value) {

        return value != null ? value : "";
    }


    private String escapeHtml(String value) {

        if (value == null) {
            return "";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }


    private String buildInvoiceItemsHtml(Invoice invoice) {

        if (invoice.getItems() == null || invoice.getItems().isEmpty()) {

            return """
                <tr>
                    <td>No invoice items</td>
                    <td class="number">0.00</td>
                    <td></td>
                    <td class="number">0.00</td>
                    <td class="number">0.00%%</td>
                    <td class="number">0.00</td>
                </tr>
                """;
        }

        StringBuilder html = new StringBuilder();

        invoice.getItems().forEach(item -> {

            String description = safeValue(item.getDescription());

            String quantity = formatAmount(item.getQuantity());

            String unit = safeValue(item.getUnit());

            String unitPrice = formatAmount(item.getUnitPrice());

            String taxPercent = formatAmount(item.getTaxPercent());

            String lineTotal = formatAmount(item.getLineTotal());

            html.append("""
                <tr>

                    <td>
                        %s
                    </td>

                    <td class="number">
                        %s
                    </td>

                    <td>
                        %s
                    </td>

                    <td class="number">
                        %s
                    </td>

                    <td class="number">
                        %s%%
                    </td>

                    <td class="number">
                        %s
                    </td>

                </tr>
                """.formatted(

                    escapeHtml(description),
                    escapeHtml(quantity),
                    escapeHtml(unit),
                    escapeHtml(unitPrice),
                    escapeHtml(taxPercent),
                    escapeHtml(lineTotal)
            ));

        });

        return html.toString();
    }

    private void addAddressLine(
            StringBuilder html,
            String value
    ) {

        if (value != null && !value.isBlank()) {

            html.append(escapeHtml(value));
            html.append("<br/>");
        }
    }

    private String combineValues(
            String firstValue,
            String secondValue
    ) {

        String first = safeValue(firstValue).trim();
        String second = safeValue(secondValue).trim();

        if (first.isBlank()) {
            return second;
        }

        if (second.isBlank()) {
            return first;
        }

        return first + " " + second;
    }

    private String getVatRate(Invoice invoice) {

        if (invoice.getItems() == null || invoice.getItems().isEmpty()) {
            return "0.00";
        }

        if (invoice.getItems().get(0).getTaxPercent() == null) {
            return "0.00";
        }

        return invoice.getItems()
                .get(0)
                .getTaxPercent()
                .toPlainString();
    }

    private String buildAddressHtml(ClientAddress address) {

        if (address == null) {
            return "";
        }

        StringBuilder html = new StringBuilder();

        appendAddressLine(html, address.getCareOf());
        appendAddressLine(html, address.getStreetAddress());
        appendAddressLine(html, address.getZipCode());
        appendAddressLine(html, address.getCity());
        appendAddressLine(html, address.getCountry());

        return html.toString();
    }

    private String buildDeliveryAddressHtml(ClientDeliveryAddress address) {

        if (address == null) {
            return "";
        }

        StringBuilder html = new StringBuilder();

        appendAddressLine(html, address.getCareOf());
        appendAddressLine(html, address.getStreetAddress());
        appendAddressLine(html, address.getZipCode());
        appendAddressLine(html, address.getCity());
        appendAddressLine(html, address.getCountry());

        return html.toString();
    }

    private void appendAddressLine(StringBuilder html, String value) {

        if (value != null && !value.trim().isEmpty()) {

            html.append("<div class=\"address-line\">")
                    .append(escapeHtml(value))
                    .append("</div>");
        }
    }

    private String loadLogoAsDataUri() {

        try {
            ClassPathResource resource =
                    new ClassPathResource("static/i-ray-logo.png");

            try (InputStream inputStream = resource.getInputStream()) {

                byte[] imageBytes = inputStream.readAllBytes();

                String base64Image =
                        Base64.getEncoder().encodeToString(imageBytes);

                return "data:image/png;base64," + base64Image;
            }

        } catch (IOException e) {

            e.printStackTrace();

            return "";
        }
    }
}