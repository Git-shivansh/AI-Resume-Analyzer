package com.example.ats.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
public class PdfExtractorService {

    /**
     * Extracts all text from an uploaded PDF file using Apache PDFBox.
     * The PDF is never written to disk — processed entirely in memory.
     */
    public String extractText(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("PDF file is required and cannot be empty.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.equals("application/pdf")) {
            throw new IllegalArgumentException("Only PDF files are accepted. Received: " + contentType);
        }

        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            if (document.isEncrypted()) {
                throw new IllegalArgumentException("Encrypted PDFs are not supported. Please upload an unencrypted PDF.");
            }

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(document);

            if (text == null || text.trim().isEmpty()) {
                throw new IllegalArgumentException(
                    "No text could be extracted from this PDF. " +
                    "Make sure it is not a scanned image-only PDF."
                );
            }

            // Normalize whitespace while preserving structure
            text = text.replaceAll("\\r\\n", "\n")
                       .replaceAll("\\r", "\n")
                       .replaceAll("[ \\t]{2,}", " ")
                       .replaceAll("\\n{3,}", "\n\n")
                       .trim();

            return text;
        }
    }
}
