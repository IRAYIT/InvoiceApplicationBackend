package com.ikonicit.invoice.controller;

import com.ikonicit.invoice.dto.InvoiceDTO;
import com.ikonicit.invoice.service.EmailService;
import com.ikonicit.invoice.service.InvoiceService;
import com.ikonicit.invoice.service.InvoicePdfService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/invoices")
@RequiredArgsConstructor
public class InvoiceController {

    private final InvoiceService invoiceService;

    private final InvoicePdfService invoicePdfService;

    private final EmailService emailService;
    @PostMapping
    public ResponseEntity<InvoiceDTO> createInvoice(@RequestBody InvoiceDTO invoiceDTO) {
        InvoiceDTO created = invoiceService.createInvoice(invoiceDTO);
        return ResponseEntity.ok(created);
    }

    // ─── Get All Invoices ─────────────────────────────────
    @GetMapping
    public ResponseEntity<List<InvoiceDTO>> getAllInvoices() {
        List<InvoiceDTO> invoices = invoiceService.getAllInvoices();
        return ResponseEntity.ok(invoices);
    }

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<InvoiceDTO>> getInvoicesByClientId(
            @PathVariable Long clientId) {

        List<InvoiceDTO> invoices =
                invoiceService.getInvoicesByClientId(clientId);

        return ResponseEntity.ok(invoices);
    }

    // ─── Get Invoice By Id ────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<InvoiceDTO> getInvoiceById(@PathVariable Long id) {
        InvoiceDTO invoice = invoiceService.getInvoiceById(id);
        return ResponseEntity.ok(invoice);
    }

    // ─── Update Invoice ───────────────────────────────────
    @PutMapping("/{id}")
    public ResponseEntity<InvoiceDTO> updateInvoice(@PathVariable Long id, @RequestBody InvoiceDTO invoiceDTO) {
        InvoiceDTO updated = invoiceService.updateInvoice(id, invoiceDTO);
        return ResponseEntity.ok(updated);
    }

    // ─── Delete Invoice (Soft Delete) ─────────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteInvoice(@PathVariable Long id) {
        invoiceService.deleteInvoice(id);
        return ResponseEntity.ok("Invoice deleted successfully");
    }

    @PostMapping("/{id}/pdf/generate")
    public ResponseEntity<String> generateInvoicePdf(
            @PathVariable Long id
    ) {

        invoicePdfService.generateAndSavePdf(id);

        return ResponseEntity.ok(
                "Invoice PDF generated and saved successfully"
        );
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> getInvoicePdf(
            @PathVariable Long id
    ) {

        byte[] pdfBytes = invoicePdfService.getStoredPdf(id);

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(MediaType.APPLICATION_PDF);

        headers.setContentDisposition(
                ContentDisposition.inline()
                        .filename("invoice-" + id + ".pdf")
                        .build()
        );

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

    @GetMapping("/{invoiceId}/pdf/view")
    public ResponseEntity<byte[]> viewInvoicePdf(
            @PathVariable Long invoiceId) {

        byte[] pdfBytes = invoicePdfService.getStoredPdf(invoiceId);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"invoice-" + invoiceId + ".pdf\""
                )
                .body(pdfBytes);
    }
    @GetMapping("/{invoiceId}/pdf/download")
    public ResponseEntity<byte[]> downloadInvoicePdf(
            @PathVariable Long invoiceId) {

        byte[] pdfBytes = invoicePdfService.getStoredPdf(invoiceId);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"invoice-" + invoiceId + ".pdf\""
                )
                .body(pdfBytes);
    }

    @PostMapping(
            value = "/{id}/send-email",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<String> sendInvoiceEmail(
            @PathVariable Long id,
            @RequestParam String recipientEmail,
            @RequestParam(required = false, defaultValue = "") String personalMessage,
            @RequestPart(value = "attachment", required = false) MultipartFile attachment
    ) {

        try {
            InvoiceDTO invoice = invoiceService.getInvoiceById(id);

            // Generate the invoice PDF automatically
            byte[] pdfBytes = invoicePdfService.generateAndSavePdf(id);

            // Send generated PDF + optional additional attachment
            emailService.sendInvoiceEmail(
                    invoice,
                    recipientEmail,
                    personalMessage,
                    pdfBytes,
                    attachment
            );

            return ResponseEntity.ok(
                    "Invoice email sent successfully"
            );

        } catch (Exception e) {

            return ResponseEntity.internalServerError().body(
                    "Failed to send invoice email: " + e.getMessage()
            );
        }
    }
}